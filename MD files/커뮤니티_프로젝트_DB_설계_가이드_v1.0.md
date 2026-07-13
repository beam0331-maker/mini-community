# 커뮤니티 서비스 프로젝트 DB 설계 가이드 v1.0

**근거 문서**: `커뮤니티_프로젝트_개발_가이드_v9.0.md`(이하 개발 가이드), `커뮤니티_프로젝트_API_명세서_v3.0.md`(이하 API 명세서), 실제 구현체 `community_was`(Spring Boot + JPA/Hibernate)

이 문서는 개발 가이드 5장(DB 설계)에서 정의한 MVP 스키마를 실제 구현 시점 기준으로 구체화한 것이다. 개발 가이드가 "무엇을 만들지"에 대한 상위 설계라면, 이 문서는 "실제 컬럼/타입/인덱스/제약조건이 어떻게 생겼는지"에 대한 실행 가능한 설계도다. 코드(엔티티)가 최종 진실이며, 이 문서는 코드와 어긋나면 코드를 기준으로 갱신한다.

---

## 0. 설계 원칙

| # | 원칙 | 근거 |
|---|---|---|
| 1 | DB는 이 아키텍처에서 유일하게 상태를 갖는 컴포넌트다. WAS(Spring Boot)는 Stateless이므로, 재시도 안전성(멱등성)·인증 상태·잠금 상태 등 "기억해야 하는 모든 것"은 결국 DB에 남는다. | 개발 가이드 0장#1·#2 |
| 2 | 비밀번호는 BCrypt 해시로만 저장하고, 평문 저장을 절대 허용하지 않는다. | 개발 가이드 5.1, 9.1 |
| 3 | 모든 쿼리는 JPA 파라미터 바인딩을 사용하고 문자열 조합으로 쿼리를 생성하지 않는다(SQL Injection 방어). | 개발 가이드 0장#9, 9.3 |
| 4 | DB 계정은 최소 권한(해당 스키마 CRUD만) 전용 계정을 사용하며, root 계정을 애플리케이션에서 쓰지 않는다. | 개발 가이드 9.6 |
| 5 | 스키마 변경은 Hibernate `ddl-auto`(현재 `update`)에 의존하는 임시 방편이며, 팀/운영 단계로 넘어가면 Flyway/Liquibase 같은 마이그레이션 도구로 전환한다. | 개발 가이드 v9.0 12장 "남은 이슈 항목"(DB 마이그레이션 도구 미정) |

---

## 1. ERD (텍스트 다이어그램)

```
users                                posts                              idempotency_keys
──────────────────────              ──────────────────────             ──────────────────────
id            BIGINT PK      ┐      id            BIGINT PK            idempotency_key VARCHAR(36) PK
username      VARCHAR(50)  U │      user_id       BIGINT FK ───┐       request_hash    VARCHAR(64)
password      VARCHAR(255)  │◄──────┘                          │       response_status INT
email         VARCHAR(100) U│      title          VARCHAR(200) │       response_body   LONGTEXT
nickname      VARCHAR(50)   │      content        LONGTEXT     │       created_at       DATETIME
created_at    DATETIME      │      created_at      DATETIME    │
failed_login_attempts INT   │      updated_at      DATETIME NULL
account_locked_until  DATETIME NULL

U = UNIQUE 제약
1(users) : N(posts) — users.id = posts.user_id
idempotency_keys는 다른 테이블과 FK 관계 없음(요청 처리 결과를 캐시하는 독립 테이블)
```

---

## 2. 테이블 상세 설계

### 2.1 `users` — 회원

| 컬럼 | 타입 | 제약조건 | 설명 |
|---|---|---|---|
| id | BIGINT | PK, AUTO_INCREMENT(IDENTITY) | 회원 고유 ID |
| username | VARCHAR(50) | NOT NULL, UNIQUE | 로그인 ID. 영문/숫자/언더스코어(`^[a-zA-Z0-9_]+$`), 4~50자 (Bean Validation) |
| password | VARCHAR(255) | NOT NULL | BCrypt 해시. BCrypt 결과값은 항상 60자이지만, 향후 해시 알고리즘 변경 여유를 위해 255로 넉넉히 잡는다 |
| email | VARCHAR(100) | NOT NULL, UNIQUE | 이메일. `@Email` 형식 검증 |
| nickname | VARCHAR(50) | NOT NULL | 게시판 표시용 닉네임 |
| created_at | DATETIME | NOT NULL, 갱신 불가(`updatable=false`) | 가입일시(애플리케이션에서 `LocalDateTime.now()`로 세팅) |
| failed_login_attempts | INT | NOT NULL, DEFAULT 0 | 연속 로그인 실패 횟수. 개발 가이드 5장에는 없던 컬럼으로, 9.2 계정 잠금 정책을 구현하며 추가됨(2.1 참고) |
| account_locked_until | DATETIME | NULL | 잠금 해제 시각. NULL이면 잠금 상태 아님 |

