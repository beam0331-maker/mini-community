# 커뮤니티 서비스 — 프런트엔드 (정적 목업)

Vue 3 + Vite로 만든 커뮤니티 MVP(P0)의 정적 프런트엔드입니다. 실제 Spring Boot
백엔드는 아직 없으며, 모든 API 호출은 브라우저 안에서 동작하는 mock 레이어가
대신 처리합니다. 화면·상태 흐름·에러 처리를 실제 백엔드 연동 전에 검증하기
위한 데모/프로토타입 용도입니다.

## 근거 문서

- `커뮤니티_프로젝트_API_명세서_v3.0.md` — 엔드포인트, 요청/응답, 에러 코드
- `커뮤니티_프로젝트_개발_가이드_v9.0.md` — MVP 기능 범위(6장), 정책(0장, 8~9장)
- `DESIGN-apple.md` — 색상/타이포/컴포넌트 디자인 토큰

## 실행 방법

```bash
npm install
npm run dev       # http://localhost:5173
npm run build     # dist/ 로 정적 빌드
npm run preview   # 빌드 결과 미리보기
```

데모 로그인 계정: `beam0331` / `P@ssw0rd123` (그 외 `yuna_dev`, `minsoo_k`도 동일 비밀번호)

## 화면 구성 (MVP P0)

| 경로 | 화면 | 인증 |
|---|---|---|
| `/` | 게시글 목록 (페이지네이션) | X |
| `/posts/:id` | 게시글 상세 | X |
| `/posts/new` | 게시글 작성 | O |
| `/my/posts` | 내가 쓴 글 | O |
| `/login` | 로그인 | X (로그인 시 접근 불가) |
| `/signup` | 회원가입 | X (로그인 시 접근 불가) |

## 디렉터리 구조

```
src/
├─ styles/          디자인 토큰(tokens.css) · 리셋/타이포(base.css) · 컴포넌트 클래스(components.css)
├─ components/       AppHeader, ErrorAlert, PaginationBar 등 공통 컴포넌트
├─ views/            페이지 단위 컴포넌트 (라우트에 1:1 매핑)
├─ router/           vue-router 설정 + 인증 가드
├─ stores/auth.js     로그인 상태(reactive) 스토어
├─ mock/             API·DB를 대신하는 mock 레이어 (아래 참고)
└─ utils/format.js    날짜 포맷 등 공통 유틸
```

## Mock 레이어 (`src/mock/`)

실제 백엔드가 없는 상태에서 API 명세서 v3.0을 그대로 흉내 낸 레이어입니다.

- **`api.js`**: 명세서 3장의 각 엔드포인트에 대응하는 `async` 함수
  (`signup`, `login`, `logout`, `me`, `listPosts`, `getPost`, `createPost`,
  `listMyPosts`). 응답은 실제 API와 동일한 `{success, data}` /
  `{content, page, size, totalElements}` 형태이며, 실패 시 실제와 동일한
  HTTP status·`code`(`VALIDATION_ERROR`, `INVALID_CREDENTIALS`,
  `ACCOUNT_LOCKED`, `DUPLICATE`, `DUPLICATE_REQUEST`,
  `RESOURCE_NOT_FOUND`, `SERVICE_UNAVAILABLE`, `TOO_MANY_REQUESTS`)를 담은
  `ApiError`를 던집니다.
- **`db.js`**: `users` / `posts` 시드 데이터. 가입·글 작성 결과는
  `localStorage`에 저장되어 새로고침해도 유지됩니다.
- **`errors.js`**: `ApiError` 클래스 정의.

### 개발 가이드 정책이 반영된 부분

- **Idempotency-Key (2.6, 8.4)**: 게시글 작성 화면 진입 시 UUID v4를 1회
  생성해 재사용하고, 동일 키+동일 본문 재요청은 첫 응답을 그대로 반환,
  동일 키+다른 본문은 `409 DUPLICATE_REQUEST`로 거부합니다. 제출 버튼은
  요청 중 비활성화해 클라이언트 측 중복 클릭도 막습니다.
- **재시도 안내 (2.5, 9.2)**: 로그인 5회 실패 시 `423 ACCOUNT_LOCKED`,
  일반 요청 과다 시 `429 TOO_MANY_REQUESTS`를 `retryAfterSeconds`와 함께
  반환하고, 화면에는 카운트다운이 표시됩니다.
- **Graceful Degradation (8.3)**: 게시글 목록 화면 하단의 `[Dev]` 체크박스로
  `503 SERVICE_UNAVAILABLE` 상황을 강제로 재현해 폴백 UI를 확인할 수
  있습니다. 데모/개발 전용이며 실제 서비스 코드에는 대응 항목이 없습니다.
- **XSS 방어 (9.3)**: 게시글 제목/본문은 `v-html` 없이 Vue 템플릿 보간만
  사용해 자동 이스케이프됩니다.

## 실제 백엔드 연동 시 변경 범위

`api.js`의 함수 시그니처와 반환 값 형태(`{success, data}` 등)를
그대로 유지한 채, 함수 내부만 아래처럼 교체하면 됩니다.

```js
// 예: listPosts
const res = await fetch(`/api/posts?page=${page}&size=${size}`, {
  credentials: 'include', // httpOnly 쿠키 자동 전송 (API 명세서 2.3)
})
const body = await res.json()
if (!body.success) throw new ApiError(res.status, body.error.code, body.error.message, body.error)
return body
```

`stores/auth.js`, `router/`, `views/` 등 상위 레이어는 mock/api.js만
바라보므로 수정할 필요가 없습니다. 단, `mock/db.js`의 `localStorage` 기반
영속화와 세션(`sessionStorage`)은 실제 백엔드 연동 시 제거 대상입니다.

## 알려진 제약

- P1 이후 기능(게시글 수정/삭제, 댓글, 이미지 업로드)은 범위에 없습니다.
- Rate Limiting/계정 잠금은 브라우저 메모리 기준으로 단순화한 것으로,
  실제 서버 측 정책(IP/계정 기준)과 수치가 다를 수 있습니다.
- Actuator/헬스체크 등 인프라 성격의 엔드포인트는 프런트엔드 범위 밖이라
  다루지 않습니다.
