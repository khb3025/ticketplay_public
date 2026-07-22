package portfolio.ticketplay.dto.auth;

import lombok.Getter;

/**
 * B2B/Postman용 로그아웃 요청 DTO
 * 브라우저는 쿠키에서 deviceId를 자동 전송하지만, 서버 클라이언트는 Body로 직접 전달
 */
@Getter
public class ApiLogoutRequest {
    private String deviceId;
}
