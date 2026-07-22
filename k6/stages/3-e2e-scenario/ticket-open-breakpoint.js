import { check, sleep } from 'k6';
import { Trend, Counter } from 'k6/metrics';
import { login, pickTestUserId } from '../../lib/auth.js';
import { registerQueue, pollStatus, checkActive, claimSeat, confirmPayment } from '../../lib/api.js';

// "티켓 오픈" 시나리오 Breakpoint Test — 시스템 전체 관점
//
// 2-focused-load의 단일 URL breakpoint(register API 하나만 고립시켜 반복 호출)는 그 API 자체의
// 처리 한계만 보여줄 뿐, 실제 티켓 오픈 순간처럼 여러 API가 동시에 섞여 DB 커넥션 풀/스레드 풀
// 같은 공유 자원을 두고 경쟁할 때 발생하는 병목은 재현하지 못한다. 이 스크립트는 ticket-open.js와
// 같은 한 유저의 전체 흐름(로그인 → 대기열 등록 → 폴링 → 좌석 선점 → 결제 확정)을 그대로 사용하되,
// 고정된 VU 300 목표 대신 목표치를 정하지 않고 VU를 계속 늘려 "시스템 전체가 실제로 무너지는
// 지점"을 찾는다 (queue-breakpoint.js와 같은 abortOnFail 패턴).
//
// [폴링 방식 수정] ticket-open.js는 대기 중 checkActive만 반복 호출하지만, 실제
// waiting.html(setInterval, 3초 간격)은 pollStatus(순번 조회, UI 갱신용)와 checkActive(입장 가능
// 여부)를 매 tick마다 함께 호출한다. 실제 트래픽 볼륨을 정확히 재현하기 위해 이 스크립트는 두
// API를 동시에 호출하도록 구현한다.
//
// [결제 확정 관련 제약] confirmPayment()는 더미 paymentKey로는 200을 받을 수 없다(토스 테스트
// 결제창을 실제로 거쳐야 발급됨) — 단, 서버가 toss.payments.mock-enabled=true로 기동돼 있으면
// TossPaymentClient가 실제 Toss 호출 없이 항상 승인 성공을 반환하므로 200을 받을 수 있고 DB
// 쓰기 경로(Reservation/Ticket/Payment 저장)도 실제로 실행된다. 이 스크립트의 confirmPayment
// threshold는 mock-enabled=true로 기동된 서버를 대상으로만 유효하다. mock이 꺼진 서버에 그대로
// 돌리면 여전히 전부 실패(500)하는 게 정상이다. 1-baseline/payment-confirm.js와 동일한 전제다.
//
// [폴링 예산을 60초가 아니라 테스트 전체 길이(630초)로 잡은 이유]
// 처음엔 MAX_POLL_ATTEMPTS=20(60초)로 짜서, 60초 안에 승격이 안 되면 그 VU는 그냥 포기하고
// return하도록 했다. 그런데 k6 executor 특성상 default function이 return하면 그 VU 슬롯은 곧바로
// 다음 iteration(로그인부터 재시작)을 돈다 — 즉 "포기"가 이탈이 아니라 대기열 맨 뒤에 즉시
// 재등록하는 꼴이 되어, 실제 유저 행동(waiting.html은 포기 로직 없이 계속 폴링)과 다르고 큐를
// 인위적으로 더 부풀리는 부작용이 있었다. 그래서 폴링 예산을 테스트 전체 길이와 같게 늘려, 각 VU가
// (재등록 없이) 승격되거나 테스트가 끝날 때까지 한 번의 iteration 안에서 계속 대기하도록 고쳤다.
//
// [폴링 예산을 "고정 210회"가 아니라 "iteration 시작 시각 기준 남은 시간"으로 다시 계산한 이유]
// 위 방식대로 폴링 예산을 테스트 전체 길이(630s)로 고정해도, 이 값은 VU가 T=0에 시작했다고 가정한
// 것이다. ramping-vus 특성상 iteration은 스테이지 내내 계속 새로 시작되는데, 예를 들어 세 번째
// 스테이지 후반(T=595s 근처)에 시작한 VU가 210회를 다 채우려면 T=595+630=1225s까지 필요해 테스트
// 하드컷오프(gracefulStop 포함 630s)보다 한참 뒤에야 끝난다. 그 전에 k6가 iteration을 강제로
// interrupt시켜버리므로 for문 밖의 flowTimedOutRate.add()/flowTimedOut.add()가 아예 실행되지
// 못하고 흔적 없이 사라진다 — "미승격 유저 수"를 참고 지표로도 못 쓰게 되는 셈이다. 그래서 고정
// 상수 대신 setup()에서 잡아둔 테스트 시작 시각(data.testStartedAt) 기준으로, 이 iteration이 실제로
// 시작된 순간부터 하드컷오프까지 남은 시간만큼만 폴링하도록 매 iteration마다 다시 계산한다. 이러면
// 어느 스테이지에서 시작했든 자기 몫만큼만 돌고 항상 for문을 정상적으로 빠져나오므로, 승격 실패
// 케이스도 interrupted로 누락되지 않고 flow_timed_out에 정상 집계된다.
//
// [breakpoint 판단 기준에서 "미승격 비율"을 제외한 이유]
// QueueScheduler.java 확인 결과, 승격은 3초마다 스케줄(workId:scheduleId)별로 정확히 BATCH_SIZE(10)명씩
// FIFO로 처리된다 — 즉 테스트 전체 길이(630초) 동안 승격 가능한 인원은 시스템 상태와 무관하게
// (630/3)*10 = 2,100명이 상한이다. 이 스크립트는 VU를 최대 3,000까지, 전부 같은 스케줄(WORK_ID=1)에
// 몰아넣으므로, 목표 VU가 이 상한을 넘는 이상 서버가 완전히 건강해도 일부는 테스트가 끝날 때까지
// 승격될 수 없다. 즉 "미승격"은 장애가 아니라 정상적인 FIFO 대기열의 자연스러운 결과이며, 이를
// abort 조건에 넣으면 시스템이 멀쩡한데도 오탐 abort된다.
//
// 대신 "대기가 길다"와 "서버가 응답을 못 한다"를 분리해서 후자만 breakpoint 조건으로 삼는다.
// http_req_failed/http_req_duration은 큐 대기시간과 무관하게 "그 요청 자체에 서버가 얼마나 빨리
// 응답했는가"만 재므로, 승격 스케줄러가 자기 설계 처리량(200명/분)조차 못 따라가기 시작하는 진짜
// 성능 저하와 정상적인 긴 대기를 혼동하지 않는다.
//
// [집계(aggregate)가 아니라 요청 종류별로 threshold를 건 이유]
// pollStatus/checkActive는 VU당 최대 210회(테스트가 끝날 때까지 3초마다) 호출되는 반면
// registerQueue/claimSeat/confirmPayment는 VU당 1회뿐이다. 전체를 하나로 묶은 집계 threshold를
// 쓰면 표본 수가 압도적인 폴링 요청에 희석돼, claimSeat처럼 저빈도 요청 하나만 콕 집어 느려지는
// 상황을 놓칠 수 있다. 그래서 http_req_failed/http_req_duration을 lib/api.js의 name 태그 기준
// 서브메트릭으로 나눠 각각에 abortOnFail을 건다 — 어느 API든 하나라도 기준을 어기면 즉시
// 중단되고, abort 메시지에 어느 요청(예: http_req_duration{name:claimSeat})인지 그대로 남는다.
//
// flow_timed_out_rate는 여전히 참고용 지표로 수집한다 (테스트가 끝날 때까지도 승격을 못 본 유저
// 비율은 유용한 정보이지만, 위 이유로 실패 판정에는 쓰지 않는다).
//
// [flow_promoted에 사후 판정 threshold를 별도로 건 이유]
// "미승격 비율"은 abortOnFail로 못 쓰지만, "이론상 승격 가능했던 인원 중 실제로 얼마나 승격됐는가"는
// 여전히 스케줄러가 설계 처리량을 실제로 냈는지 검증하는 좋은 지표다. 다만 이건 테스트가 끝나야만
// 의미가 있는 누적 총합 조건이라(테스트 시작 직후엔 당연히 0이라 abortOnFail을 걸면 즉시 중단돼버림),
// abortOnFail 없이 "테스트를 끝까지 돌리고 종료 후 pass/fail만 판정"하는 일반 threshold로 건다.
// 이론상 최대 승격 인원(THEORY_MAX_PROMOTIONS) 대비 95% 이상 실제로 승격(flow_promoted)됐는지 확인한다.
// flow_completed가 아니라 flow_promoted를 기준으로 삼는 이유: flow_completed는 승격 이후 claimSeat/
// confirmPayment까지 끊기지 않고 통과해야 증가하므로, 스케줄러는 정상인데 confirmPayment가 느려서
// (실측 시 p95 5.88s까지 나온 병목) 완주를 못 하면 스케줄러 문제처럼 오탐하게 된다. 승격 자체는
// checkActive 응답만으로 확정되는 사실이라 그 이후 파이프라인 상태와 분리해서 즉시 집계해야 한다.
const POLL_INTERVAL_SECONDS = 3;
// options.scenarios.ticketOpen의 stages 합(20+20+9m20s=600s) + gracefulRampDown(30s) = 630초.
// stages를 바꾸면 이 값도 같이 맞춰야 한다.
const TOTAL_TEST_DURATION_SECONDS = 20 + 20 + (9 * 60 + 20) + 30; // 630
// claimSeat + confirmPayment(외부 API 호출 포함) 처리 시간을 확보하기 위해, 폴링 루프는 테스트
// 하드컷오프보다 이만큼 일찍 끝내도록 한다 (계산 위치는 default function 안 참고).
const SAFETY_BUFFER_SECONDS = 15;
// QueueScheduler(BATCH_SIZE=10, 3초마다 FIFO 승격) 기준 테스트 전체 길이 동안 승격 가능한 이론상 최대 인원
const THEORY_MAX_PROMOTIONS = Math.floor(TOTAL_TEST_DURATION_SECONDS / POLL_INTERVAL_SECONDS) * 10; // 2,100
// 이론상 최대치의 95% — 승격 스케줄러가 설계 처리량을 실제로 냈는지 사후 판정하는 기준선
const REALIZATION_TARGET_PROMOTIONS = Math.floor(THEORY_MAX_PROMOTIONS * 0.95); // 1,995

