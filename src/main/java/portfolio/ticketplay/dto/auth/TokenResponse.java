package portfolio.ticketplay.dto.auth;

import lombok.Builder;
import lombok.Getter;

/**
 * 인증 응답 DTO
 *
 * 로그인 성공 시:
 *   - accessToken  → 바디로 전달 (클라이언트 메모리에 보관, XSS 방어)
 *   - refreshToken → httpOnly 쿠키로 설정 (JS 접근 불가)
 *   - deviceId     → httpOnly 쿠키로 설정 (멀티 디바이스 세션 식별)
 *
 * 토큰 재발급(/api/auth/refresh) 응답 시:
 *   - accessToken 만 반환
 */
@Getter
@Builder
public class TokenResponse {
    private String accessToken;
    private String refreshToken;
    private String deviceId;
}
