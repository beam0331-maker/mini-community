# 커뮤니티 서비스 API 명세서 작성 가이드 v3.0

**근거 문서**: `커뮤니티_프로젝트_개발_가이드_v8.0.md`

이 문서는 두 가지 역할을 한다. 하나는 앞으로 엔드포인트를 추가할 때마다 따라야 할 **작성 템플릿**을 정의하는 것이고, 다른 하나는 그 템플릿에 맞춰 **현재 v7.0 MVP(P0) 범위의 엔드포인트를 실제로 명세**하는 것이다. 새 기능(P1 이후: 게시글 수정/삭제, 댓글, 이미지 업로드 등)이 추가될 때마다 1장 템플릿 그대로 이 문서에 이어서 작성한다.

---

## 1. 엔드포인트 작성 템플릿

새 엔드포인트를 문서화할 때는 아래 항목을 빠짐없이 채운다.

| 항목 | 설명 |
|---|---|
| Method + Path | `POST /api/posts`처럼 명시 |
| 인증 필요 여부 | O/X, 필요하다면 어떤 쿠키/권한인지 |
| 설명 | 한 줄 요약 |
| Request | Path/Query 파라미터, Header, Body 스키마 |
| Response | 성공 시 HTTP 상태코드와 Body 예시 |
| 에러 케이스 | 발생 가능한 에러코드와 상황 (2.2 공통 에러 코드 표에서 재사용, 없으면 신규 추가) |
| 관련 가이드 조항 | 근거 추적용 (예: "9.2 Rate Limiting") |

---

## 2. 공통 규칙

### 2.1 응답 봉투(Envelope)

RFC7807보다 구현이 단순한 `{success, data}` / `{success, error}` 형식을 사용한다.

성공:
```json
{ "success": true, "data": { } }
```

실패:
```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "제목은 필수입니다.",
    "fields": [{ "field": "title", "reason": "must not be blank" }]
  }
}
```
`fields`는 400 VALIDATION_ERROR일 때만 채우고, 그 외에는 생략한다.

### 2.2 공통 에러 코드

| HTTP | code | 설명 | 관련 절(개발 가이드) |
|---|---|---|---|
| 400 | VALIDATION_ERROR | 입력값 검증 실패 | 9.3 |
| 401 | UNAUTHENTICATED | 인증 필요/토큰 없음·만료 | 9.1 |
| 401 | INVALID_CREDENTIALS | 로그인 아이디/비밀번호 불일치 | 9.2 |
| 403 | FORBIDDEN | 권한 없음(작성자 본인 아님 등) | - |
| 404 | RESOURCE_NOT_FOUND | 대상 리소스 없음 | - |
| 409 | DUPLICATE | 아이디/이메일 중복 | 5.1 |
| 409 | DUPLICATE_REQUEST | 동일 Idempotency-Key로 다른 내용의 요청 재전송 | 8.4 |
| 423 | ACCOUNT_LOCKED | 로그인 실패 누적으로 계정 잠금 | 9.2 |
| 429 | TOO_MANY_REQUESTS | Rate Limit 초과 | 9.2 |
| 500 | INTERNAL_ERROR | 서버 내부 오류 | - |
| 503 | SERVICE_UNAVAILABLE | DB 등 외부 의존성 장애 | 8.2, 8.3 |

새 에러코드가 필요하면 이 표에 행을 추가하고, 기존 코드로 표현 가능하면 새로 만들지 않는다.

### 2.3 인증 공통 규칙

- 인증은 JWT 기반이며, Access Token과 Refresh Token 모두 **httpOnly, Secure 쿠키**로 전달된다 (개발 가이드 9.1).
- 프론트엔드는 토큰을 직접 저장/첨부하지 않고, API 호출 시 `credentials: include`(또는 axios `withCredentials: true`)만 설정하면 쿠키가 자동으로 전송된다.
- 로그인 상태 확인은 `GET /api/auth/me` 호출로 판단한다 (쿠키 없거나 만료 시 401 UNAUTHENTICATED).
- **CSRF 방어**: 인증 쿠키는 `SameSite=Strict`로 설정한다(개발 가이드 9.1 — 프론트/백엔드가 Ingress 경로 라우팅으로 동일 오리진이므로 Strict 적용에 지장 없음). 별도 CSRF 토큰(Double Submit, Synchronizer Token 등)은 도입하지 않는다.
- **Content-Type 강제**: 상태를 변경하는 모든 요청(POST/PUT/DELETE)은 서버에서 `Content-Type: application/json`만 허용하고, 그 외(`application/x-www-form-urlencoded`, `multipart/form-data`, `text/plain` 등)는 `400 VALIDATION_ERROR`로 거부한다. 이는 순수 HTML `<form>` 기반 CSRF 벡터를 차단하는 부가 방어선이다.

