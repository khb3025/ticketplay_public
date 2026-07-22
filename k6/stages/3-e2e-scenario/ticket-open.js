import { check, sleep } from 'k6';
import { Trend, Counter } from 'k6/metrics';
import { login, pickTestUserId } from '../../lib/auth.js';
import { registerQueue, checkActive, claimSeat, confirmPayment } from '../../lib/api.js';

// "티켓 오픈 1분" E2E 시나리오
// 로그인 → 대기열 등록 → (3초 폴링) → active 확인 → 좌석 선점 → 결제 확정
// 을 하나의 가상유저 흐름으로 묶어 실제 오픈 순간의 유저 행동을 재현한다.
//
// [결제 확정 관련 제약 - Task 3/4에서 합의한 A+B 방침과 동일하게 적용]
// confirmPayment()는 서버가 실제 토스 결제승인 API를 호출하므로, 더미 paymentKey로는
// 200을 받을 수 없다 (유효한 키는 토스 테스트 결제창을 실제로 거쳐야만 발급됨). 따라서 이 E2E
// 시나리오에서도 결제 단계는 "TTL 연장 확인 → 토스 API 왕복 실패 응답까지의 흐름이 끝까지
// 도는지"를 측정하는 데 목적을 두고, 응답 수신 여부만 확인한다. 실제 결제 성공까지 포함한
// 전체 성공 흐름은 Playwright로 토스 테스트 결제를 거쳐 별도 스모크 테스트로 검증해야 한다.
export const options = {
  scenarios: {
    ticketOpen: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '20s', target: 100 },
        { duration: '20s', target: 300 },
        { duration: '20s', target: 300 },
        { duration: '10s', target: 0 },
      ],
      gracefulRampDown: '30s',
    },
  },
  thresholds: {
    'e2e_flow_duration': ['p(95)<70000'],
  },
};

const WORK_ID = 1;
const SCHEDULE_ID = 1;
const POLL_INTERVAL_SECONDS = 3;
const MAX_POLL_ATTEMPTS = 20; // 최대 60초 대기

// 로그인 시작 ~ 결제 확정 응답까지의 전체 흐름 소요시간
const e2eFlowDuration = new Trend('e2e_flow_duration', true);
const flowCompleted = new Counter('flow_completed');
const flowTimedOut = new Counter('flow_timed_out');

export default function () {
  const flowStartedAt = Date.now();
  const userId = pickTestUserId();
  const tokens = login(userId);
  check(tokens, { '로그인 성공': (t) => !!t.accessToken });
  if (!tokens.accessToken) return;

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

  if (!active) {
    flowTimedOut.add(1);
    return;
  }

  const seatId = `RE2E${__VU}`;
  const claimRes = claimSeat(SCHEDULE_ID, seatId, tokens);
  check(claimRes, { 'claimSeat 200': (r) => r.status === 200 });

  const paymentRes = confirmPayment(
    {
      paymentKey: `dummy-key-${__VU}-${__ITER}`,
      orderId: `dummy-order-${__VU}-${__ITER}`,
      amount: 10000,
      scheduleId: SCHEDULE_ID,
      workId: WORK_ID,
    },
    tokens
  );
  check(paymentRes, { '결제 응답 수신(타임아웃 아님)': (r) => r.status !== 0 });

  e2eFlowDuration.add(Date.now() - flowStartedAt);
  flowCompleted.add(1);
}
