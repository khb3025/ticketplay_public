import http from 'k6/http';
import { check } from 'k6';
import { BASE_URL, TEST_USER_PW, TEST_USER_POOL_START, TEST_USER_POOL_END } from './config.js';

// API 방식 로그인: POST /api/auth/login (JSON body) -> { accessToken, refreshToken, deviceId }
// JwtAuthenticationFilter는 refreshToken+deviceId를 먼저 확인한 뒤에야 accessToken을 검사하므로
// Authorization 헤더만으로는 인증되지 않는다 - 세 값 모두 함께 반환/전달해야 한다.
export function login(userId, password = TEST_USER_PW) {
  const res = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ userId, password }),
    { headers: { 'Content-Type': 'application/json' } }
  );

  // 대량 동시 요청 시 커넥션 거부/타임아웃으로 body가 비어 올 수 있다 (body === null).
  // res.json()이 그 경우 예외를 던져 VU 전체가 죽으므로, 먼저 안전하게 가드한다.
  const hasBody = res.status === 200 && res.body;

  check(res, {
    '로그인 성공(200)': (r) => r.status === 200,
    'accessToken 발급됨': () => hasBody && !!res.json('accessToken'),
  });

  if (!hasBody) {
    return { accessToken: null, refreshToken: null, deviceId: null };
  }

  return {
    accessToken: res.json('accessToken'),
    refreshToken: res.json('refreshToken'),
    deviceId: res.json('deviceId'),
  };
}

// API 클라이언트 인증 헤더: Authorization + X-Refresh-Token + X-Device-Id 세 개가 모두 필요하다.
export function authHeaders({ accessToken, refreshToken, deviceId }) {
  return {
    headers: {
      Authorization: `Bearer ${accessToken}`,
      'X-Refresh-Token': refreshToken,
      'X-Device-Id': deviceId,
    },
  };
}

// VU 번호를 기준으로 시드 계정 풀(user01~user30)에서 순환 배정한다.
// 좌석 선점 동시성 테스트처럼 서로 다른 유저가 경쟁하는 상황이 필요할 때 사용.
export function pickTestUserId(vu = __VU) {
  const poolSize = TEST_USER_POOL_END - TEST_USER_POOL_START + 1;
  const n = TEST_USER_POOL_START + ((vu - 1) % poolSize);
  return `user${String(n).padStart(2, '0')}`;
}
