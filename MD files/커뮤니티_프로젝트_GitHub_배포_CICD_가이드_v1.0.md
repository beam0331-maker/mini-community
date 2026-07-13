# 커뮤니티 프로젝트 GitHub 업로드 & 인프라 테스트 & CI/CD 구성 가이드 v1.0

**근거 문서**: `커뮤니티_프로젝트_인프라_구축_가이드_v1.0.md`, `community_db/README.md`

**진행 순서**: 이 문서는 아래 3단계를 **반드시 이 순서대로** 진행하는 것을 전제로 작성됐다.

```
[ ] 1. GitHub 업로드 (코드 저장소 구성)
[ ] 2. 인프라 테스트 (CI/CD 없이 손으로 먼저 배포해서 성공 경로를 확인)
[ ] 3. CI/CD 구성 (검증된 수동 절차를 파이프라인으로 자동화)
```

**왜 이 순서인가**: CI/CD를 먼저 만들면 "파이프라인 스크립트가 잘못된 건지, 인프라 자체가 안 되는 건지" 구분이 안 돼서 디버깅이 두 배로 힘들다. 사람이 손으로 한 번 성공시킨 절차만 자동화 대상으로 삼는다.

---

## 1. GitHub 업로드

### 1.1 저장소 구조 결정 — 모노레포

`community_web`(Vue), `community_was`(Spring Boot), `community_db`(VM 설정 스크립트) 세 폴더를 **하나의 저장소**에 담는 모노레포 구조를 권장한다.

- 세 폴더가 하나의 서비스를 구성하는 밀접한 관계이고, API 명세서 변경처럼 프론트/백엔드를 같이 고쳐야 하는 일이 잦다.
- 1인 개발 단계에서 저장소를 여러 개로 쪼개면 커밋 이력이 흩어져 "이 변경이 왜 필요했는지" 추적이 오히려 어려워진다.
- 규모가 커지고 팀이 나뉘면 그때 분리해도 늦지 않다.

### 1.2 `.gitignore` 작성

커밋하면 안 되는 것들을 먼저 걸러낸다.

```gitignore
# community_was (Gradle/Spring Boot)
community_was/build/
community_was/bin/
community_was/.gradle/
community_was/HELP.md

# community_web (Vite/Vue)
community_web/node_modules/
community_web/dist/

# 민감정보 — 절대 커밋 금지
**/*.env
**/application-secret.yml
community_db/sql/02_create_app_user.sql.local
*.pem
*.key

# OS/에디터
.DS_Store
Thumbs.db
.vscode/*
!.vscode/extensions.json
```

> **주의**: `community_db/sql/02_create_app_user.sql`은 비밀번호가 `<강력한_비밀번호로_교체>` 플레이스홀더 상태로만 커밋한다. 실제 비밀번호로 채운 사본을 별도 파일(`.local` 등)로 만들어 `.gitignore`에 걸어두는 습관을 들인다.

### 1.3 초기 커밋 및 업로드

```bash
cd "A:\개인 작업\community_mini_project"
git init
git add .gitignore
git add community_web community_was community_db *.md
git status   # 민감정보/빌드산출물이 안 끼었는지 반드시 육안 확인
git commit -m "chore: initial commit"
```

GitHub에서 새 저장소 생성(Private 권장 — MVP 단계에서 인프라 구조/도메인이 공개되는 것을 막기 위함) 후:

```bash
git remote add origin https://github.com/<username>/community-mini-project.git
git branch -M main
git push -u origin main
```

### 1.4 브랜치 보호 규칙 (main)

GitHub 저장소 → Settings → Branches → `main`에 규칙 추가:

- "Require a pull request before merging" 체크 — main에 직접 push 금지, 반드시 PR을 거치도록 강제
- (선택) "Require status checks to pass before merging" — 3단계에서 CI를 구성한 뒤 여기 체크

---

## 2. 인프라 테스트 (CI/CD 없이 수동 검증)

인프라 구축 가이드의 절차를 **사람이 손으로 한 번 끝까지 실행**해서 "이 순서대로 하면 된다"는 사실 자체를 검증한다.

### 2.1 체크리스트