**인덱스**: PK(`id`), UNIQUE(`username`), UNIQUE(`email`) — 각각 회원가입 시 아이디/이메일 중복 검증(API 명세서 409 DUPLICATE)을 DB 레벨에서도 보장.

### 2.1.1 개발 가이드 5.1 대비 변경/추가 사항

개발 가이드 5.1의 `users` 스키마에는 `failed_login_attempts`, `account_locked_until` 컬럼이 없었다. 이는 개발 가이드 9.2(Rate Limiting)와 API 명세서 2.2(423 ACCOUNT_LOCKED 에러 코드)를 실제로 구현하는 과정에서 필요해진 컬럼이다.

- **왜 별도 테이블이 아니라 `users`에 컬럼으로 추가했는가**: 로그인 실패 카운트/잠금 상태는 회원 1명당 정확히 1개만 존재하는 1:1 상태값이라, 별도 테이블로 분리하면 매 로그인 시도마다 JOIN만 늘어나고 얻는 이득이 없다. Rate Limiting(IP 기준, 인메모리)과 계정 잠금(계정 기준, DB 영속)은 방어 축이 다르므로 함께 둘 필요도 없다.
- **동시성 주의**: `failed_login_attempts` 증가와 `account_locked_until` 설정은 같은 트랜잭션 안에서 해당 `User` 로우를 읽고 쓰는 방식(`AuthService.login`)으로 처리된다. 동시에 같은 계정으로 여러 번 틀린 로그인이 들어오는 극단적 동시성 상황에서는 낙관적 잠금(`@Version`) 없이 마지막 쓰기가 이길 수 있으나, 브루트포스 방어라는 목적상 실패 횟수가 다소 부정확해도 치명적이지 않아 MVP에서는 버전 관리를 생략했다. 실제 공격 트래픽이 우려되면 `@Version` 낙관적 락 추가를 검토한다.

### 2.2 `posts` — 게시글

| 컬럼 | 타입 | 제약조건 | 설명 |
|---|---|---|---|
| id | BIGINT | PK, AUTO_INCREMENT(IDENTITY) | 게시글 고유 ID |
| user_id | BIGINT | NOT NULL, FK → `users.id` | 작성자. `@ManyToOne(fetch = LAZY)` |
| title | VARCHAR(200) | NOT NULL | 제목. 최대 200자(Bean Validation), 저장 전 Jsoup으로 HTML 태그 제거(XSS 방어) |
| content | LONGTEXT | NOT NULL | 본문. `@Lob` 매핑(MySQL8Dialect 기준 LONGTEXT), 저장 전 HTML 태그 제거 |
| created_at | DATETIME | NOT NULL, 갱신 불가 | 작성일시 |
| updated_at | DATETIME | NULL | 수정일시. 게시글 수정 API는 P1(차기 버전)이라 현재는 항상 NULL |

**인덱스**
- `idx_posts_created_at (created_at)` — `GET /api/posts` 목록 조회의 `ORDER BY created_at DESC` 정렬/페이지네이션 최적화(API 명세서 2.4).
- `idx_posts_user_id_created_at (user_id, created_at DESC)` — `GET /api/users/me/posts`("내가 쓴 글 조회")가 `WHERE user_id = ? ORDER BY created_at DESC`로 조회되므로, `user_id` 단일 인덱스가 아닌 정렬까지 커버하는 복합 인덱스를 사용한다.
- `user_id`에는 FK 제약으로 인해 MySQL이 자동으로 보조 인덱스를 생성하지만, 위 복합 인덱스가 이를 포함(prefix)하므로 실질적으로 중복 인덱스가 생기지는 않는다(단, Hibernate `ddl-auto=update`가 FK 인덱스를 별도로 만드는지는 실제 스키마를 `SHOW INDEX FROM posts;`로 한 번 확인 권장).

### 2.3 `idempotency_keys` — 멱등성 처리 결과 캐시