export const options = {
  scenarios: {
    ticketOpen: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '20s', target: 100 },
        { duration: '20s', target: 300 },  // ticket-open.js(Load Test)에서 이미 검증된 안전 구간
        { duration: '9m20s', target: 3000 }, // 충분히 큰 상한까지 완만하게 ramp-up (breakpoint 전에 abort 예상)
      ],
      gracefulRampDown: '30s',
    },
  },
  thresholds: {
    // 실시간 중단 조건은 "집계"가 아니라 "요청 종류별"로 건다 (lib/api.js에서 각 함수에 붙인 name
    // 태그 기준 서브메트릭). pollStatus/checkActive는 VU당 최대 210회(테스트가 끝날 때까지 3초마다)
    // 반복 호출되는 반면 registerQueue/claimSeat/confirmPayment는 VU당 1회뿐이라, 집계
    // http_req_duration/http_req_failed로 판단하면 폴링 요청의 압도적 표본 수에 희석돼 claimSeat
    // 같은 저빈도 요청 하나만 콕 집어 느려지는 상황을 놓칠 수 있다. 요청별로 나눠 각각에
    // abortOnFail을 걸면 특정 API 하나만 저품질이어도 바로 잡히고, abort 메시지에 어느 요청인지
    // (예: http_req_duration{name:claimSeat}) 그대로 남아 사후 분석 없이 즉시 원인을 알 수 있다.
    'http_req_duration{name:registerQueue}': [{ threshold: 'p(95)<5000', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_duration{name:pollStatus}': [{ threshold: 'p(95)<5000', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_duration{name:checkActive}': [{ threshold: 'p(95)<5000', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_duration{name:claimSeat}': [{ threshold: 'p(95)<5000', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_duration{name:confirmPayment}': [{ threshold: 'p(95)<5000', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_failed{name:registerQueue}': [{ threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_failed{name:pollStatus}': [{ threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_failed{name:checkActive}': [{ threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_failed{name:claimSeat}': [{ threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '10s' }],
    // mock-enabled=true로 기동된 서버 대상 실행 시에만 유효 (위 [결제 확정 관련 제약] 참고).
    'http_req_duration{name:confirmPayment}': [{ threshold: 'p(95)<5000', abortOnFail: true, delayAbortEval: '10s' }],
    'http_req_failed{name:confirmPayment}': [{ threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '10s' }],

    // abortOnFail 없음 — 테스트 종료 후 사후 판정만 (flow_completed가 아니라 flow_promoted를 쓰는
    // 이유는 위 [flow_promoted에 사후 판정 threshold를 별도로 건 이유] 참고)
    flow_promoted: [`count>=${REALIZATION_TARGET_PROMOTIONS}`],
  },
};

const WORK_ID = 1;
const SCHEDULE_ID = 1;

// 로그인 시작 ~ 결제 확정 응답까지의 전체 흐름 소요시간
const e2eFlowDuration = new Trend('e2e_flow_duration', true);
// 승격된 순간 바로 집계 (이후 claimSeat/confirmPayment 성공 여부와 무관 — 스케줄러 성능만 반영)
const flowPromoted = new Counter('flow_promoted');
const flowCompleted = new Counter('flow_completed');
// 테스트가 끝날 때까지도 승격을 못 본 유저 수 — 참고/검증용. 목표 VU(3,000)가 승격 처리량 상한
// (THEORY_MAX_PROMOTIONS=2,100)을 넘으므로, 이 값이 900~1,000 근방으로 나오면 "이론상 자리가 없어서
// 못 승격된 인원"과 실측이 들어맞는다는 뜻이라 서버가 설계 처리량대로 동작했다는 교차검증이 된다.
// 비율(%)로 안 쓰는 이유: 분모(이 지점에 도달한 iteration 수)에 "성능 문제로 밀린 유저"와 "애초에
// FIFO 용량 밖이라 수학적으로 승격 불가능한 유저"가 섞여 들어가, 서버가 멀쩡해도 %가 항상 크게
// 나와 신호로 쓸 수 없다. threshold/abortOnFail에도 사용하지 않는다 (VU가 늘수록 자연히 올라가는
// 게 정상이라 실패 조건으로 삼으면 오탐이다).
const flowTimedOut = new Counter('flow_timed_out');

export function setup() {
  return { testStartedAt: Date.now() };
}

export default function (data) {
  const flowStartedAt = Date.now();
  const userId = pickTestUserId();
  const tokens = login(userId);
  check(tokens, { '로그인 성공': (t) => !!t.accessToken });
  if (!tokens.accessToken) return;

  const registerRes = registerQueue(WORK_ID, SCHEDULE_ID, tokens);
  check(registerRes, { 'registerQueue 200': (r) => r.status === 200 });

  // 이 iteration이 실제로 시작된 시각 기준, 테스트 하드컷오프까지 남은 폴링 횟수를 계산한다
  // (고정 210회 대신 매 iteration마다 다시 계산하는 이유는 파일 상단 설명 참고).
  const elapsedSec = (Date.now() - data.testStartedAt) / 1000;
  const remainingSec = TOTAL_TEST_DURATION_SECONDS - SAFETY_BUFFER_SECONDS - elapsedSec;
  const maxAttempts = Math.max(0, Math.floor(remainingSec / POLL_INTERVAL_SECONDS));

  let active = false;
  for (let attempt = 0; attempt < maxAttempts; attempt++) {
    sleep(POLL_INTERVAL_SECONDS);

    // 실제 waiting.html과 동일하게 status/active를 매 tick마다 함께 호출한다.
    const statusRes = pollStatus(WORK_ID, SCHEDULE_ID, tokens);
    check(statusRes, { 'pollStatus 200': (r) => r.status === 200 });

    const activeRes = checkActive(WORK_ID, SCHEDULE_ID, tokens);
    if (activeRes.status === 200 && activeRes.json('data') === true) {
      active = true;
      flowPromoted.add(1);
      break;
    }
  }

  if (!active) {
    flowTimedOut.add(1);
    return;
  }

  const seatId = `RBP${__VU}`;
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
  check(paymentRes, { 'confirmPayment 200': (r) => r.status === 200 });

  e2eFlowDuration.add(Date.now() - flowStartedAt);
  if (paymentRes.status === 200) {
    flowCompleted.add(1);
  }
}
