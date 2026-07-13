# 커뮤니티 프로젝트 Git 사용법 학습 가이드 v1.0

**목적**: 이 프로젝트를 GitHub에 올리고 CI/CD를 구성하는 데(`커뮤니티_프로젝트_GitHub_배포_CICD_가이드_v1.0.md`) 필요한 Git/GitHub 지식을 실습 순서대로 정리한다. 1인 개발이지만 실무처럼 "PR을 거쳐 병합"하는 흐름을 몸에 익히는 것이 목표다.

---

## 1. Git 기본 사용법

### 1.1 핵심 개념 3단계

```
Working Directory  →  Staging Area  →  Repository(로컬)  →  Remote(GitHub)
   (실제 파일)          (git add)        (git commit)         (git push)
```

- **Working Directory**: 지금 에디터로 보고 있는 실제 파일
- **Staging Area**: "다음 커밋에 포함시킬" 변경사항을 임시로 모아두는 곳 (`git add`)
- **Repository**: 커밋 이력이 저장되는 로컬 저장소 (`git commit`)
- **Remote**: GitHub 등 원격 서버 (`git push`/`git pull`)

### 1.2 자주 쓰는 명령어

| 명령어 | 용도 |
|---|---|
| `git init` | 현재 폴더를 git 저장소로 초기화 |
| `git clone <url>` | 원격 저장소를 로컬로 복제 |
| `git status` | 무엇이 변경/스테이징됐는지 확인 (가장 자주 쓰게 될 명령어) |
| `git add <파일>` / `git add .` | 변경사항을 스테이징 |
| `git commit -m "메시지"` | 스테이징된 내용을 커밋 |
| `git log --oneline` | 커밋 이력을 한 줄씩 요약해서 확인 |
| `git diff` | 스테이징 전 변경 내용 확인 |
| `git diff --staged` | 스테이징된 변경 내용 확인 |
| `git branch` | 브랜치 목록 확인 |
| `git switch -c <이름>` | 새 브랜치 생성 후 이동 (구버전 `git checkout -b`) |
| `git switch <이름>` | 브랜치 이동 |
| `git push origin <브랜치>` | 로컬 브랜치를 원격에 업로드 |
| `git pull` | 원격의 변경사항을 가져와 현재 브랜치에 병합 |
| `git fetch` | 원격 변경사항만 가져오고 병합은 안 함(안전하게 상태만 확인할 때) |
| `git merge <브랜치>` | 다른 브랜치를 현재 브랜치에 병합 |
| `git remote -v` | 연결된 원격 저장소 주소 확인 |

### 1.3 커밋 메시지 컨벤션 (권장)

```
<type>: <요약>

예:
feat: 게시글 수정 API 추가
fix: idempotency 정리 배치 시간대 버그 수정
chore: .gitignore에 build 산출물 추가
docs: DB 설계 가이드 v1.1 갱신
```

`type` 종류: `feat`(기능 추가), `fix`(버그 수정), `chore`(빌드/설정), `docs`(문서), `refactor`(리팩터링), `test`(테스트).

---

## 2. 브랜치 전략

1인 개발이라도 `main`에 직접 커밋하지 않고, **기능 단위로 브랜치를 나눠 PR로 병합**하는 습관을 들인다.

```
main                    ← 항상 배포 가능한 상태 유지, 직접 push 금지(브랜치 보호 규칙)
 └─ feature/comment-api ← 새 기능 작업 브랜치
 └─ fix/jwt-expiry-bug  ← 버그 수정 브랜치
```

작업 흐름:

```bash
git switch main
git pull                          # 최신 상태로 갱신
git switch -c feature/comment-api # 새 브랜치 생성
# ... 코드 작업 ...
git add .
git commit -m "feat: 댓글 작성 API 추가"
git push -u origin feature/comment-api
# 이후 GitHub 웹에서 PR 생성
```

---

