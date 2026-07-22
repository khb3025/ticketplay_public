import { check } from 'k6';
import { login, pickTestUserId } from '../../lib/auth.js';
import { registerQueue, pollStatus } from '../../lib/api.js';

// 대기 순번 폴링(GET /api/reservation/{workId}/{scheduleId}/status) 베이스라인
// 실제 클라이언트는 등록 후 이 API를 반복 폴링하므로, VU당 최초 1회 등록 후 폴링만 측정한다.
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

  const res = pollStatus(WORK_ID, SCHEDULE_ID, tokens);
  check(res, {
    'pollStatus 200': (r) => r.status === 200,
  });
}
