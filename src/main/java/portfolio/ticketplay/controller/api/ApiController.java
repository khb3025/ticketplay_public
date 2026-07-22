package portfolio.ticketplay.controller.api;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import portfolio.ticketplay.dto.LoginDto;
import portfolio.ticketplay.dto.ResponseDto;
import portfolio.ticketplay.dto.auth.ApiLogoutRequest;
import portfolio.ticketplay.dto.auth.ApiRefreshRequest;
import portfolio.ticketplay.dto.auth.TokenResponse;
import portfolio.ticketplay.service.AuthService;

/**
 * B2B / Postman 테스트용 API 컨트롤러
 *
 * 브라우저용 AuthController(/auth/**)와 동일한 로직이지만
 * 모든 토큰을 httpOnly 쿠키 대신 JSON Body로 반환합니다.
 *
 * POST /api/auth/login      - 로그인 → { accessToken, refreshToken, deviceId } JSON 반환
 * POST /api/auth/refresh    - AccessToken 재발급 → { accessToken } JSON 반환
 * POST /api/auth/logout     - 현재 기기 로그아웃 → Redis 세션 삭제
 * POST /api/auth/logout/all - 전체 기기 로그아웃 → Redis 전체 세션 삭제
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final AuthService authService;

    /**
     * 로그인
     *
     * Request:  POST /api/auth/login
     *           Body: { "userId": "...", "password": "..." }
     *
     * Response: 200 OK
     *           Body: {
     *               "accessToken":  "eyJ...",   → Authorization: Bearer 헤더에 사용
     *               "refreshToken": "eyJ...",   → 재발급 요청 시 Body에 포함
     *               "deviceId":     "uuid"      → 재발급/로그아웃 요청 시 Body에 포함
     *           }
     */
    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody LoginDto loginDto) {
        try {
            TokenResponse tokenResponse = authService.login(loginDto.getUserId(), loginDto.getPassword());
            return ResponseEntity.ok(tokenResponse);
        } catch (BadCredentialsException e) {
            ResponseDto error = new ResponseDto();
            error.setStatus("fail");
            error.setMessage("아이디 또는 비밀번호가 올바르지 않습니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }

    /**
     * AccessToken 재발급
     *
     * Request:  POST /api/auth/refresh
     *           Body: { "refreshToken": "eyJ...", "deviceId": "uuid" }
     *
     * Response: 200 OK
     *           Body: { "accessToken": "eyJ..." }
     */
    @PostMapping("/auth/refresh")
    public ResponseEntity<?> refresh(@RequestBody ApiRefreshRequest request) {
        try {
            String newAccessToken = authService.refresh(request.getRefreshToken(), request.getDeviceId());
            return ResponseEntity.ok(TokenResponse.builder()
                    .accessToken(newAccessToken)
                    .build());
        } catch (IllegalArgumentException e) {
            ResponseDto error = new ResponseDto();
            error.setStatus("fail");
            error.setMessage("RefreshToken 만료 또는 DeviceId 정보가 없습니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }

    /**
     * 현재 기기 로그아웃
     *
     * Request:  POST /api/auth/logout
     *           Header: Authorization: Bearer {accessToken}
     *           Body:   { "deviceId": "uuid" }
     *
     * Response: 200 OK
     */
    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal UserDetails userDetails,
                                       @RequestBody ApiLogoutRequest request) {
        authService.logout(userDetails.getUsername(), request.getDeviceId());
        return ResponseEntity.ok().build();
    }

    /**
     * 전체 기기 로그아웃
     *
     * Request:  POST /api/auth/logout/all
     *           Header: Authorization: Bearer {accessToken}
     *
     * Response: 200 OK
     */
    @PostMapping("/auth/logout/all")
    public ResponseEntity<Void> logoutAll(@AuthenticationPrincipal UserDetails userDetails) {
        authService.logoutAll(userDetails.getUsername());
        return ResponseEntity.ok().build();
    }
}
