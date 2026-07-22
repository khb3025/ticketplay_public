import http from 'k6/http';
import { BASE_URL } from './config.js';
import { authHeaders } from './auth.js';

const jsonHeaders = (tokens) => {
  const h = authHeaders(tokens);
  h.headers['Content-Type'] = 'application/json';
  return h;
};

// 요청 종류별로 http_req_duration/http_req_failed를 따로 집계하기 위한 태그.
// claimSeat처럼 URL에 동적 값(seatId)이 들어가는 요청은 태그가 없으면 k6가 요청마다 다른 URL로
// 잡아 지표가 쪼개지므로, 태그로 고정된 이름을 붙여 하나로 묶는다.
const withName = (params, name) => {
  params.tags = { name };
  return params;
};

// ── 대기열 (ReservationApiController: /api/reservation) ────────────────────

// 대기열 등록 (waiting.html 진입 시 최초 1회)
export function registerQueue(workId, scheduleId, tokens) {
  return http.post(
    `${BASE_URL}/api/reservation/${workId}/${scheduleId}`,
    null,
    withName(authHeaders(tokens), 'registerQueue')
  );
}

// 대기 순번 조회 (실제 클라이언트는 3초 간격 폴링)
export function pollStatus(workId, scheduleId, tokens) {
  return http.get(
    `${BASE_URL}/api/reservation/${workId}/${scheduleId}/status`,
    withName(authHeaders(tokens), 'pollStatus')
  );
}

// 입장 가능 여부 확인 (스케줄러가 active로 승격시켜주면 true)
export function checkActive(workId, scheduleId, tokens) {
  return http.get(
    `${BASE_URL}/api/reservation/${workId}/${scheduleId}/active`,
    withName(authHeaders(tokens), 'checkActive')
  );
}

// ── 좌석 (SeatApiController: /api/seat) ─────────────────────────────────────

// 좌석 선점. 응답 바디(data)는 "SUCCESS" | "ALREADY_MINE" | "TAKEN" (모두 200 응답)
export function claimSeat(scheduleId, seatId, tokens) {
  return http.post(
    `${BASE_URL}/api/seat/${scheduleId}/${seatId}/claim`,
    null,
    withName(authHeaders(tokens), 'claimSeat')
  );
}

// 선점된 좌석 전체 목록 조회
// 컨트롤러 시그니처에는 인증 파라미터가 없지만, 실제로는 전역 보안 설정으로 인증이 필요함(실제 호출로 확인).
export function getClaimedSeats(scheduleId, tokens) {
  return http.get(
    `${BASE_URL}/api/seat/${scheduleId}/claimed`,
    withName(authHeaders(tokens), 'getClaimedSeats')
  );
}

// ── 결제 (PaymentApiController: /api/payment) ────────────────────────────────

// 결제 확정. paymentKey/orderId는 토스 테스트 결제 플로우로 실제 발급받은 값이어야
// paymentService.confirmPayment()의 토스 서버 승인 호출이 통과한다 (서버가 토스 시크릿키를 보유).
// scheduleId 좌석 선점 TTL이 살아있어야 하며, 만료 시 400(선점 시간 만료) 응답.
export function confirmPayment({ paymentKey, orderId, amount, scheduleId, workId }, tokens) {
  return http.post(
    `${BASE_URL}/api/payment/confirm`,
    JSON.stringify({ paymentKey, orderId, amount, scheduleId, workId }),
    withName(jsonHeaders(tokens), 'confirmPayment')
  );
}
