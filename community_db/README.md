# community_db

`커뮤니티_프로젝트_DB_설계_가이드_v1.0.md`와 `커뮤니티_프로젝트_인프라_구축_가이드_v1.0.md` 1장에 따라, k3s 클러스터 밖의 **DB 전담 VM**에서 단독 구동할 MySQL 설정을 담는다. k8s 매니페스트가 아니라 VM에 직접 적용하는 셸/SQL 스크립트다.

## 구성

```
community_db/
├── sql/
│   ├── 01_create_database.sql   # community 스키마 생성 (utf8mb4)
│   ├── 02_create_app_user.sql   # 최소 권한(community 스키마 한정) 전용 계정 생성
│   └── 03_schema.sql            # users/posts/idempotency_keys DDL 문서화 (V1__init.sql 성격)
├── config/
│   └── mysqld-bind-address.cnf  # bind-address 설정
└── scripts/
    ├── setup_vm.sh              # 위 전체를 순서대로 실행하는 설치 스크립트
    └── setup_firewall.sh        # ufw로 3306을 사설 대역에만 허용
```

## 스키마는 누가 관리하는가

실제 테이블(`users`, `posts`, `idempotency_keys`)은 `community_was` 기동 시 Hibernate가 `ddl-auto=update`로 자동 생성한다 (DB 설계 가이드 3장). 따라서 이 VM에서는 **빈 `community` 스키마와 전용 계정만 있으면 충분**하며, `sql/03_schema.sql`을 수동 실행할 필요는 없다.

`03_schema.sql`은 두 가지 용도로 존재한다:
1. Hibernate가 실제로 생성할 스키마를 사람이 읽을 수 있는 형태로 문서화
2. DB 설계 가이드 3장이 예고한 Flyway/Liquibase 전환 시, `V1__init.sql`로 그대로 옮겨 쓸 초안

## 사용법

1. DB 전담 VM(예: `192.168.0.50` 고정 IP)에 이 폴더를 옮긴 뒤 실행:
   ```bash
   chmod +x scripts/*.sh
   ./scripts/setup_vm.sh
   ```
2. 스크립트가 `mysql_secure_installation` 완료 여부를 먼저 물어보고(직접 실행 필요), 이후 `beam` 계정 비밀번호를 화면에 표시되지 않는 방식으로 입력받는다. 이 값은 `sql/02_create_app_user.sql`(git 추적 대상, `<강력한_비밀번호로_교체>` placeholder 그대로 유지됨)을 직접 수정하지 않고 임시 파일에서만 치환해 실행한 뒤 즉시 삭제하므로, **실제 비밀번호가 git 이력에 남지 않는다**. 이 값은 이후 k8s Secret(`community-app-secret`의 `DB_PASSWORD`)과 동일해야 한다.
3. `scripts/setup_firewall.sh`는 기본값으로 `192.168.0.0/24`만 3306을 허용한다. 실제 k8s 노드 대역이 다르면 인자로 넘긴다:
   ```bash
   ./scripts/setup_firewall.sh 10.0.0.0/24
   ```

## 절대 하지 말 것

- ipTime 공유기에서 3306을 외부로 포트포워딩하지 않는다 (개발 가이드 0장 정책 #4).
- 애플리케이션 계정으로 `root`를 쓰지 않는다 — `beam` 계정도 `community` 스키마 범위로만 권한을 준다 (개발 가이드 9.6).
- `sql/02_create_app_user.sql`을 실제 비밀번호로 직접 수정한 뒤 커밋하지 않는다 — `setup_vm.sh`가 임시 파일 치환 방식으로 처리하므로 이 파일을 손으로 고칠 필요가 없다.
