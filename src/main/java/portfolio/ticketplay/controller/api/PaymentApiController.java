package portfolio.ticketplay.controller.api;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import portfolio.ticketplay.dto.response.ApiResponse;
import portfolio.ticketplay.service.PaymentService;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/payment")
public class PaymentApiController {

    private final PaymentService paymentService;
    private final portfolio.ticketplay.service.SeatReservationService seatReservationService;

    @PostMapping("/confirm")
    public ResponseEntity<ApiResponse<Void>> confirm(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody ConfirmRequest request) {

        boolean isExtends = seatReservationService.extendMySeatsTtl(request.scheduleId(), userDetails.getUsername());
        if(!isExtends) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.fail(400,"선점 시간이 만료되었습니다. 환불 처리됩니다."));
        }
        paymentService.confirmPayment(
                request.paymentKey(),
                request.orderId(),
                request.amount(),
                request.scheduleId(),
                request.workId(),
                userDetails.getUsername()
        );

        return ResponseEntity.ok(ApiResponse.success(null));
    }

    public record ConfirmRequest(
            String  paymentKey,
            String  orderId,
            Integer amount,
            Long    scheduleId,
            Long    workId
    ) {}
}