## 3. Pull Request(PR) 개념

### 3.1 왜 PR을 쓰는가

PR은 "이 브랜치의 변경사항을 main에 병합해도 되는지 검토해 달라"는 요청이다. 혼자 개발해도 PR을 거치면:

- 변경 내용을 diff로 한눈에 다시 검토(스스로도 실수를 더 잘 발견함)
- CI(빌드/테스트)가 자동으로 돌아 병합 전에 문제를 걸러냄
- 나중에 "이 기능이 왜 이렇게 구현됐는지" 이력이 PR 단위로 남아 추적하기 좋음

### 3.2 병합 방식 3가지

| 방식 | 설명 | 커밋 이력 |
|---|---|---|
| **Merge commit** | 두 브랜치 이력을 그대로 합치고 병합 커밋 하나 추가 | 브랜치 작업 이력이 모두 보존됨(다소 지저분할 수 있음) |
| **Squash and merge** | 브랜치의 모든 커밋을 하나로 뭉쳐서 main에 커밋 하나로 추가 | main 이력이 깔끔함(**소규모 프로젝트에 권장**) |
| **Rebase and merge** | 브랜치 커밋들을 main 위로 재배치 | 이력은 선형으로 유지되나 개념이 어려움 |

이 프로젝트처럼 PR 하나당 커밋이 여러 개(오타 수정, WIP 등) 섞이기 쉬운 1인 개발에서는 **Squash and merge**를 기본값으로 두는 걸 권장한다. (저장소 Settings → General → Pull Requests에서 기본 병합 방식 지정 가능)

---

## 4. 1인 다계정으로 PR 실습하기

혼자서도 "PR을 올리는 사람"과 "리뷰하는 사람"을 역할 분리해서 실습할 수 있다.

### 4.1 준비 — 계정 2개, SSH 키 2개

1. GitHub 계정을 하나 더 만든다 (예: 기존 `beam0331` + 리뷰 역할용 `beam0331-reviewer` 등). GitHub 이용약관상 개인이 여러 계정을 갖는 것 자체는 허용되며, 다만 한 계정으로 할 수 있는 일(자기 PR을 자기가 승인하는 등)을 여러 계정으로 우회해 조직 정책을 속이는 용도로 쓰지 않는다 — 여기서는 순수 학습 목적이다.
2. 계정마다 SSH 키를 별도로 생성한다:
   ```bash
   ssh-keygen -t ed25519 -C "main-account" -f ~/.ssh/id_ed25519_main
   ssh-keygen -t ed25519 -C "reviewer-account" -f ~/.ssh/id_ed25519_reviewer
   ```
3. 각 공개키(`*.pub`)를 해당 GitHub 계정의 Settings → SSH and GPG keys에 등록한다.
4. `~/.ssh/config`에 계정별 Host 별칭을 만든다:
   ```
   Host github-main
       HostName github.com
       User git
       IdentityFile ~/.ssh/id_ed25519_main

   Host github-reviewer
       HostName github.com
       User git
       IdentityFile ~/.ssh/id_ed25519_reviewer
   ```
5. 저장소를 clone할 때 별칭을 사용해 어느 계정으로 접속할지 구분한다:
   ```bash
   git clone git@github-main:beam0331/community-mini-project.git
   ```

### 4.2 리뷰어 계정을 협업자로 초대

메인 계정으로 저장소 Settings → Collaborators → "Add people"에서 리뷰어 계정을 초대(리뷰어 계정으로 초대 수락 필요). Private 저장소는 협업자로 초대된 계정만 PR 리뷰/승인 권한을 가진다.

### 4.3 실습 시나리오

```bash
# [메인 계정] 새 브랜치에서 작업 후 PR 생성
git switch -c feature/example
git commit -m "feat: 예시 변경"
git push -u origin feature/example
gh pr create --title "feat: 예시 변경" --body "테스트용 PR" --repo beam0331/community-mini-project
```

