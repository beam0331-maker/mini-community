#!/usr/bin/env bash
# 인프라 구축 가이드 v1.0 1장 - DB 전담 VM에서 실행하는 MySQL 설치 스크립트.
# 이 VM은 MySQL 전용이며 다른 워크로드를 올리지 않는다.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DB_DIR="$(dirname "${SCRIPT_DIR}")"

echo "[1/5] MySQL 설치"
sudo apt update
sudo apt install -y mysql-server

echo "[2/5] mysql_secure_installation은 대화형이라 자동화하지 않는다. 직접 실행해서"
echo "      root 비밀번호 설정 / 익명 사용자 제거 / 원격 root 로그인 제거 / test DB 삭제를 진행할 것:"
echo "      sudo mysql_secure_installation"
read -rp "mysql_secure_installation을 완료했으면 Enter를 눌러 계속..." _

echo "[3/5] bind-address 설정 적용"
sudo cp "${DB_DIR}/config/mysqld-bind-address.cnf" /etc/mysql/mysql.conf.d/mysqld-bind-address.cnf
sudo systemctl restart mysql

echo "[4/5] 스키마 및 전용 계정(beam) 생성 (root 비밀번호 입력 필요)"
mysql -u root -p < "${DB_DIR}/sql/01_create_database.sql"

# beam 계정 비밀번호는 화면에 표시되지 않게 입력받아, 추적 대상 SQL 파일은 건드리지 않고
# 임시 파일에서만 치환한 뒤 즉시 삭제한다 (git 이력에 실제 비밀번호가 남지 않도록).
read -rsp "beam 계정 비밀번호를 입력하세요 (입력값은 표시되지 않음): " APP_DB_PASSWORD
echo
TMP_SQL="$(mktemp)"
trap 'rm -f "${TMP_SQL}"' EXIT
sed "s/<강력한_비밀번호로_교체>/${APP_DB_PASSWORD}/" "${DB_DIR}/sql/02_create_app_user.sql" > "${TMP_SQL}"
mysql -u root -p < "${TMP_SQL}"
rm -f "${TMP_SQL}"

mysql -u root -p < "${DB_DIR}/sql/03_schema.sql"

echo "[5/5] 방화벽 설정 (k8s 노드 사설 대역만 3306 허용)"
"${SCRIPT_DIR}/setup_firewall.sh"

echo "완료. beam 계정으로 접속 테스트: mysql -u beam -p -h 127.0.0.1 community"
