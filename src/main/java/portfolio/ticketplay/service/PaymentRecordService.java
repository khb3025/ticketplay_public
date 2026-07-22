package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import portfolio.ticketplay.Entity.*;
import portfolio.ticketplay.client.TossPaymentConfirmResult;
import portfolio.ticketplay.repository.*;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentRecordService {

    private final TicketRepository      ticketRepository;
    private final SeatRepository        seatRepository;
    private final ScheduleRepository    scheduleRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentRepository     paymentRepository;
    private final UserRepository        userRepository;

    /**
     * Toss 승인이 끝난 결제 건을 DB에 기록한다 (Reservation + Ticket/Seat + Payment).
     * Toss 호출을 포함하지 않는 순수 DB 쓰기 로직만 트랜잭션으로 묶는다.
     */
    @Transactional
    public void recordConfirmedPayment(String userId, Long scheduleId, String orderId,
                                        String paymentKey, Integer amount,
                                        List<String> seatIds, TossPaymentConfirmResult tossResult) {

        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        Reservation reservation = Reservation.builder()
                .user(user)
                .status(ReservationStatus.CONFIRMED)
                .createdAt(LocalDateTime.now())
                .build();
        reservationRepository.save(reservation);

        for (String seatId : seatIds) {
            Ticket ticket = createTicket(scheduleId, seatId);

            ReservationItem item = ReservationItem.builder()
                    .ticket(ticket)
                    .reservation(reservation)
                    .build();
            reservation.addReservationItem(item);
        }

        LocalDateTime paidAt = tossResult.approvedAt() != null
                ? OffsetDateTime.parse(tossResult.approvedAt()).toLocalDateTime()
                : LocalDateTime.now();

        Payment payment = Payment.builder()
                .reservation(reservation)
                .orderId(orderId)
                .paymentKey(paymentKey)
                .amount(amount)
                .paymentStatus(PaymentStatus.COMPLETED)
                .paymentMethod(resolveMethod(tossResult.method()))
                .pgProvider("TOSS")
                .paidAt(paidAt)
                .createdAt(LocalDateTime.now())
                .build();
        paymentRepository.save(payment);
    }

    // ── seatId 파싱 → Seat + Ticket 신규 생성 (결제 완료 시 DB에 기록) ──
    // seatId 형식: {prefix}{rowNo}{seatNo} (예: VC5 = VIP/C행/5번)
    private Ticket createTicket(Long scheduleId, String seatId) {
        char   prefixChar = seatId.charAt(0);
        String rowNo      = String.valueOf(seatId.charAt(1));
        String seatNo     = seatId.substring(2);

        SeatType seatType = switch (prefixChar) {
            case 'V' -> SeatType.V;
            case 'R' -> SeatType.R;
            case 'S' -> SeatType.S;
            default  -> throw new IllegalArgumentException("알 수 없는 좌석 구역: " + prefixChar);
        };

        Seat seat = Seat.builder()
                .rowNo(rowNo)
                .seatNo(seatNo)
                .seatType(seatType)
                .build();
        seatRepository.save(seat);

        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("회차를 찾을 수 없습니다: " + scheduleId));

        Ticket ticket = Ticket.builder()
                .schedule(schedule)
                .seat(seat)
                .status(TicketStatus.SOLD)
                .build();
        return ticketRepository.save(ticket);
    }

    // ── Toss method 문자열 → PaymentMethod enum ───────────────────────────
    private PaymentMethod resolveMethod(String method) {
        if (method == null) return PaymentMethod.CARD;
        return switch (method) {
            case "카드"       -> PaymentMethod.CARD;
            case "가상계좌"    -> PaymentMethod.VIRTUAL_ACCOUNT;
            case "간편결제"    -> PaymentMethod.EASY_PAY;
            case "휴대폰"      -> PaymentMethod.MOBILE;
            case "계좌이체"    -> PaymentMethod.TRANSFER;
            default           -> PaymentMethod.CARD;
        };
    }
}
