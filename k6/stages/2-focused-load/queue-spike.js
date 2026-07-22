import { check, sleep } from 'k6';
import { Trend, Counter } from 'k6/metrics';
import { login, pickTestUserId } from '../../lib/auth.js';
import { registerQueue, checkActive } from '../../lib/api.js';

// 대기열 몰림(티켓 오픈 순간) 재현
//
// 로컬 프리테스트 결과(사전 검증): ramp-up 방식으로 VU 500 → 에러율 0%, p95 ~700ms /
// VU 1000 → 에러율 0%, p95 ~1.3s. 순간 스파이크(constant-vus)로 500 VU를 한 번에 투입하면
// 로그인 응답이 비어오며 스크립트가 죽는 현상을 확인했다 - 반드시 ramp-up으로 목표치까지 올려야 한다.
// 계획상 범위(1,000~5,000 VU)의 하한인 1,000 VU를 로컬 검증 기준 목표치로 확정한다.
export const options = {
  stages: [
    { duration: '20s', target: 300 },
    { duration: '20s', target: 700 },
    { duration: '20s', target: 1000 },
    { duration: '20s', target: 1000 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    'activation_delay': ['p(95)<60000'],
  },
};

const WORK_ID = 1;
const SCHEDULE_ID = 1;
const POLL_INTERVAL_SECONDS = 3;
const MAX_POLL_ATTEMPTS = 20; // 3초 * 20 = 최대 60초 대기

// 대기열 등록 시각 ~ active(입장 가능) 확인 시각까지의 지연시간
const activationDelay = new Trend('activation_delay', true);
const activationTimeouts = new Counter('activation_timeouts');

let tokens = null;

export default function () {
  if (!tokens || !tokens.accessToken) {
    tokens = login(pickTestUserId());
  }

  const registeredAt = Date.now();
  const registerRes = registerQueue(WORK_ID, SCHEDULE_ID, tokens);
  check(registerRes, { 'registerQueue 200': (r) => r.status === 200 });

  let active = false;
  for (let attempt = 0; attempt < MAX_POLL_ATTEMPTS; attempt++) {
    sleep(POLL_INTERVAL_SECONDS);

    const activeRes = checkActive(WORK_ID, SCHEDULE_ID, tokens);
    if (activeRes.status === 200 && activeRes.json('data') === true) {
      active = true;
      break;
    }
  }

  if (active) {
    activationDelay.add(Date.now() - registeredAt);
  } else {
    activationTimeouts.add(1);
  }
}
