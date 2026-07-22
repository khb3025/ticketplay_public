package portfolio.ticketplay.controller.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import portfolio.ticketplay.dto.response.ApiResponse;
import portfolio.ticketplay.service.SeatReservationService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/seat")
public class SeatApiController {

    private final SeatReservationService seatReservationService;

    // 좌석 선점
    @PostMapping("/{scheduleId}/{seatId}/claim")
    public ResponseEntity<ApiResponse<String>> claim(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long scheduleId,
            @PathVariable String seatId) {

        SeatReservationService.SeatClaimResult result =
                seatReservationService.claim(scheduleId, seatId, userDetails.getUsername());

        return switch (result) {
            case SUCCESS      -> ResponseEntity.ok(ApiResponse.success("SUCCESS"));
            case ALREADY_MINE -> ResponseEntity.ok(ApiResponse.success("ALREADY_MINE"));
            case TAKEN        -> ResponseEntity.ok(ApiResponse.success("TAKEN"));
        };
    }

    // 선점된 좌석 전체 목록 조회 (진입 시 1회 + 폴링)
    @GetMapping("/{scheduleId}/claimed")
    public ResponseEntity<ApiResponse<List<String>>> getClaimed(
            @PathVariable Long scheduleId) {

        List<String> claimed = seatReservationService.getClaimedSeatIds(scheduleId);
        return ResponseEntity.ok(ApiResponse.success(claimed));
    }

    // 결제 완료된 좌석 목록 조회 (DB SOLD → reserved 표시용)
    @GetMapping("/{scheduleId}/sold")
    public ResponseEntity<ApiResponse<List<String>>> getSold(
            @PathVariable Long scheduleId) {

        List<String> sold = seatReservationService.getSoldSeatIds(scheduleId);
        return ResponseEntity.ok(ApiResponse.success(sold));
    }

    // 본인이 선점한 좌석 목록 조회
    @GetMapping("/{scheduleId}/my-claimed")
    public ResponseEntity<ApiResponse<List<String>>> getMyClaimed(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long scheduleId) {

        List<String> myClaimed = seatReservationService.getMySeatIds(scheduleId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(myClaimed));
    }

    // 좌석 선점자 조회 (taken 여부 확인용)
    @GetMapping("/{scheduleId}/{seatId}/owner")
    public ResponseEntity<ApiResponse<String>> getOwner(
            @PathVariable Long scheduleId,
            @PathVariable String seatId) {

        String owner = seatReservationService.getOwner(scheduleId, seatId);
        return ResponseEntity.ok(ApiResponse.success(owner));
    }

    // 좌석 선점 해제
    @DeleteMapping("/{scheduleId}/{seatId}/claim")
    public ResponseEntity<ApiResponse<Void>> release(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long scheduleId,
            @PathVariable String seatId) {

        seatReservationService.release(scheduleId, seatId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // 좌석 선점 해제
    @DeleteMapping("/{scheduleId}/my-seats")
    public ResponseEntity<ApiResponse<Void>> releaseAllMySeat(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long scheduleId) {

        seatReservationService.releaseMySeats(scheduleId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