| 컬럼 | 타입 | 제약조건 | 설명 |
|---|---|---|---|
| idempotency_key | VARCHAR(36) | PK | 클라이언트가 생성한 UUID v4 문자열(`Idempotency-Key` 헤더 값) |
| request_hash | VARCHAR(64) | NOT NULL | 요청 본문(`title + content`)의 SHA-256 해시(hex, 64자). 동일 키로 다른 본문이 들어오면 이 값으로 판별해 409 DUPLICATE_REQUEST 처리 |
| response_status | INT | NOT NULL | 최초 처리 시 응답한 HTTP 상태 코드(현재는 항상 201) |
| response_body | LONGTEXT | NOT NULL | 최초 처리 결과(JSON 직렬화된 `{postId}`). 재요청 시 재실행 없이 그대로 반환 |
| created_at | DATETIME | NOT NULL | 레코드 생성 시각. TTL(24시간) 판단 및 정리 배치의 기준 |

**인덱스**: PK(`idempotency_key`), `idx_idempotency_keys_created_at (created_at)` — 매시 정각 실행되는 정리 배치(`IdempotencyCleanupScheduler`)가 `DELETE FROM idempotency_keys WHERE created_at < ?`를 수행하므로 필수.

**개발 가이드 5장에 없던 테이블인 이유**: 개발 가이드 5장은 "회원가입/로그인/게시판" 도메인 스키마만 다루고, 이 테이블은 API 명세서 2.6(Idempotency-Key 동작 규약)과 개발 가이드 0장#8(멱등성)을 구현하기 위한 인프라성 테이블이다. WAS가 Stateless이고 Pod가 최소 2개 떠 있는 구조(0장#2, #6)이므로, 멱등성 캐시를 애플리케이션 인메모리에 두면 Pod마다 결과가 달라져 정확히 반대되는 요구사항(멱등성 보장)을 어기게 된다. 따라서 반드시 DB에 저장한다.

---

## 3. 스키마 생성 방식과 마이그레이션 전략

- 현재는 `spring.jpa.hibernate.ddl-auto=update`로, 애플리케이션 기동 시 Hibernate가 엔티티(`@Entity`) 매핑을 기준으로 테이블/컬럼/인덱스를 자동 생성·보정한다. 별도 DDL 스크립트나 마이그레이션 이력 관리는 아직 없다.
- **한계**: `update` 모드는 컬럼 추가는 대체로 안전하지만, 컬럼 삭제·타입 변경·제약조건 변경은 반영하지 않거나 예기치 않게 동작할 수 있다. 여러 Pod(replica 2)가 동시에 기동하며 동시에 스키마 변경을 시도하는 경쟁 상태도 이론적으로 가능하다.
- **차기 전환 계획**: 실제 배포·협업 단계에 들어가면 Flyway(권장) 또는 Liquibase로 전환하고, `ddl-auto`는 `validate`로 낮춰 "스키마는 마이그레이션 스크립트가 관리하고, Hibernate는 검증만 한다" 구조로 바꾼다. 지금 정의된 3개 테이블은 그대로 `V1__init.sql` 성격의 첫 마이그레이션 스크립트로 옮기면 된다.

---

## 4. 커넥션/타임아웃 정책 (HikariCP)

개발 가이드 8.2(DB 연결 타임아웃/재시도 정책)에 따라 `application.yml`에 아래와 같이 명시적으로 설정되어 있다. DB가 단일 인스턴스(전담 VM)이고 서킷 브레이커로 격리할 수 없는 구간이므로, 커넥션 풀 자체를 좁게 제한해 DB 장애 시 WAS 스레드가 통째로 고갈되는 것을 막는 것이 목적이다.

| 설정 | 값 | 의도 |
|---|---|---|
| `maximum-pool-size` | 10 | Pod 1개당 DB에 동시에 열 수 있는 최대 커넥션. replica 2 기준 DB 쪽 총 동시 커넥션은 최대 20 |
| `minimum-idle` | 2 | 유휴 커넥션 최소 유지 수 |
| `connection-timeout` | 3000ms | 커넥션 획득 대기 한도. 초과 시 예외 발생 → `/api/posts` 등에서 503로 변환(8.3 Graceful Degradation) |
| `validation-timeout` | 3000ms | 커넥션 유효성 검사 타임아웃 |
| `max-lifetime` | 1800000ms(30분) | 커넥션 최대 수명 |
| `idle-timeout` | 600000ms(10분) | 유휴 커넥션 회수 시간 |

DB 연결 실패는 `/actuator/health/readiness`의 `components.db.status`에 반영되어 k8s readiness probe가 해당 Pod를 트래픽에서 자동 제외한다(개발 가이드 8.5).

