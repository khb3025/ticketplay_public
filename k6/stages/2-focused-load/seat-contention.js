import { check } from 'k6';
import { Counter } from 'k6/metrics';
import { login, pickTestUserId } from '../../lib/auth.js';
import { claimSeat } from '../../lib/api.js';

// 좌석 선점 동시성 재현: 동일 좌석에 서로 다른 유저(user01~user25, 서로 다른 실제 계정)가
// 거의 동시에 claim 요청을 보내 정확히 1건만 성공하는지 확인한다.
//
// claim API는 성공/충돌 여부와 무관하게 항상 HTTP 200을 반환하고, 결과는 응답 바디의
// data 필드(SUCCESS | ALREADY_MINE | TAKEN)로 구분된다 (SeatApiController 확인).
// per-vu-iterations executor는 지정한 VU 전체를 테스트 시작 시점에 동시에 기동하므로
// "거의 동시 요청"을 재현하는 데 적합하다.
//
// seatId는 10분(Redis TTL) 단위로 자동 회전시켜, 같은 seatId로 재실행해도 이전 실행의
// 선점 정보(TTL 만료 전)와 충돌하지 않도록 했다. 즉시 재실행하려면 아래 사후 검증 스크립트의
// 안내대로 Redis 키를 수동 삭제한 뒤 실행한다.
const CONTENDER_VUS = 25; // TEST_USER_POOL(user01~user30) 내에서 겹치지 않게 유지
const SCHEDULE_ID = 1;
const SEAT_ID = `RCONTEST${Math.floor(Date.now() / 1000 / 600)}`;

export const options = {
  scenarios: {
    seatContention: {
      executor: 'per-vu-iterations',
      vus: CONTENDER_VUS,
      iterations: 1,
      maxDuration: '30s',
    },
  },
};

const claimSuccess = new Counter('claim_success');
const claimAlreadyMine = new Counter('claim_already_mine');
const claimTaken = new Counter('claim_taken');

export default function () {
  const tokens = login(pickTestUserId());

  const res = claimSeat(SCHEDULE_ID, SEAT_ID, tokens);
  check(res, { 'claimSeat 200': (r) => r.status === 200 });

  const result = res.status === 200 ? res.json('data') : null;
  if (result === 'SUCCESS') claimSuccess.add(1);
  else if (result === 'ALREADY_MINE') claimAlreadyMine.add(1);
  else if (result === 'TAKEN') claimTaken.add(1);

  if (__VU === 1) {
    console.log(`SCHEDULE_ID=${SCHEDULE_ID} SEAT_ID=${SEAT_ID} (사후 검증 시 이 값 사용)`);
  }
}
