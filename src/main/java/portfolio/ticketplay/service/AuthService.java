package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import portfolio.ticketplay.dto.auth.TokenResponse;
import portfolio.ticketplay.security.jwt.JwtProvider;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtProvider jwtProvider;

    /**
     * 로그인 인증 후 AccessToken + RefreshToken 발급
     *
     * Spring Security AuthenticationManager가 CustomUserDetailsService + BCrypt 검증을 처리합니다.
     * RefreshToken은 Redis Hash에 저장됩니다: user:{userId}:sessions → { deviceId: refreshToken }
     */
    public TokenResponse login(String userId, String password) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(userId, password)
        );

        String authenticatedUserId = authentication.getName();
        String accessToken = jwtProvider.generateAccessToken(authenticatedUserId);
        JwtProvider.TokenPair tokenPair = jwtProvider.generateRefreshToken(authenticatedUserId);

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(tokenPair.refreshToken())
                .deviceId(tokenPair.deviceId())
                .build();
    }

    /**
     * RefreshToken + DeviceId로 새 AccessToken 재발급
     *
     * 검증: JWT 서명·만료 확인 + Redis에 저장된 토큰과 일치 여부 확인 (토큰 탈취 방어)
     */
    public String refresh(String refreshToken, String deviceId) {
        if (!org.springframework.util.StringUtils.hasText(refreshToken)
                || !org.springframework.util.StringUtils.hasText(deviceId)) {
            throw new IllegalArgumentException("RefreshToken 또는 DeviceId 쿠키가 없습니다.");
        }
        return jwtProvider.reissueAccessToken(refreshToken, deviceId);
    }

    /**
     * 현재 기기만 로그아웃 - Redis에서 해당 deviceId 세션만 삭제
     */
    public void logout(String userId, String deviceId) {
        jwtProvider.deleteRefreshToken(userId, deviceId);
    }

    /**
     * 전체 기기 로그아웃 - Redis에서 해당 유저의 모든 세션 삭제
     */
    public void logoutAll(String userId) {
        jwtProvider.deleteAllRefreshTokens(userId);
    }
}