### 2.4 페이지네이션 공통 규칙

- offset 방식: 쿼리 파라미터 `page`(0부터 시작), `size`(기본값 20).
- 응답 형태:
```json
{
  "content": [ ],
  "page": 0,
  "size": 20,
  "totalElements": 42
}
```

### 2.5 재시도 안내 (429 / 423 응답)

Rate Limit 초과(429)나 계정 잠금(423) 응답에는 클라이언트가 무의미한 즉시 재시도를 하지 않도록 재시도 가능 시점을 함께 내려준다.

```json
{
  "success": false,
  "error": {
    "code": "TOO_MANY_REQUESTS",
    "message": "요청이 너무 많습니다. 잠시 후 다시 시도해주세요.",
    "retryAfterSeconds": 300
  }
}
```

- `retryAfterSeconds`: 429/423 응답에만 포함하는 선택 필드. 429는 Rate Limit 윈도우 잔여 시간, 423은 계정 잠금 해제까지 남은 시간(개발 가이드 9.2 기준 5분)을 초 단위로 내려준다.
- 프론트엔드는 이 값을 카운트다운 표시나 재시도 버튼 비활성화에 사용한다.

### 2.6 Idempotency-Key 동작 규약

`Idempotency-Key` 헤더를 요구하는 요청(예: `POST /api/posts`, 8.4 멱등성)은 아래 규약을 따른다.

- **형식**: UUID v4. 클라이언트가 요청 1건당 하나씩 생성해서 전달한다.
- **TTL**: 서버는 키와 최초 응답을 24시간 보관한다. TTL 경과 후 동일 키로 재요청하면 신규 요청으로 처리한다.
- **동일 키 + 동일 요청 본문**: 최초 처리 결과를 그대로 재반환한다(재실행하지 않음).
- **동일 키 + 다른 요청 본문**: 클라이언트 버그로 간주하여 `409 DUPLICATE_REQUEST`로 거부한다.

---

## 3. 엔드포인트 명세 (MVP P0, v7.0 기준)

### 3.1 인증

| Method | Path | 인증 | 설명 |
|---|---|---|---|
| POST | `/api/auth/signup` | X | 회원가입 |
| POST | `/api/auth/login` | X | 로그인 |
| POST | `/api/auth/logout` | O | 로그아웃 |
| POST | `/api/auth/refresh` | O(Refresh 쿠키) | Access Token 재발급 |
| GET | `/api/auth/me` | O | 로그인 상태/사용자 정보 조회 |

**POST /api/auth/signup**
```json
// Request
{ "username": "beam0331", "password": "P@ssw0rd123", "email": "beam0331@example.com", "nickname": "범석" }

// 201 Response
{ "success": true, "data": { "userId": 1, "username": "beam0331", "nickname": "범석" } }
```
에러: 409 DUPLICATE(아이디/이메일), 400 VALIDATION_ERROR, 429 TOO_MANY_REQUESTS
관련 조항: 5.1(스키마 제약), 9.3(입력 검증), 9.2(Rate Limiting)

**POST /api/auth/login**
```json
// Request
{ "username": "beam0331", "password": "P@ssw0rd123" }

// 200 Response (+ Set-Cookie: accessToken, refreshToken — httpOnly, Secure, SameSite=Lax)
{ "success": true, "data": { "userId": 1, "nickname": "범석" } }
```
에러: 401 INVALID_CREDENTIALS, 423 ACCOUNT_LOCKED, 429 TOO_MANY_REQUESTS
관련 조항: 9.1(JWT 정책), 9.2(Rate Limiting/계정 잠금), 9.3(입력 검증)

**POST /api/auth/logout**
```json
// 204 No Content (accessToken, refreshToken 쿠키 만료 처리)
```

**POST /api/auth/refresh**
```json
// 200 Response (+ Set-Cookie: accessToken 갱신)
{ "success": true, "data": { "userId": 1 } }
```
에러: 401 UNAUTHENTICATED (refresh 쿠키 없음/만료 → 재로그인 필요)

