package portfolio.ticketplay.dto.auth;

import lombok.Getter;

/**
 * B2B/Postman용 AccessToken 재발급 요청 DTO
 * 브라우저는 쿠키로 자동 전송되지만, 서버 클라이언트는 Body로 직접 전달
 */
@Getter
public class ApiRefreshRequest {
    private String refreshToken;
    private String deviceId;
}
