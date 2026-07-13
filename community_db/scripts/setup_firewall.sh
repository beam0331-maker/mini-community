#!/usr/bin/env bash
# 인프라 구축 가이드 v1.0 1.4
# k8s 노드가 속한 사설 대역에서만 3306을 허용하고 나머지는 전부 차단한다.
# 절대 하지 말 것: ipTime 공유기에서 3306을 외부로 포트포워딩하지 않는다.
set -euo pipefail

PRIVATE_SUBNET="${1:-192.168.0.0/24}"

sudo ufw allow from "${PRIVATE_SUBNET}" to any port 3306 proto tcp
sudo ufw deny 3306
sudo ufw enable
