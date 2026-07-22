package portfolio.ticketplay.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import portfolio.ticketplay.security.jwt.CustomUserDetailsService;
import portfolio.ticketplay.security.jwt.JwtProvider;

import java.io.IOException;

/**
 * JWT 인증 필터
 *
 * [AccessToken 유효] → SecurityContext 세팅 → 요청 통과
 *
 * [AccessToken 만료/없음]
 *   → refreshToken + deviceId 확인
 *     1순위: 쿠키 (브라우저)
 *     2순위: X-Refresh-Token, X-Device-Id 헤더 (Postman/API 클라이언트)
 *
 *   → refreshToken 유효
 *       → 새 accessToken 발급
 *       → 쿠키 기반 요청이면 쿠키 갱신
 *       → SecurityContext 세팅 → 요청 통과
 *
 *   → refreshToken 만료/불일치
 *       → 쿠키 기반 요청이면 쿠키 삭제
 *       → AUTH_ERROR attribute 세팅
 *       → ExceptionTranslationFilter → AuthenticationEntryPoint 처리
 *
 * AUTH_ERROR attribute 종류:
 *   ACCESS_TOKEN_EXPIRED  : accessToken 있지만 만료
 *   ACCESS_TOKEN_MISSING  : accessToken 자체 없음
 *   REFRESH_TOKEN_EXPIRED : refreshToken 만료 또는 Redis 불일치
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;
    private final CustomUserDetailsService userDetailsService;

    @Value("${jwt.access-expiration}")
    private int accessTokenMaxAge;
    @Value("${security.cookie-secure}")
    private boolean cookie_secure;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // ── 1. RefreshToken 확인 (세션 유효성의 기준) ──────────────────────────
        String refreshToken = getCookieValue(request, "refreshToken");
        boolean fromCookie  = StringUtils.hasText(refreshToken);
        if (!fromCookie) {
            refreshToken = request.getHeader("X-Refresh-Token");
        }

        String deviceId = getCookieValue(request, "deviceId");
        if (!StringUtils.hasText(deviceId)) {
            deviceId = request.getHeader("X-Device-Id");
        }

        // refreshToken 자체가 없음 → 비로그인 상태
        if (!StringUtils.hasText(refreshToken) || !StringUtils.hasText(deviceId)) {
            request.setAttribute("AUTH_ERROR", "ACCESS_TOKEN_MISSING");
            filterChain.doFilter(request, response);
            return;
        }

        // refreshToken JWT 만료 확인
        if (!jwtProvider.validateToken(refreshToken)) {
            log.debug("RefreshToken JWT 만료 - URI: {}", request.getRequestURI());
            request.setAttribute("AUTH_ERROR", "REFRESH_TOKEN_EXPIRED");
            if (fromCookie) deleteAuthCookies(response);
            filterChain.doFilter(request, response);
            return;
        }

        // Redis 세션 확인 (logoutAll 즉시 반영)
        if (!jwtProvider.validateSession(refreshToken, deviceId)) {
            log.debug("Redis 세션 없음 (logoutAll 등) - URI: {}", request.getRequestURI());
            request.setAttribute("AUTH_ERROR", "REFRESH_TOKEN_EXPIRED");
            if (fromCookie) deleteAuthCookies(response);
            filterChain.doFilter(request, response);
            return;
        }

        // ── 2. AccessToken 확인 ───────────────────────────────────────────────
        String accessToken = resolveAccessToken(request);
        if (StringUtils.hasText(accessToken) && jwtProvider.validateToken(accessToken)) {
            // AccessToken 유효 → 인증 처리
            setAuthentication(accessToken);

        } else {
            // AccessToken 만료 또는 없음 → RefreshToken으로 재발급
            if (StringUtils.hasText(accessToken)) {
                request.setAttribute("AUTH_ERROR", "ACCESS_TOKEN_EXPIRED");
            } else {
                request.setAttribute("AUTH_ERROR", "ACCESS_TOKEN_MISSING");
            }

            try {
                if (fromCookie) {
                    // 브라우저: 새 accessToken을 쿠키로 갱신
                    String newAccessToken = jwtProvider.reissueAccessToken(refreshToken, deviceId);
                    ResponseCookie cookie = ResponseCookie.from("accessToken", newAccessToken)
                            .httpOnly(true)
                            .secure(cookie_secure)
                            .path("/")
                            .maxAge(accessTokenMaxAge)
                            .sameSite("Strict")
                            .build();
                    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
                    setAuthentication(newAccessToken);
                    request.removeAttribute("AUTH_ERROR");
                    log.debug("AccessToken 재발급 완료 - URI: {}", request.getRequestURI());
                }
                // Postman/API: AUTH_ERROR 유지 → 401 → 클라이언트가 /api/auth/refresh 호출

            } catch (Exception e) {
                log.debug("AccessToken 재발급 실패 - URI: {}", request.getRequestURI());
                request.setAttribute("AUTH_ERROR", "REFRESH_TOKEN_EXPIRED");
                if (fromCookie) deleteAuthCookies(response);
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * AccessToken 추출 우선순위:
     *   1. Authorization: Bearer 헤더 (Postman/API 클라이언트)
     *   2. accessToken 쿠키 (브라우저)
     */
    private String resolveAccessToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return getCookieValue(request, "accessToken");
    }

    private void setAuthentication(String token) {
        String userId = jwtProvider.extractUserId(token);
        UserDetails userDetails = userDetailsService.loadUserByUsername(userId);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    /**
     * 브라우저 요청에서 RefreshToken 만료/불일치 시 인증 쿠키 전체 삭제
     * Postman/API 요청은 쿠키가 없으므로 호출하지 않음 (fromCookie 체크)
     */
    private void deleteAuthCookies(HttpServletResponse response) {
        for (String name : new String[]{"accessToken", "refreshToken", "deviceId"}) {
            ResponseCookie expired = ResponseCookie.from(name, "")
                    .httpOnly(true)
                    .secure(cookie_secure)
                    .path("/")
                    .maxAge(0)
                    .sameSite("Strict")
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());
        }
    }
}
