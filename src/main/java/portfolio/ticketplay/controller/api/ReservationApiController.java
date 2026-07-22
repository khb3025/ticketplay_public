package portfolio.ticketplay.controller.api;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import portfolio.ticketplay.dto.QueueStatusDto;
import portfolio.ticketplay.dto.response.ApiResponse;
import portfolio.ticketplay.service.RegistrationService;
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reservation")
public class ReservationApiController {

    private final RegistrationService registrationService;

    // 대기열 등록 (waiting.html 진입 시 최초 1회)
    @PostMapping("/{workId}/{scheduleId}")
    public ResponseEntity<ApiResponse<QueueStatusDto>> registrationQueue(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workId,
            @PathVariable Long scheduleId) {

        QueueStatusDto status = registrationService.enterQueue(
                userDetails.getUsername(), workId, scheduleId);
        return ResponseEntity.ok(ApiResponse.success(status));
    }

    // 대기 순번 조회 (3초 폴링)
    @GetMapping("/{workId}/{scheduleId}/status")
    public ResponseEntity<ApiResponse<QueueStatusDto>> getQueueStatus(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workId,
            @PathVariable Long scheduleId) {

        QueueStatusDto status = registrationService.getQueueStatus(
                userDetails.getUsername(), workId, scheduleId);
        return ResponseEntity.ok(ApiResponse.success(status));
    }

    // 입장 확정: Lua 원자적 슬롯 선점 → 성공 시 UUID 토큰 반환, 실패 시 null
    // 입장 가능 여부 확인 (스케줄러가 active로 승격시켜주면 true)
    @GetMapping("/{workId}/{scheduleId}/active")
    public ResponseEntity<ApiResponse<Boolean>> checkActive(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workId,
            @PathVariable Long scheduleId) {

        boolean active = registrationService.isActive(
                userDetails.getUsername(), workId, scheduleId);
        return ResponseEntity.ok(ApiResponse.success(active));
    }

    // 활성 유저 남은 TTL 조회 (seat.html 타이머 초기값)
    @GetMapping("/{workId}/{scheduleId}/ttl")
    public ResponseEntity<ApiResponse<Long>> getActiveTtl(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workId,
            @PathVariable Long scheduleId) {
        log.info("username >>> {}", userDetails.getUsername());
        log.info("workId >>> {}", workId);
        log.info("scheduleId >>> {}", scheduleId);

        long ttl = registrationService.getActiveTtlSeconds(
                userDetails.getUsername(), workId, scheduleId);
        log.info("active ttl >>> {}", ttl);
        return ResponseEntity.ok(ApiResponse.success(ttl));
    }

    // 좌석 선택 이탈 (타이머 만료 or 페이지 이탈)
    @DeleteMapping("/{workId}/{scheduleId}/active")
    public ResponseEntity<ApiResponse<Void>> leaveActive(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workId,
            @PathVariable Long scheduleId) {

        registrationService.leaveActive(
                userDetails.getUsername(), workId, scheduleId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
