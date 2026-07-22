#!/usr/bin/env bash
# 결제 확정(confirmPayment) 부하테스트 후 DB를 초기 시드 상태로 되돌리는 스크립트
#
# toss.payments.mock-enabled=true로 confirmPayment를 반복 호출하면 매 성공 건마다
# Seat/Ticket/Reservation/ReservationItem/Payment row가 새로 쌓인다(중복 방지 로직 없음).
# R__initData.sql은 Flyway repeatable migration이라 앱을 재시작한다고 매번 재실행되지
# 않으므로(체크섬이 바뀌었거나 최초 1회일 때만 실행됨), Flyway를 거치지 않고 SQL 파일을
# MariaDB 컨테이너에 직접 재실행해 데이터를 리셋한다.
#
# 사용법: ./reset-payment-test-data.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
set -a
source "${ROOT_DIR}/.env"
set +a

SQL_FILE="$(dirname "$0")/../../src/main/resources/db/migration/local/R__initData.sql"

echo "R__initData.sql 재실행 중... (${SQL_FILE})"
docker exec -i ticketPlayProd mariadb -u"${DB_USERNAME:?DB_USERNAME가 .env에 설정되어야 합니다}" -p"${DB_PASSWORD:?DB_PASSWORD가 .env에 설정되어야 합니다}" ticketPlay < "${SQL_FILE}"
echo "완료: payment/reservation/ticket/seat 등 데이터가 초기 시드 상태로 리셋되었습니다."