```
[ ] VM 2대 생성 (k3s 노드 VM, DB 전담 VM)
[ ] community_db/scripts/setup_vm.sh로 DB VM 셋업 완료
[ ] k3s 설치 + Traefik Gateway API 활성화 (인프라 가이드 2장)
[ ] MetalLB 설치 (인프라 가이드 3장)
[ ] cert-manager + ClusterIssuer (인프라 가이드 4장)
[ ] 로컬 PC에서 docker build → GHCR push (인프라 가이드 5장) — 이 시점은 수동
[ ] k8s Secret 생성 (인프라 가이드 6장)
[ ] Deployment/Service/Gateway/HTTPRoute 적용 (인프라 가이드 7장)
[ ] ipTime DDNS + 포트포워딩 (인프라 가이드 8장)
[ ] curl로 헬스체크 통과, 브라우저로 회원가입~게시글 작성까지 실제 시나리오 확인 (인프라 가이드 9장)
```

이 체크리스트를 처음부터 끝까지 통과해야 3단계로 넘어간다. 여기서 막히는 항목이 있으면 그건 **CI/CD 문제가 아니라 인프라 문제**이므로 먼저 해결한다.

### 2.2 이 단계에서 반드시 기록해 둘 것

CI/CD 워크플로 작성 시 그대로 옮겨 쓸 값들이므로 메모해 둔다.

- GHCR 이미지 이름/태그 규칙 (`ghcr.io/<username>/community-was:latest` 등)
- k3s API 서버 접속 정보(kubeconfig) — **외부에 노출 금지**(인프라 가이드 8.2, 6443 포트포워딩 안 함)
- Deployment/Service 리소스 이름 (`backend`, `frontend`, `backend-svc`, `frontend-svc`)

---

## 3. CI/CD 구성 (GitHub Actions)

### 3.1 이 프로젝트의 핵심 제약 — 클러스터가 인터넷에서 닫혀 있음

인프라 가이드 8.2 정책상 k3s API(6443)를 외부로 포트포워딩하지 않는다. 즉 **GitHub이 기본 제공하는 클라우드 실행기(GitHub-hosted runner)는 이 클러스터에 `kubectl apply`를 직접 할 수 없다.** 이건 워크플로를 짜기 전에 반드시 정해야 하는 구조적 결정이다.

| 방식 | 설명 | 이 프로젝트 적합도 |
|---|---|---|
| **Self-hosted runner** | k3s 노드 VM(또는 별도 관리용 VM) 안에 GitHub Actions runner를 직접 설치해서, 클러스터 내부에서 `kubectl`을 실행 | **권장** — 6443을 열 필요가 없고, 구성이 단순함 |
| SSH 터널 + GitHub-hosted runner | 클라우드 러너가 SSH로 k3s 노드에 접속해 원격으로 kubectl 실행 | 가능은 하나 SSH 키 관리 부담, 22 포트를 열어야 하는 등 노출면이 늘어남 |
| GitOps(ArgoCD/Flux) pull 방식 | 클러스터 안의 에이전트가 Git 저장소를 주기적으로 확인해 스스로 반영(push가 아니라 pull) | 가장 안전하지만 이 프로젝트 규모(1인, MVP)엔 과함 — 차기 검토 |

이 문서는 **Self-hosted runner** 방식을 기준으로 작성한다.

### 3.2 Self-hosted runner 등록

k3s 노드 VM에서:

1. GitHub 저장소 → Settings → Actions → Runners → "New self-hosted runner" 안내를 그대로 따라 runner 바이너리 다운로드/등록
2. runner를 systemd 서비스로 등록해 VM 재부팅 후에도 자동 기동되게 설정(`./svc.sh install && ./svc.sh start`)
3. 이 VM에는 이미 `kubectl`(k3s 설치 시 함께 설치됨)과 `docker`가 있어야 워크플로에서 바로 사용 가능

### 3.3 워크플로 분리 — CI(빌드/테스트)와 CD(배포)

`.github/workflows/ci.yml` — PR마다 실행, GitHub-hosted runner 사용 (빌드/테스트는 클러스터 접근이 필요 없으므로 굳이 self-hosted를 쓸 이유가 없다):

