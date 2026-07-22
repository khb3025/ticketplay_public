package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import portfolio.ticketplay.dto.QueueStatusDto;

import portfolio.ticketplay.exception.QueueNotFoundException;

import java.util.List;

// Redis(StringRedisTemplate)만 사용하고 JPA Repository를 쓰지 않으므로 @Transactional을 붙이지 않는다.
// pollStatus/checkActive가 VU당 3초마다 호출되는 최고빈도 API라, 트랜잭션을 걸면 실제로는
// 필요 없는 HikariCP 커넥션을 매 호출마다 체크아웃해 커넥션 풀(HikariCP)을 고갈시킨다
// (breakpoint 테스트에서 pending이 최대 188까지 치솟는 원인으로 확인됨).
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final StringRedisTemplate redisTemplate;

    public static final long ACTIVE_TTL_MILLIS = 10 * 60 * 1000L; // 10분

    /**
     * Lua 스크립트 - 대기열 → active 승격 (원자적 실행)
     *
     * KEYS[1] = 대기열 Sorted Set   (queue:{workId}:{scheduleId})
     * KEYS[2] = 활성 Sorted Set     (active:{workId}:{scheduleId})
     * ARGV[1] = userId
     * ARGV[2] = 만료 timestamp      (현재 + ACTIVE_TTL)
     *
     * 반환값:
     *   1  → 승격 성공
     *  -1  → 대기열에 없음
     */
    public static final RedisScript<Long> PROMOTE_SCRIPT = RedisScript.of("""
            local rank = redis.call('ZRANK', KEYS[1], ARGV[1])
            if not rank then return -1 end
            redis.call('ZREM', KEYS[1], ARGV[1])
            redis.call('ZADD', KEYS[2], ARGV[2], ARGV[1])
            return 1
            """, Long.class);

    // ── 대기열 등록 ───────────────────────────────────────────────────
    public QueueStatusDto enterQueue(String userId, Long workId, Long scheduleId) {
        redisTemplate.opsForZSet().add(queueKey(workId, scheduleId), userId, System.currentTimeMillis());
        // 스케줄러가 처리할 대기열 목록에 등록
        redisTemplate.opsForSet().add("queues", workId + ":" + scheduleId);
        return buildStatus(workId, scheduleId, userId);
    }

    // ── 대기 순번 조회 (3초 폴링) ─────────────────────────────────────
    public QueueStatusDto getQueueStatus(String userId, Long workId, Long scheduleId) {
        return buildStatus(workId, scheduleId, userId);
    }

    // ── active 여부 확인 (seat.html 접근 검증) ───────────────────────
    public boolean isActive(String userId, Long workId, Long scheduleId) {
        return getActiveTtlSeconds(userId, workId, scheduleId) > 0;
    }

    // ── 활성 유저 남은 TTL(초) 반환 ──────────────────────────────────
    public long getActiveTtlSeconds(String userId, Long workId, Long scheduleId) {
        Double expireAt = redisTemplate.opsForZSet().score(activeKey(workId, scheduleId), userId);
        if (expireAt == null) return 0L;
        long remaining = (long) ((expireAt - System.currentTimeMillis()) / 1000);
        return Math.max(remaining, 0L);
    }

    // ── 활성 세트에서 제거 ────────────────────────────────────────────
    public void leaveActive(String userId, Long workId, Long scheduleId) {
        redisTemplate.opsForZSet().remove(activeKey(workId, scheduleId), userId);
    }

    // ── 내부: 현재 대기 상태 계산 ────────────────────────────────────
    private QueueStatusDto buildStatus(Long workId, Long scheduleId, String userId) {
        String waitKey   = queueKey(workId, scheduleId);
        String activeKey = activeKey(workId, scheduleId);

        // 만료된 활성 사용자 정리
        redisTemplate.opsForZSet().removeRangeByScore(activeKey, 0, System.currentTimeMillis());

        // Long activeCount = redisTemplate.opsForZSet().size(activeKey); - 사용 안됨.
        Long rank        = redisTemplate.opsForZSet().rank(waitKey, userId);
        Long total       = redisTemplate.opsForZSet().size(waitKey);

        // long safeActive = activeCount != null ? activeCount : 0L; - 사용 안됨.
        long safeTotal  = total       != null ? total       : 0L;

        if (rank == null) {

            if (isActive(userId, workId, scheduleId)) {
                return new QueueStatusDto(0L, 0L, safeTotal, false); // 이미 승격됨
            }
            throw new QueueNotFoundException("대기열에 등록되지 않은 사용자입니다.");
        }

        long myRank  = rank + 1;
        long ahead   = rank;

        return new QueueStatusDto(myRank, ahead, safeTotal, false); // canEnter는 스케줄러가 결정
    }

    public String queueKey(Long workId, Long scheduleId) {
        return "queue:" + workId + ":" + scheduleId;
    }

    public String activeKey(Long workId, Long scheduleId) {
        return "active:" + workId + ":" + scheduleId;
    }
}
