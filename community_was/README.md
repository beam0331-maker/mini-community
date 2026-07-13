# 커뮤니티 서비스 — 백엔드 (Spring Boot)

커뮤니티 MVP(P0)의 REST API 서버입니다. JWT 기반 Stateless 인증, 회원가입/로그인,
게시글 목록·상세·작성, 내가 쓴 글 조회를 제공하며, k8s 홈랩 클러스터에
Pod 형태로 배포되는 것을 전제로 설계되었습니다.

## 근거 문서

- `../커뮤니티_프로젝트_API_명세서_v3.0.md` — 엔드포인트, 요청/응답, 에러 코드
- `../커뮤니티_프로젝트_개발_가이드_v9.0.md` — 필수 정책(0장), 아키텍처(2~3장), 보안 설계(9장)
- `../커뮤니티_프로젝트_DB_설계_가이드_v1.0.md` — 테이블/인덱스/제약조건 상세

## 기술 스택

| 영역 | 선택 |
|---|---|
| 언어/런타임 | Java 21 |
| 프레임워크 | Spring Boot 3.5.0 (Web, Security, Validation, Actuator, Data JPA) |
| 빌드 도구 | Gradle (Groovy DSL), Gradle Wrapper 포함 |
| 인증 | JJWT 0.12.6 (JWT 발급/검증), httpOnly+Secure+SameSite=Strict 쿠키 |
| DB | MySQL (JPA/Hibernate) |
| 기타 | Jsoup(HTML 태그 제거, XSS 방어), Lombok |

## 실행 방법

### 1. 사전 준비

- Java 21
- MySQL 8.x (스키마는 애플리케이션이 `ddl-auto=update`로 자동 생성하므로 빈 데이터베이스만 있으면 됨)

```sql
CREATE DATABASE community CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'community_app'@'%' IDENTIFIED BY '원하는_비밀번호';
GRANT ALL PRIVILEGES ON community.* TO 'community_app'@'%';
```

### 2. 환경변수 설정 (로컬 개발용 기본값 있음, 운영에서는 반드시 재정의)

| 변수 | 기본값(로컬) | 설명 |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/community?...` | MySQL 접속 URL |
| `DB_USERNAME` | `community_app` | DB 계정 |
| `DB_PASSWORD` | `changeme` | DB 비밀번호 |
| `JWT_SECRET` | 로컬 전용 더미 값 | JWT 서명 키. **운영 배포 전 반드시 k8s Secret으로 교체** |
| `JWT_ACCESS_TOKEN_VALIDITY_SECONDS` | `3600`(1시간) | Access Token 만료 시간 |
| `JWT_REFRESH_TOKEN_VALIDITY_SECONDS` | `1209600`(2주) | Refresh Token 만료 시간 |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | 허용할 프론트엔드 origin(콤마로 여러 개 가능) |
| `SERVER_PORT` | `8080` | 서버 포트 |

### 3. 빌드/실행

```bash
./gradlew bootRun          # 개발 실행
./gradlew build             # 테스트 포함 빌드 (MySQL 연결 필요)
./gradlew compileJava       # 컴파일만 (DB 없이도 가능)
```

## API 개요 (MVP P0)

| Method | Path | 인증 | 설명 |
|---|---|---|---|
| POST | `/api/auth/signup` | X | 회원가입 |
| POST | `/api/auth/login` | X | 로그인 (Set-Cookie: accessToken, refreshToken) |
| POST | `/api/auth/logout` | O | 로그아웃 (쿠키 만료) |
| POST | `/api/auth/refresh` | O(Refresh 쿠키) | Access Token 재발급 |
| GET | `/api/auth/me` | O | 로그인 상태/사용자 정보 조회 |
| GET | `/api/posts` | X | 게시글 목록 (페이지네이션) |
| GET | `/api/posts/{postId}` | X | 게시글 상세 |
| POST | `/api/posts` | O | 게시글 작성 (`Idempotency-Key` 헤더 필수) |
| GET | `/api/users/me/posts` | O | 내가 쓴 글 조회 |
| GET | `/actuator/health/liveness` | X | k8s livenessProbe용 |
| GET | `/actuator/health/readiness` | X | k8s readinessProbe용 (DB 상태 포함) |
| GET | `/actuator/info` | X | 빌드/버전 정보 |

응답 포맷, 에러 코드, 페이지네이션 규격은 API 명세서 v3.0 2장을 그대로 따릅니다
(`{success, data}` / `{success, error:{code, message, ...}}`).

## 디렉터리 구조

```
src/main/java/com/community/communitywas/
├─ CommunityWasApplication.java
├─ auth/                인증 도메인
│  ├─ controller/        AuthController
│  ├─ service/           AuthService (회원가입/로그인/로그아웃/재발급 로직)
│  └─ dto/               요청/응답 DTO
├─ user/                 회원 도메인
│  ├─ entity/            User (로그인 실패 횟수·계정 잠금 상태 포함)
│  └─ repository/        UserRepository
├─ post/                 게시판 도메인
│  ├─ controller/        PostController
│  ├─ service/           PostService (목록/상세/작성/내 글 조회, 멱등성 처리)
│  ├─ entity/            Post
│  ├─ repository/        PostRepository
│  ├─ dto/                요청/응답 DTO
│  └─ idempotency/        IdempotencyRecord(엔티티) · Repository · 매시 정리 스케줄러
├─ security/             인증/인가 인프라
│  ├─ jwt/                JwtTokenProvider, JwtAuthenticationFilter, CookieUtil
│  ├─ ratelimit/          RateLimitFilter, InMemoryRateLimiter (로그인/회원가입 IP 제한)
│  ├─ CustomAuthenticationEntryPoint / CustomAccessDeniedHandler
│  └─ SecurityUtils      SecurityContext에서 현재 로그인 사용자 ID 조회
├─ common/
│  ├─ response/           ApiResponse, ApiErrorResponse 등 공통 응답 봉투
│  ├─ error/              ErrorCode, BusinessException 계층, GlobalExceptionHandler
│  ├─ util/                SanitizeUtils (Jsoup 기반 HTML 태그 제거)
│  └─ web/                ContentTypeFilter (JSON 이외 Content-Type 차단)
└─ config/
   ├─ SecurityConfig      필터 체인, CORS, PasswordEncoder
   ├─ JwtProperties / AppProperties   application.yml 바인딩(@ConfigurationProperties)