```yaml
name: CI
on:
  pull_request:
    branches: [main]

jobs:
  backend-test:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: community_was
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - run: ./gradlew test --no-daemon

  frontend-build:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: community_web
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
      - run: npm ci
      - run: npm run build
```

`.github/workflows/cd.yml` — main에 merge됐을 때만 실행, 이미지 빌드/푸시는 클라우드 러너, 실제 클러스터 배포는 self-hosted runner:

```yaml
name: CD
on:
  push:
    branches: [main]

jobs:
  build-and-push:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - name: Build & push backend
        run: |
          docker build -t ghcr.io/${{ github.repository_owner }}/community-was:${{ github.sha }} ./community_was
          docker push ghcr.io/${{ github.repository_owner }}/community-was:${{ github.sha }}
      - name: Build & push frontend
        run: |
          docker build -t ghcr.io/${{ github.repository_owner }}/community-web:${{ github.sha }} ./community_web
          docker push ghcr.io/${{ github.repository_owner }}/community-web:${{ github.sha }}

  deploy:
    needs: build-and-push
    runs-on: self-hosted   # k3s 노드 VM 위의 runner
    steps:
      - uses: actions/checkout@v4
      - name: Update image tag & apply
        run: |
          kubectl set image deployment/backend backend=ghcr.io/${{ github.repository_owner }}/community-was:${{ github.sha }}
          kubectl set image deployment/frontend frontend=ghcr.io/${{ github.repository_owner }}/community-web:${{ github.sha }}
          kubectl rollout status deployment/backend
          kubectl rollout status deployment/frontend
```

> `GITHUB_TOKEN`은 GitHub Actions가 워크플로마다 자동으로 발급하는 임시 토큰으로, GHCR push 권한(`packages: write`)만 워크플로 상단에 `permissions:`로 명시하면 별도 PAT 없이 쓸 수 있다.

### 3.4 GHCR 이미지 태그 전략

인프라 가이드 5.3은 `:latest` 고정 태그를 예시로 들었지만, CI/CD 도입 이후에는 **커밋 SHA를 태그로 사용**하는 것을 권장한다(`${{ github.sha }}`). `:latest`는 어떤 배포가 어떤 커밋인지 추적이 안 되고, 롤백 시 "이전 이미지가 정확히 뭐였는지" 알 방법이 없다.

### 3.5 롤백 절차 (수동)

CI/CD가 실패하거나 배포 후 문제가 발견되면:

```bash
kubectl rollout undo deployment/backend
kubectl rollout undo deployment/frontend
```

또는 특정 커밋 SHA로 명시적으로 되돌린다:

```bash
kubectl set image deployment/backend backend=ghcr.io/<username>/community-was:<이전_커밋_SHA>
```

---

## 4. 트러블슈팅

| 증상 | 확인할 것 |
|---|---|
| self-hosted runner가 "Offline"으로 표시됨 | VM에서 `./svc.sh status`로 runner 서비스 상태 확인, VM 자체가 꺼져 있지 않은지 |
| CD job에서 `kubectl` 명령이 권한 오류 | runner를 구동하는 VM 계정이 `~/.kube/config`에 접근 가능한지, k3s 설치 시 생성된 kubeconfig 권한 확인 |
| GHCR push 시 403 | 워크플로 `permissions: packages: write` 누락 여부, 저장소 Settings → Actions → General에서 "Read and write permissions" 허용 여부 |
| PR CI는 통과했는데 CD에서 빌드 실패 | CI는 `pull_request` 이벤트, CD는 `push`(merge 이후) 이벤트라 실행 시점의 코드가 다를 수 있음 — merge commit 기준으로 재현 |

---

## 5. 버전 관리

| 버전 | 날짜 | 변경 내용 |
|---|---|---|
| v1.0 | 2026-07-13 | 최초 작성. GitHub 업로드(모노레포, .gitignore, 브랜치 보호) → 인프라 수동 테스트 체크리스트 → GitHub Actions CI/CD(self-hosted runner 필요성과 이유, CI/CD workflow 예시, 이미지 태그 전략, 롤백 절차) 순서로 정리 |
