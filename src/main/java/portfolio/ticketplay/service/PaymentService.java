package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import portfolio.ticketplay.client.TossPaymentClient;
import portfolio.ticketplay.client.TossPaymentConfirmResult;

import java.util.List;

/**
 * 결제 승인 오케스트레이터.
 * Toss 승인 호출(외부 네트워크 I/O)과 DB 쓰기(PaymentRecordService, @Transactional)를 분리해서,
 * DB 커넥션이 Toss 응답을 기다리는 동안 잡혀있지 않도록 한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final TossPaymentClient      tossPaymentClient;
    private final PaymentRecordService   paymentRecordService;
    private final SeatReservationService seatReservationService;
    private final RegistrationService    registrationService;

    public void confirmPayment(String paymentKey, String orderId, Integer amount,
                               Long scheduleId, Long workId, String userId) {

        // 1. 내가 선점한 좌석 목록 조회 (Redis) — 가망 없는 요청은 Toss 호출 전에 걸러낸다
        List<String> mySeatIds = seatReservationService.getMySeatIds(scheduleId, userId);
        if (mySeatIds.isEmpty()) {
            throw new IllegalStateException("선점된 좌석이 없습니다.");
        }

        // 2. Toss 결제 승인 API 호출 (non-transactional, 타임아웃 있음)
        TossPaymentConfirmResult tossResult = tossPaymentClient.confirm(paymentKey, orderId, amount);
        log.info("Toss confirm 성공: orderId={}, method={}", orderId, tossResult.method());

        // 3. DB 저장 — 별도 빈(@Transactional)이라 이 호출이 끝나면 이미 커밋 완료
        paymentRecordService.recordConfirmedPayment(
                userId, scheduleId, orderId, paymentKey, amount, mySeatIds, tossResult);

        // 4. DB 커밋 이후에 Redis 정리 (먼저 정리하면 DB 저장 실패 시 좌석이 붕 뜨는 정합성 문제 발생)
        seatReservationService.releaseByUser(scheduleId, userId);
        registrationService.leaveActive(userId, workId, scheduleId);

        log.info("결제 완료: userId={}, orderId={}, amount={}", userId, orderId, amount);
    }
}
