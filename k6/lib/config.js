// k6 실행 시 --env 옵션으로 주입되는 공용 설정
export const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

// 토스페이먼츠 결제 확정 테스트에서만 사용 (반드시 테스트 시크릿키만 주입, 하드코딩 금지)
export const TOSS_TEST_SECRET_KEY = __ENV.TOSS_TEST_SECRET_KEY || '';

// 사전에 시딩된 테스트 계정 (회원가입 API는 부하테스트 대상에서 제외)
// user01~user05: 기존 시드 계정, user06~user3000: k6 부하테스트 전용 추가 계정
// (src/main/resources/db/migration/local/R__initData.sql)
// 풀 크기(END)는 breakpoint 테스트 목표 VU(3,000)와 반드시 같거나 커야 한다 — 풀이 VU보다 작으면
// 서로 다른 VU가 같은 userId를 공유하게 되어, 좌석 해제(releaseByUser)가 같은 계정을 쓰는 다른
// VU의 미확정 좌석까지 지워버려 confirmPayment가 오탐 400으로 실패한다.
export const TEST_USER_PW = __ENV.TEST_USER_PW || '1234';
export const TEST_USER_POOL_START = Number(__ENV.TEST_USER_POOL_START || 1);
export const TEST_USER_POOL_END = Number(__ENV.TEST_USER_POOL_END || 3000);