```

## 개발 가이드 정책이 반영된 부분

- **Stateless(0장#1·#2)**: 세션 미사용, JWT만으로 인증. 재시도 가능해야 하는 게시글 작성 결과는 인메모리가 아닌 `idempotency_keys` 테이블에 저장(Pod가 여러 개 떠 있어도 동일하게 동작).
- **JWT 쿠키 정책(9.1)**: Access/Refresh Token 모두 httpOnly, Secure, `SameSite=Strict` 쿠키로만 전달. 프론트엔드는 토큰을 직접 다루지 않음.
- **Content-Type 강제(2.3)**: 상태 변경 요청(POST/PUT/DELETE)은 `application/json`만 허용, 그 외는 400 VALIDATION_ERROR.
- **Idempotency-Key(2.6, 8.4)**: `POST /api/posts`는 UUID v4 헤더를 요구하고, 동일 키+동일 본문 재요청은 최초 응답을 재반환, 동일 키+다른 본문은 409 DUPLICATE_REQUEST.
- **Rate Limiting / 계정 잠금(9.2)**: 로그인·회원가입은 IP 기준 분당 5회 제한(429), 로그인 5회 연속 실패 시 5분간 계정 잠금(423). 두 응답 모두 `retryAfterSeconds` 포함.
- **Injection/XSS 방어(9.3)**: 모든 쿼리는 JPA 파라미터 바인딩 사용, 게시글 제목/본문은 저장 전 Jsoup으로 HTML 태그 제거.
- **Graceful Degradation(8.3)**: 게시글 목록/내 글 조회 중 DB 장애가 발생하면 503 SERVICE_UNAVAILABLE로 응답.
- **DB 연결 보호(8.2)**: HikariCP 커넥션 풀/타임아웃을 명시적으로 제한해 DB 장애 시 WAS 스레드가 고갈되지 않도록 함.
- **Actuator 노출 제한(9.4)**: `health`, `info`만 노출하고 `/env`, `/beans` 등은 차단.

## 알려진 제약

- 스키마는 Flyway/Liquibase 없이 Hibernate `ddl-auto=update`로 관리 중(마이그레이션 도구 도입은 차기 과제, DB 설계 가이드 3장 참고).
- Rate Limiting은 Pod(replica)별 인메모리 카운터로 동작해, HPA로 replica가 여러 개로 늘어나면 전역 기준 판단이 정확하지 않을 수 있음(개발 가이드 9.2에 명시된 MVP 단계의 알려진 한계).
- 게시글 수정/삭제, 댓글, 이미지 업로드, Google OAuth 등 P1 이후 기능은 범위 밖.
