package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import portfolio.ticketplay.Entity.Seat;
import portfolio.ticketplay.Entity.TicketStatus;
import portfolio.ticketplay.repository.TicketRepository;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 좌석 선점 서비스
 * - Redis Lua 스크립트로 원자적 좌석 선점 (중복 예매 방지)
 * - 결제 완료 전까지 선점 유지, TTL 만료 시 자동 해제
 *
 * Redis Key: seat:{scheduleId}:{seatId} → userId
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeatReservationService {

    private final StringRedisTemplate redisTemplate;
    private final TicketRepository ticketRepository;

    // 좌석 선점 TTL = active TTL과 동일 (5분)
    private static final long SEAT_TTL_SECONDS = 10 * 60L; // 10분

    /**
     * Lua 스크립트 - 좌석 선점 (원자적 실행)
     *
     * KEYS[1] = seat:{scheduleId}:{seatId}
     * ARGV[1] = userId
     * ARGV[2] = TTL (초)
     *
     * 반환값:
     *   1  → 선점 성공
     *   0  → 이미 다른 사람이 선점 중
     *  -1  → 본인이 이미 선점 중 (중복 클릭)
     */
    private static final RedisScript<Long> CLAIM_SCRIPT = RedisScript.of("""
            local owner = redis.call('GET', KEYS[1])
            if owner == false then
                redis.call('SET', KEYS[1], ARGV[1], 'EX', ARGV[2])
                return 1
            end
            if owner == ARGV[1] then return -1 end
            return 0
            """, Long.class);

    /**
     * Lua 스크립트 - 좌석 선점 해제
     *
     * KEYS[1] = seat:{scheduleId}:{seatId}
     * ARGV[1] = userId (본인 것만 해제)
     *
     * 반환값:
     *   1  → 해제 성공
     *   0  → 본인 선점이 아님
     */
    private static final RedisScript<Long> RELEASE_SCRIPT = RedisScript.of("""
            local owner = redis.call('GET', KEYS[1])
            if owner == ARGV[1] then
                redis.call('DEL', KEYS[1])
                return 1
            end
            return 0
            """, Long.class);



    /**
     * Lua 스크립트 - 본인 선점 좌석 전체 해제
     *
     * KEYS[1] = seat:{scheduleId}: (prefix)
     * ARGV[1] = userId
     *
     * 반환값: 해제된 seatId 목록
     */
    private static final RedisScript<List> RELEASE_ALL_SCRIPT = RedisScript.of("""
            local prefix = KEYS[1]
            local userId = ARGV[1]
            local keys = redis.call('KEYS', prefix .. '*')
            local released = {}
            for _, key in ipairs(keys) do
                local owner = redis.call('GET', key)
                if owner == userId then
                    redis.call('DEL', key)
                    local seatId = string.sub(key, #prefix + 1)
                    table.insert(released, seatId)
                end
            end
            return released
            """, List.class);

    // ── 좌석 선점 ─────────────────────────────────────────────────────
    public SeatClaimResult claim(Long scheduleId, String seatId, String userId) {
        Long result = redisTemplate.execute(
                CLAIM_SCRIPT,
                List.of(seatKey(scheduleId, seatId)),
                userId,
                String.valueOf(SEAT_TTL_SECONDS)
        );

        if (Long.valueOf(1L).equals(result))  return SeatClaimResult.SUCCESS;
        if (Long.valueOf(-1L).equals(result)) return SeatClaimResult.ALREADY_MINE;
        return SeatClaimResult.TAKEN;
    }

    // ── 좌석 선점 해제 ────────────────────────────────────────────────
    public boolean release(Long scheduleId, String seatId, String userId) {
        Long result = redisTemplate.execute(
                RELEASE_SCRIPT,
                List.of(seatKey(scheduleId, seatId)),
                userId
        );
        return Long.valueOf(1L).equals(result);
    }

    // ── 나의 좌석 선점 모두 해제 ────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    public List<String> releaseMySeats(Long scheduleId, String userId) {
        List<String> result = (List<String>) redisTemplate.execute(
                RELEASE_ALL_SCRIPT,
                List.of("seat:" + scheduleId + ":"),
                userId
        );
        return result == null ? Collections.emptyList() : result;
    }

    // ── 특정 유저의 선점 좌석 전체 해제 ─────────────────────────────────
    public void releaseByUser(Long scheduleId, String userId) {
        String pattern = "seat:" + scheduleId + ":*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys == null || keys.isEmpty()) return;
        keys.forEach(key -> {
            String owner = redisTemplate.opsForValue().get(key);
            if (userId.equals(owner)) redisTemplate.delete(key);
        });
    }

    // ── 좌석 선점자 조회 ──────────────────────────────────────────────
    public String getOwner(Long scheduleId, String seatId) {
        return redisTemplate.opsForValue().get(seatKey(scheduleId, seatId));
    }

    // ── 선점된 좌석 ID 목록 전체 조회 (진입 시 1회 + 폴링) ───────────
    public List<String> getClaimedSeatIds(Long scheduleId) {
        String pattern = "seat:" + scheduleId + ":*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys == null || keys.isEmpty()) return Collections.emptyList();

        return keys.stream()
                .map(key -> key.replace("seat:" + scheduleId + ":", ""))
                .collect(Collectors.toList());
    }

    // ── 본인이 선점한 좌석 ID 목록 조회 ─────────────────────────────
    public List<String> getMySeatIds(Long scheduleId, String userId) {
        String pattern = "seat:" + scheduleId + ":*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys == null || keys.isEmpty()) return Collections.emptyList();

        return keys.stream()
                .filter(key -> userId.equals(redisTemplate.opsForValue().get(key)))
                .map(key -> key.replace("seat:" + scheduleId + ":", ""))
                .collect(Collectors.toList());
    }

    // ── 본인 선점 좌석 TTL 연장 (payment-success.do 진입 시 호출) ────
    public boolean extendMySeatsTtl(Long scheduleId, String userId) {
        String pattern = "seat:" + scheduleId + ":*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys == null || keys.isEmpty()) return false;
        keys.stream().filter(key -> userId.equals(redisTemplate.opsForValue().get(key)))
                .forEach(key -> redisTemplate.expire(key, SEAT_TTL_SECONDS, java.util.concurrent.TimeUnit.SECONDS));
        /* 동일함
        keys.forEach(key -> {
            String owner = redisTemplate.opsForValue().get(key);
            if (userId.equals(owner))
                redisTemplate.expire(key, SEAT_TTL_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
        });
         */

        return true;
    }

    // ── 결제 완료된 좌석 ID 목록 조회 (DB SOLD 티켓) ─────────────────
    public List<String> getSoldSeatIds(Long scheduleId) {
        return ticketRepository.findByScheduleIdAndStatus(scheduleId, TicketStatus.SOLD)
                .stream()
                .map(ticket -> toSeatId(ticket.getSeat()))
                .collect(Collectors.toList());
    }

    private String toSeatId(Seat seat) {
        String prefix = switch (seat.getSeatType()) {
            case V -> "V";
            case R   -> "R";
            case S   -> "S";
        };
        return prefix + seat.getRowNo() + seat.getSeatNo();
    }

    private String seatKey(Long scheduleId, String seatId) {
        return "seat:" + scheduleId + ":" + seatId;
    }

    public enum SeatClaimResult {
        SUCCESS,      // 선점 성공
        ALREADY_MINE, // 이미 본인이 선점
        TAKEN         // 다른 사람이 선점 중
    }
}
