package portfolio.ticketplay.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import portfolio.ticketplay.service.RegistrationService;
import portfolio.ticketplay.service.SeatReservationService;

import java.util.List;
import java.util.Set;

/**
 * 대기열 스케줄러
 * - 주기적으로 대기열(queue)에서 active로 유저를 승격
 * - DB 부하 수준에 맞게 BATCH_SIZE로 조절
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QueueScheduler {

    private final StringRedisTemplate redisTemplate;
    private final RegistrationService registrationService;
    private final SeatReservationService seatReservationService;

    // 한 사이클에 승격할 최대 인원 (DB 처리 부하에 맞게 조정)
    private static final int BATCH_SIZE = 10;

    @Scheduled(fixedDelay = 3000) // 3초마다 실행
    public void promoteFromQueue() {
        // 등록된 모든 대기열 키 조회 (queues set)
        Set<String> queues = redisTemplate.opsForSet().members("queues");
        if (queues == null || queues.isEmpty()) return;

        long now = System.currentTimeMillis();

        for (String key : queues) {
            String[] parts = key.split(":");
            Long workId     = Long.parseLong(parts[0]);
            Long scheduleId = Long.parseLong(parts[1]);

            String queueKey  = registrationService.queueKey(workId, scheduleId);
            String activeKey = registrationService.activeKey(workId, scheduleId);

            // 만료된 active 유저 조회 → 선점 좌석 해제 → 제거
            Set<String> expiredUsers = redisTemplate.opsForZSet().rangeByScore(activeKey, 0, now);
            if (expiredUsers != null) {
                for (String expiredUser : expiredUsers) {
                    seatReservationService.releaseByUser(scheduleId, expiredUser);
                    log.debug("TTL 만료 좌석 반환: userId={}, scheduleId={}", expiredUser, scheduleId);
                }
            }
            redisTemplate.opsForZSet().removeRangeByScore(activeKey, 0, now);

            // 대기열에서 앞에서 BATCH_SIZE명 조회
            Set<String> candidates = redisTemplate.opsForZSet().range(queueKey, 0, BATCH_SIZE - 1);
            if (candidates == null || candidates.isEmpty()) {
                // 대기열 비었고 active도 비었을 때만 queues에서 제거
                Long activeCount = redisTemplate.opsForZSet().size(activeKey);
                if (activeCount == null || activeCount == 0) {
                    redisTemplate.opsForSet().remove("queues", key);
                }
                continue;
            }

            long expireAt = now + RegistrationService.ACTIVE_TTL_MILLIS;

            for (String userId : candidates) {
                Long result = redisTemplate.execute(
                        RegistrationService.PROMOTE_SCRIPT,
                        List.of(queueKey, activeKey),
                        userId,
                        String.valueOf(expireAt)
                );
                if (Long.valueOf(1L).equals(result)) {
                    log.debug("대기열 승격: userId={}, workId={}, scheduleId={}", userId, workId, scheduleId);
                }
            }
        }
    }
}
