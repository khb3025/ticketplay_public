package portfolio.ticketplay.security.jwt;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtProvider {

    @Value("${jwt.private-key-path}")
    private String privateKeyPath;

    @Value("${jwt.public-key-path}")
    private String publicKeyPath;

    @Value("${jwt.access-expiration}")
    private long accessExpiration;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    private PrivateKey privateKey;
    private PublicKey publicKey;

    private final StringRedisTemplate redisTemplate;

    public JwtProvider(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // ─────────────────────────────────────────────
    // 초기화
    // ─────────────────────────────────────────────

    /**
     * 앱 시작 시 PEM 파일에서 개인키/공개키를 로드합니다.
     * @PostConstruct → 의존성 주입 완료 후 딱 한 번 실행됩니다.
     */
    @PostConstruct
    public void init() throws Exception {
        this.privateKey = loadPrivateKey(privateKeyPath);
        this.publicKey  = loadPublicKey(publicKeyPath);
    }

    // ─────────────────────────────────────────────
    // 토큰 발급
    // ─────────────────────────────────────────────

    /**
     * AccessToken 발급
     * - subject에 userId(PK)를 담아 개인키로 서명합니다.
     */
    public String generateAccessToken(String userId) {
        return buildToken(userId, accessExpiration);
    }

    /**
     * RefreshToken 발급 후 Redis Hash에 저장
     * - deviceId를 생성해 Hash field로 사용합니다.
     * - Redis 구조: user:{userId}:sessions → { deviceId: refreshToken }
     * - TTL은 Hash 키 전체에 설정됩니다. (새 기기 로그인 시 TTL 갱신)
     *
     * @return deviceId, refreshToken을 함께 반환 (클라이언트에 전달 필요)
     */
    public TokenPair generateRefreshToken(String userId) {
        String deviceId     = UUID.randomUUID().toString();
        String refreshToken = buildToken(userId, refreshExpiration);
        String sessionKey   = sessionKey(userId);

        redisTemplate.opsForHash().put(sessionKey, deviceId, refreshToken);
        redisTemplate.expire(sessionKey, Duration.ofSeconds(refreshExpiration));

        return new TokenPair(deviceId, refreshToken);
    }

    // ─────────────────────────────────────────────
    // 토큰 재발급
    // ─────────────────────────────────────────────

    /**
     * RefreshToken으로 새 AccessToken을 재발급합니다.
     * 검증 순서:
     *   1. 토큰 서명/만료 검증 (validateToken)
     *   2. Redis Hash에서 해당 deviceId의 토큰과 일치 여부 확인
     * 둘 다 통과하면 새 AccessToken을 반환합니다.
     */
    public String reissueAccessToken(String refreshToken, String deviceId) {
        if (!validateToken(refreshToken)) {
            throw new IllegalArgumentException("유효하지 않은 RefreshToken입니다.");
        }

        String userId = extractUserId(refreshToken);
        String stored = (String) redisTemplate.opsForHash().get(sessionKey(userId), deviceId);

        if (!refreshToken.equals(stored)) {
            throw new IllegalArgumentException("RefreshToken이 일치하지 않습니다.");
        }

        return generateAccessToken(userId);
    }

    // ─────────────────────────────────────────────
    // 로그아웃
    // ─────────────────────────────────────────────

    /**
     * 특정 기기 로그아웃 - 해당 deviceId의 RefreshToken만 삭제합니다.
     */
    public void deleteRefreshToken(String userId, String deviceId) {
        redisTemplate.opsForHash().delete(sessionKey(userId), deviceId);
    }

    /**
     * 전체 기기 로그아웃 - 해당 유저의 모든 세션을 삭제합니다.
     */
    public void deleteAllRefreshTokens(String userId) {
        redisTemplate.delete(sessionKey(userId));
    }

    // ─────────────────────────────────────────────
    // 세션 유효성 확인 (Redis)
    // ─────────────────────────────────────────────

    /**
     * Redis에 해당 deviceId의 refreshToken이 존재하는지 확인합니다.
     * logoutAll 이후 다른 기기의 요청을 즉시 차단하는 데 사용됩니다.
     */
    public boolean validateSession(String refreshToken, String deviceId) {
        try {
            String userId = extractUserId(refreshToken);
            String stored = (String) redisTemplate.opsForHash().get(sessionKey(userId), deviceId);
            return refreshToken.equals(stored);
        } catch (Exception e) {
            return false;
        }
    }

    // ─────────────────────────────────────────────
    // 토큰 검증 / 파싱
    // ─────────────────────────────────────────────

    /**
     * 토큰의 서명과 만료 여부를 검증합니다.
     * 공개키로 서명을 검증하므로, 위변조된 토큰은 false를 반환합니다.
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(publicKey).build().parseSignedClaims(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }

    /**
     * 토큰의 subject(userId)를 추출합니다.
     */
    public String extractUserId(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    // ─────────────────────────────────────────────
    // 내부 유틸
    // ─────────────────────────────────────────────

    private String buildToken(String userId, long expiration) {
        return Jwts.builder()
                .subject(userId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration * 1000L))
                .signWith(privateKey)
                .compact();
    }

    /**
     * Redis Hash 키 네이밍: user:{userId}:sessions
     */
    private String sessionKey(String userId) {
        return "user:" + userId + ":sessions";
    }

    private PrivateKey loadPrivateKey(String path) throws Exception {
        String base64 = extractBase64(Files.readString(Paths.get(path)));
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64));
        return KeyFactory.getInstance("RSA").generatePrivate(spec);
    }

    private PublicKey loadPublicKey(String path) throws Exception {
        String base64 = extractBase64(Files.readString(Paths.get(path)));
        X509EncodedKeySpec spec = new X509EncodedKeySpec(Base64.getDecoder().decode(base64));
        return KeyFactory.getInstance("RSA").generatePublic(spec);
    }

    private String extractBase64(String pem) {
        return pem.replaceAll("-----BEGIN.*?-----", "")
                  .replaceAll("-----END.*?-----", "")
                  .replaceAll("\\s", "");
    }

    // ─────────────────────────────────────────────
    // 내부 DTO
    // ─────────────────────────────────────────────

    /**
     * Java16 버전 추가 ( 파이썬처럼 return이 복수 일 때 record 를 선언함으로써 값을 두 개 반환가능
     * record TokenPair(String deviceId, String refreshToken) {} 는
     * 하기 주석 처리한 클래스와 내용이 동일하다.
     * class TokenPair{
     *     private final String deviceId;
     *     private final String refreshToken;
     *     public TokenPair(String deviceId, String refreshToken) {
     *          this.deviceId = deviceId;
     *          this.refreshToken = refreshToken;
     *     }
     *     public String deviceId() { return deviceId; }
     *     public String refreshToken() { return refreshToken; }
     * }
     *
     * generateRefreshToken() 반환값
     * - deviceId: 클라이언트가 보관 후 재발급/로그아웃 시 헤더로 전송
     * - refreshToken: 클라이언트가 보관 후 AccessToken 만료 시 재발급 요청에 사용
     */
    public record TokenPair(String deviceId, String refreshToken) {}
}
