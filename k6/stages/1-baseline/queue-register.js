import { check } from 'k6';
import { login, pickTestUserId } from '../../lib/auth.js';
import { registerQueue } from '../../lib/api.js';

// 대기열 등록(POST /api/reservation/{workId}/{scheduleId}) 베이스라인
// VU 10~50 수준으로 정상 상태 응답시간/에러율 기준선을 측정한다.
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
  }

  const res = registerQueue(WORK_ID, SCHEDULE_ID, tokens);
  check(res, {
    'registerQueue 200': (r) => r.status === 200,
  });
}
