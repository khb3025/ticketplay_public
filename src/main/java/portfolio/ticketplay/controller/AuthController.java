package portfolio.ticketplay.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import portfolio.ticketplay.dto.LoginDto;
import portfolio.ticketplay.dto.ResponseDto;
import portfolio.ticketplay.dto.auth.TokenResponse;
import portfolio.ticketplay.service.AuthService;

import java.util.Arrays;

/**
 * JWT 인증 API 컨트롤러
 *
 * 모든 토큰은 httpOnly + SameSite=Strict 쿠키로만 전달합니다.
 *   - accessToken  : 30분 만료, httpOnly 쿠키
 *   - refreshToken : 7일 만료,  httpOnly 쿠키
 *   - deviceId     : 7일 만료,  httpOnly 쿠키
 *
 * XSS 방어: httpOnly → JS에서 document.cookie 접근 불가
 * CSRF 방어: SameSite=Strict → 외부 사이트에서 자동 쿠키 전송 차단
 *
 * POST /auth/login      - 로그인 → 3개 토큰 쿠키 설정
 * POST /auth/refresh    - AccessToken 재발급 → accessToken 쿠키 갱신
 * POST /auth/logout     - 현재 기기 로그아웃 → 쿠키 삭제 + Redis 세션 삭제
 * POST /auth/logout/all - 전체 기기 로그아웃 → 쿠키 삭제 + Redis 전체 세션 삭제
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Value("${jwt.access-expiration}")
    private int accessTokenMaxAge;          // 30분
    @Value("${jwt.refresh-expiration}")
    private int refreshTokenMaxAge;         // 7일

    // 로컬 개발: false / 운영(HTTPS): true
    @Value("${security.cookie-secure}")
    private boolean cookie_secure;

    /**
     * 로그인
     *
     * Response: 200 OK
     *   Set-Cookie: accessToken=eyJ...  (httpOnly, SameSite=Strict)
     *   Set-Cookie: refreshToken=eyJ... (httpOnly, SameSite=Strict)
     *   Set-Cookie: deviceId=uuid       (httpOnly, SameSite=Strict)
     */
    @PostMapping("/login")
    public ResponseEntity<ResponseDto> login(@RequestBody LoginDto loginDto,
                                             HttpServletResponse response) {
        try {
            TokenResponse tokenResponse = authService.login(loginDto.getUserId(), loginDto.getPassword());

            boolean remember = Boolean.TRUE.equals(loginDto.getRemember());

            // remember=false → session 쿠키 (maxAge=-1, 브라우저 종료 시 삭제)
            // remember=true  → persistent 쿠키 (7일 유지)
            int accessMaxAge = remember ? accessTokenMaxAge  : -1;
            int refreshMaxAge = remember ? refreshTokenMaxAge : -1;

            addCookie(response, "accessToken",  tokenResponse.getAccessToken(), accessMaxAge);
            addCookie(response, "refreshToken", tokenResponse.getRefreshToken(), refreshMaxAge);
            addCookie(response, "deviceId",     tokenResponse.getDeviceId(),     refreshMaxAge);

            ResponseDto result = new ResponseDto();
            result.setStatus("ok");
            result.setMessage("로그인 성공");
            return ResponseEntity.ok(result);

        } catch (BadCredentialsException e) {
            ResponseDto error = new ResponseDto();
            error.setStatus("fail");
            error.setMessage("아이디 또는 비밀번호가 올바르지 않습니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }


    /**
     * 현재 기기 로그아웃
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal UserDetails userDetails,
                                       HttpServletRequest request,
                                       HttpServletResponse response) {
        String deviceId = getCookieValue(request, "deviceId");
        authService.logout(userDetails.getUsername(), deviceId);

        deleteCookie(response, "accessToken");
        deleteCookie(response, "refreshToken");
        deleteCookie(response, "deviceId");
        return ResponseEntity.ok().build();
    }

    /**
     * 전체 기기 로그아웃 (모든 디바이스 세션 무효화)
     */
    @PostMapping("/logout/all")
    public ResponseEntity<Void> logoutAll(@AuthenticationPrincipal UserDetails userDetails,
                                          HttpServletResponse response) {
        authService.logoutAll(userDetails.getUsername());

        deleteCookie(response, "accessToken");
        deleteCookie(response, "refreshToken");
        deleteCookie(response, "deviceId");
        return ResponseEntity.ok().build();
    }

    // ─────────────────────────────────────────────
    // 쿠키 유틸 - ResponseCookie 사용 (SameSite 지원)
    // ─────────────────────────────────────────────

    private void addCookie(HttpServletResponse response, String name, String value, int maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)           // JS 접근 차단 (XSS 방어)
                .secure(cookie_secure)    // HTTPS 전용 (운영 환경에서 true)
                .path("/")
                .maxAge(maxAge)
                .sameSite("Strict")       // 외부 사이트 자동 전송 차단 (CSRF 방어)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void deleteCookie(HttpServletResponse response, String name) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(cookie_secure)
                .path("/")
                .maxAge(0)
                .sameSite("Strict")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> name.equals(c.getName()))
                .map(jakarta.servlet.http.Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