```bash
# [리뷰어 계정] 다른 로컬 clone(또는 GITHUB_TOKEN 재로그인) 상태에서
gh auth login   # 리뷰어 계정으로 로그인
gh pr review <PR번호> --approve --body "확인했습니다"
gh pr merge <PR번호> --squash
```

또는 GitHub 웹 UI에서 브라우저 프로필을 계정별로 분리(크롬 프로필 2개, 혹은 시크릿창)해서 리뷰어 계정으로 로그인 후 PR 페이지에서 "Approve" → "Squash and merge" 버튼을 눌러도 동일하다.

> 브랜치 보호 규칙에 "Require approvals: 1"을 걸어두면, 메인 계정 혼자서는 자기 PR을 병합할 수 없고 반드시 리뷰어 계정의 승인이 있어야 "Merge" 버튼이 활성화되는 것까지 실제 팀 환경처럼 재현할 수 있다.

---

## 5. GitHub Actions 기초

### 5.1 워크플로 파일 구조

`.github/workflows/` 아래 YAML 파일 하나가 워크플로 하나다.

```yaml
name: CI                      # Actions 탭에 표시될 이름
on:                            # 언제 실행할지(트리거)
  pull_request:
    branches: [main]
jobs:                          # 실행할 작업들(병렬 실행 가능)
  test:
    runs-on: ubuntu-latest     # 실행 환경(GitHub-hosted) 또는 self-hosted
    steps:                     # 순차 실행되는 단계들
      - uses: actions/checkout@v4   # 저장소 코드 체크아웃(거의 항상 첫 단계)
      - run: echo "hello"           # 셸 명령 직접 실행
```

### 5.2 알아둘 핵심 개념

| 개념 | 설명 |
|---|---|
| `on` | 트리거 이벤트 — `push`, `pull_request`, `schedule`(cron), `workflow_dispatch`(수동 실행) 등 |
| `jobs` | 워크플로 안의 작업 단위. 기본적으로 서로 병렬 실행, `needs:`로 순서 지정 가능 |
| `steps` | job 안에서 순차 실행되는 최소 단위 |
| `uses` | 남이 만든 재사용 가능한 Action(예: `actions/checkout@v4`)을 가져다 씀 |
| `run` | 셸 명령을 직접 실행 |
| `secrets` | 저장소 Settings → Secrets에 등록한 민감값(`${{ secrets.MY_TOKEN }}`)을 워크플로에서 참조 |
| `runs-on: self-hosted` | GitHub가 아니라 내가 직접 등록한 러너(예: k3s VM)에서 실행 |

### 5.3 이 프로젝트에서 실제로 쓰는 흐름

`커뮤니티_프로젝트_GitHub_배포_CICD_가이드_v1.0.md` 3장에서 다루는 두 워크플로가 여기서 배운 개념을 그대로 사용한다:

- `ci.yml`: PR을 열 때마다(`on: pull_request`) 자동 실행 → 백엔드 테스트/프론트 빌드가 통과해야 리뷰어가 승인·병합할 근거가 생김
- `cd.yml`: main에 merge되면(`on: push`) 자동 실행 → GHCR 이미지 빌드/푸시(클라우드 러너) 후 self-hosted runner가 실제 클러스터에 배포

즉 4장에서 실습한 "PR 승인 → 병합" 흐름 뒤에 `cd.yml`이 자동으로 이어붙는 것이 최종 목표 형태다.

---

## 6. 버전 관리

| 버전 | 날짜 | 변경 내용 |
|---|---|---|
| v1.0 | 2026-07-13 | 최초 작성. Git 기본 명령어, 브랜치 전략, PR 개념과 병합 방식 비교, 1인 다계정(SSH 키 분리, 협업자 초대, 브랜치 보호 규칙)으로 PR 실습하는 절차, GitHub Actions 워크플로 기초 개념 정리 |