---

## 5. 문자셋 / 시간대

- 커넥션 URL에 `characterEncoding=UTF-8`, `serverTimezone=Asia/Seoul`을 명시한다. 닉네임/게시글 등 한글 데이터를 다루므로 DB·테이블·컬럼 문자셋은 `utf8mb4`(이모지 포함 전체 유니코드 지원)를 권장한다. `ddl-auto`가 자동 생성하는 테이블의 기본 문자셋은 MySQL 서버/스키마 기본값을 따르므로, DB 서버 자체의 기본 문자셋을 `utf8mb4`로 맞춰두는 것이 안전하다(`CREATE DATABASE community CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`).
- 모든 시각 컬럼은 `LocalDateTime` 기준(타임존 정보 없는 `DATETIME`)이며, JVM/Hibernate의 `jdbc.time_zone=Asia/Seoul` 설정으로 저장·조회 시 시간대를 고정한다.

---

## 6. 보안 관점 DB 설계

| 항목 | 설계 | 근거 |
|---|---|---|
| 비밀번호 저장 | BCrypt 해시(`PasswordEncoder`), 평문 저장 금지 | 개발 가이드 5.1, 9.1 |
| DB 계정 권한 | 애플리케이션은 `community` 스키마에 대한 최소 권한 전용 계정만 사용(root 금지) | 개발 가이드 9.6 |
| SQL Injection | 모든 접근이 Spring Data JPA(JPQL/파라미터 바인딩)를 통하며, 문자열 결합 쿼리를 사용하지 않는다 | 개발 가이드 9.3 |
| XSS | `posts.title`/`posts.content`는 저장 전 Jsoup으로 모든 HTML 태그 제거 | 개발 가이드 9.3 |
| 민감정보 관리 | DB 계정/비밀번호는 `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` 환경변수(k8s Secret)로 주입, 코드/이미지에 하드코딩하지 않음 | 개발 가이드 0장#5 |
| 네트워크 격리 | DB는 DB 전담 VM에 단독 구동, k8s 노드 사설 IP 대역에서만 3306 접근 허용 | 개발 가이드 3.1, 9.6 |

---

## 7. 향후 확장 시 스키마 변경 포인트 (P1 이후)

개발 가이드 6장 P1/P2 로드맵과 연결되는, 스키마 관점에서 미리 알아둘 변경 지점이다. 지금 당장 만들지는 않는다.

| 기능 | 예상 스키마 변경 |
|---|---|
| 게시글 수정/삭제 | `posts.updated_at`은 이미 컬럼이 있으므로 수정 시 갱신만 하면 됨. 삭제는 물리 삭제 대신 `deleted_at` 소프트 삭제 컬럼 추가를 검토 |
| 댓글 | `comments(id, post_id FK, user_id FK, content, created_at)` 신규 테이블, `posts.id` 기준 목록 조회용 인덱스 필요 |
| 좋아요 | `post_likes(post_id FK, user_id FK, created_at)` 복합 PK 또는 `(post_id, user_id)` UNIQUE 제약으로 중복 좋아요 방지 |
| 이미지 업로드 | Stateless 원칙상 로컬 파일시스템 저장 금지(개발 가이드 8.7) → DB에는 파일 메타데이터(`attachments(id, post_id FK, object_key, ...)`)만 저장하고 실제 바이너리는 외부 오브젝트 스토리지에 둔다 |
| Google OAuth 도입 시 | `users.provider`(`LOCAL`/`GOOGLE`), `users.provider_id` 컬럼 추가, `username`/`password`를 NULL 허용으로 변경(개발 가이드 11장 검토 항목, 현재 미채택) |

---

## 8. 버전 관리

| 버전 | 날짜 | 변경 내용 |
|---|---|---|
| v1.0 | 2026-07-09 | 최초 작성. 실제 구현체(`community_was`) 엔티티 기준으로 `users`/`posts`/`idempotency_keys` 3개 테이블 상세 설계, 인덱스 근거, HikariCP 정책, 마이그레이션 전략, P1 이후 확장 포인트 정리. 개발 가이드 5.1 대비 `users.failed_login_attempts`/`account_locked_until` 추가분과 개발 가이드에 없던 `idempotency_keys` 테이블 신설 배경을 명시. |

> 이후 스키마가 변경되면(테이블/컬럼 추가·삭제, 인덱스 변경 등) 이 문서도 v9.0 개발 가이드와 동일한 방식으로 정수 버전을 올리며 갱신한다.