**GET /api/auth/me**
```json
{ "success": true, "data": { "userId": 1, "username": "beam0331", "nickname": "범석" } }
```
에러: 401 UNAUTHENTICATED

### 3.2 게시판

| Method | Path | 인증 | 설명 |
|---|---|---|---|
| GET | `/api/posts` | X | 게시글 목록 조회 |
| GET | `/api/posts/{postId}` | X | 게시글 상세 조회 |
| POST | `/api/posts` | O | 게시글 작성 |
| GET | `/api/users/me/posts` | O | 내가 쓴 글 조회 |

**GET /api/posts?page=0&size=20**
```json
{
  "success": true,
  "data": {
    "content": [{ "postId": 1, "title": "...", "nickname": "...", "createdAt": "..." }],
    "page": 0, "size": 20, "totalElements": 42
  }
}
```
에러: 503 SERVICE_UNAVAILABLE(DB 장애 시 Graceful Degradation)
관련 조항: 5.2(created_at 인덱스), 2.4(페이지네이션 공통 규칙), 8.3(Graceful Degradation)

**GET /api/posts/{postId}**
```json
{ "success": true, "data": { "postId": 1, "title": "...", "content": "...", "nickname": "...", "createdAt": "...", "updatedAt": null } }
```
에러: 404 RESOURCE_NOT_FOUND

**POST /api/posts** (Header: `Idempotency-Key: <uuid>`)
```json
// Request
{ "title": "...", "content": "..." }

// 201 Response
{ "success": true, "data": { "postId": 10 } }
```
에러: 400 VALIDATION_ERROR, 401 UNAUTHENTICATED, 409 DUPLICATE_REQUEST(Idempotency-Key 재사용, 2.6 참고)
관련 조항: 8.4(멱등성), 9.3(Injection/XSS 방어), 2.6(Idempotency-Key 동작 규약)

**GET /api/users/me/posts?page=0&size=20**

로그인한 본인의 작성 글만 조회한다 (다른 사용자의 글 목록을 보는 공개 기능은 MVP 범위 밖).
```json
{
  "success": true,
  "data": {
    "content": [{ "postId": 5, "title": "...", "createdAt": "..." }],
    "page": 0, "size": 20, "totalElements": 3
  }
}
```
에러: 401 UNAUTHENTICATED
관련 조항: 5.2(`posts(user_id, created_at DESC)` 복합 인덱스), 6장(내가 쓴 글 조회, P0)

### 3.3 시스템 (Actuator)

| Method | Path | 인증 | 설명 |
|---|---|---|---|
| GET | `/actuator/health/liveness` | X | k8s livenessProbe용 (0장#2·#3, 8.5) |
| GET | `/actuator/health/readiness` | X | k8s readinessProbe용, DB 연결 상태 포함 (8.5) |
| GET | `/actuator/info` | X | 빌드/버전 정보 |

```json
// GET /actuator/health/readiness — 200 Response
{ "status": "UP", "components": { "db": { "status": "UP" } } }
```

- 이 세 엔드포인트만 외부(Ingress)에 노출하며, 그 외 Actuator 엔드포인트(`/env`, `/beans` 등)는 노출하지 않는다 (9.4 Actuator 엔드포인트 노출 제한).
- 응답 포맷은 Spring Boot Actuator 기본 포맷을 그대로 사용하며, 2.1의 `{success, data}` 봉투를 적용하지 않는다(k8s probe·모니터링 도구가 표준 Actuator 포맷을 기대하기 때문).
- 관련 조항: 0장#3(`/actuator/health` 필수), 8.5(Health Check 표준화), 9.4(Actuator 노출 제한)

---

## 4. 신규 엔드포인트 추가 시 체크리스트

새 기능(P1 이후)을 위한 엔드포인트를 추가할 때는 아래를 확인한다.

- 1장 템플릿 형식(Method/Path/인증/Request/Response/에러/관련 조항)을 그대로 따랐는가
- 개발 가이드 0장 필수 정책(특히 Rate Limiting, Injection/XSS 방어, 멱등성)을 위반하지 않는가
- 에러코드는 2.2 공통 표에 있는 것을 재사용했는가, 새로 필요하다면 표에 추가했는가
- 응답 봉투(2.1)와 페이지네이션 형식(2.4)을 동일하게 따랐는가
