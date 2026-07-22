import { check } from 'k6';
import { login, pickTestUserId } from '../../lib/auth.js';
import { claimSeat, confirmPayment } from '../../lib/api.js';

// 결제 확정(POST /api/payment/confirm) 베이스라인
//
// [중요] paymentService.confirmPayment()는 서버가 보유한 토스 시크릿키로 실제 토스 결제승인 API를
// 호출한다. 진짜 성공 응답을 받으려면 토스 테스트 결제창을 거쳐 발급된 실제 paymentKey가 필요하며,
// k6에서 다량의 실제 paymentKey를 미리 확보하는 것은 비현실적이다 (1회성 키).
//
// 그래서 서버를 toss.payments.mock-enabled=true로 기동해 이 베이스라인을 돌린다. 이 모드에서는
// TossPaymentClient가 실제 Toss 호출 없이 항상 승인 성공을 반환하므로, 더미 paymentKey로도
// confirmPayment가 200을 받고 DB 쓰기 경로(Reservation/Ticket/Payment 저장)까지 실제로 실행된다.
// mock이 꺼진 서버에 그대로 돌리면 여전히 전부 실패(500)하는 게 정상이다.
// 실제 Toss 연동 자체(진짜 결제창 → confirm)는 Playwright로 별도 스모크 테스트로 검증한다.
export const options = {
  stages: [
    { duration: '10s', target: 50 }, // ramp-up: 0 -> 50
    { duration: '30s', target: 50 }, // steady state: 50 유지
    { duration: '10s', target: 0 },  // ramp-down: 50 -> 0
  ],
  thresholds: {
    http_req_duration: ['p(95)<2000'],
    http_req_failed: ['rate<0.05'], // mock-enabled=true로 기동된 서버 대상 실행 시에만 유효
  },
};

const SCHEDULE_ID = 1;
const WORK_ID = 1;

let tokens = null;

export default function () {
  if (!tokens || !tokens.accessToken) {
    tokens = login(pickTestUserId());
  }

  // claimSeat를 iteration마다 고유 seatId로 호출한다. VU당 1회만 호출하면 confirmPayment가
  // 성공하는 1회차 이후에는 선점 좌석이 없어(releaseByUser로 해제됨) 매번 실패하게 된다.
  const seatId = `RZ${__VU}_${__ITER}`;
  const claimRes = claimSeat(SCHEDULE_ID, seatId, tokens);
  check(claimRes, { 'claimSeat 200': (r) => r.status === 200 });

  const res = confirmPayment(
    {
      paymentKey: `dummy-key-${__VU}-${__ITER}`,
      orderId: `dummy-order-${__VU}-${__ITER}`,
      amount: 10000,
      scheduleId: SCHEDULE_ID,
      workId: WORK_ID,
    },
    tokens
  );

  check(res, {
    'confirmPayment 200': (r) => r.status === 200,
  });
}
