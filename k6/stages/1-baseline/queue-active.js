import { check } from 'k6';
import { login, pickTestUserId } from '../../lib/auth.js';
import { registerQueue, checkActive } from '../../lib/api.js';

// 입장 가능 여부 확인(GET /api/reservation/{workId}/{scheduleId}/active) 베이스라인
// VU당 최초 1회 대기열 등록 후, active 조회만 반복 측정한다.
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

const WORK_ID = 1;
const SCHEDULE_ID = 1;

let tokens = null;

export default function () {
  if (!tokens || !tokens.accessToken) {
    tokens = login(pickTestUserId());
    registerQueue(WORK_ID, SCHEDULE_ID, tokens);
  }

  const res = checkActive(WORK_ID, SCHEDULE_ID, tokens);
  check(res, {
    'checkActive 200': (r) => r.status === 200,
  });
}
