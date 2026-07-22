package portfolio.ticketplay.controller.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import portfolio.ticketplay.dto.mypage.MyPageDto;
import portfolio.ticketplay.dto.response.ApiResponse;
import portfolio.ticketplay.service.ReservationService;


@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserApiController {

    private final ReservationService reservationService ;

    @GetMapping("/myReservation")
    public ResponseEntity<ApiResponse<MyPageDto>> getUser(@AuthenticationPrincipal UserDetails userDetails) {
        MyPageDto myPageDto = reservationService.findReservationsByUser(userDetails);
        return ResponseEntity.ok(ApiResponse.success(myPageDto));
    }
}
