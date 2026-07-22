import { check } from 'k6';
import { login, pickTestUserId } from '../../lib/auth.js';
import { claimSeat } from '../../lib/api.js';

// 좌석 선점(POST /api/seat/{scheduleId}/{seatId}/claim) 베이스라인
// VU마다 서로 다른 좌석(RZ{VU 번호})을 사용해 경쟁 없이 순수 처리량/응답시간만 측정한다.
// (동일 좌석에 대한 경쟁 상황은 2단계 seat-contention.js에서 별도로 다룬다.)
export const options = {
  stages: [
    { duration: '10s', target: 50 }, // ramp-up: 0 -> 50
    { duration: '30s', target: 50 }, // steady state: 50 유지
    { duration: '10s', target: 0 },  // ramp-down: 50 -> 0
  ],
  thresholds: {
    http_req_duration: ['p(95)<1000'],
    http_req_failed: ['rate<0.01'],
  },
};

const SCHEDULE_ID = 1;

let tokens = null;

export default function () {
  if (!tokens || !tokens.accessToken) {
    tokens = login(pickTestUserId());
  }

  const seatId = `RZ${__VU}`;
  const res = claimSeat(SCHEDULE_ID, seatId, tokens);
  check(res, {
    'claimSeat 200': (r) => r.status === 200,
  });
}
