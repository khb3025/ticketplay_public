#!/usr/bin/env bash
# 좌석 선점 동시성 테스트(seat-contention.js) 사후 검증 스크립트
#
# 좌석 선점은 DB가 아닌 Redis에만 기록된다 (SeatReservationService, key: seat:{scheduleId}:{seatId} -> userId,
# TTL 10분). Lua 스크립트(SETNX 방식)로 원자적으로 처리되므로 정상적이라면 항상 정확히 1명만 값을 갖는다.
# 이 스크립트는 그 결과를 실제로 확인하는 용도이며, k6 실행 로그에 출력된 SCHEDULE_ID/SEAT_ID 값을 그대로 사용한다.
#
# 사용법: ./verify-seat-contention.sh <scheduleId> <seatId>
# 예시  : ./verify-seat-contention.sh 1 RCONTEST123456

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
set -a
source "${ROOT_DIR}/.env"
set +a
REDIS_PASSWORD="${REDIS_PASSWORD:?REDIS_PASSWORD가 .env에 설정되어야 합니다}"

SCHEDULE_ID="${1:?사용법: $0 <scheduleId> <seatId>}"
SEAT_ID="${2:?사용법: $0 <scheduleId> <seatId>}"
REDIS_KEY="seat:${SCHEDULE_ID}:${SEAT_ID}"

echo "조회 대상 키: ${REDIS_KEY}"

OWNER=$(docker exec ticketPlayRedis redis-cli -a "${REDIS_PASSWORD}" --no-auth-warning GET "${REDIS_KEY}")
TTL=$(docker exec ticketPlayRedis redis-cli -a "${REDIS_PASSWORD}" --no-auth-warning TTL "${REDIS_KEY}")

if [ -z "${OWNER}" ] || [ "${OWNER}" = "(nil)" ]; then
  echo "결과: 키 없음 (TTL 만료됨 또는 잘못된 scheduleId/seatId)"
  exit 1
fi

echo "최종 선점자(userId): ${OWNER}"
echo "남은 TTL(초): ${TTL}"
echo ""
echo "검증 방법: k6 실행 결과의 claim_success 카운터가 정확히 1이고,"
echo "위 최종 선점자가 claim_success를 기록한 유저와 일치하면 중복 선점 없이 정상 동작한 것입니다."
echo ""
echo "같은 seatId로 즉시 재테스트하려면 아래 명령으로 키를 먼저 삭제하세요:"
echo "  docker exec ticketPlayRedis redis-cli -a \"\${REDIS_PASSWORD}\" --no-auth-warning DEL ${REDIS_KEY}"
