package portfolio.ticketplay.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import portfolio.ticketplay.dto.WorkDto;
import portfolio.ticketplay.service.RegistrationService;
import portfolio.ticketplay.service.SeatReservationService;
import portfolio.ticketplay.service.WorkService;

@Slf4j
@Controller
@RequestMapping("/work")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;
    private final RegistrationService registrationService;
    private final SeatReservationService seatReservationService;

    @Value("${toss.payments.client-key}")
    private String tossClientKey;
    @GetMapping("/list.do")
    public String listPage(Model model, @RequestParam(defaultValue = "concert") String category) {
        model.addAttribute("category", category);
        return "list";
    }

    @GetMapping("/detail.do")
    public String workDetailPage(Model model, @RequestParam("workId") Long workId) {
        WorkDto workDto = workService.getWorkById(workId);
        model.addAttribute("work", workDto);
        return "detail";
    }

    @GetMapping("/waiting.do")
    public String waiting(Model model,
                          @RequestParam("workId") Long workId,
                          @RequestParam("scheduleId") Long scheduleId) {
        model.addAttribute("workId", workId);
        model.addAttribute("scheduleId", scheduleId);
        return "waiting";
    }

    @GetMapping("/seat.do")
    public String seatPage(Model model,
                           @AuthenticationPrincipal UserDetails userDetails,
                           @RequestParam("workId") Long workId,
                           @RequestParam("scheduleId") Long scheduleId) {

        // 미인증 사용자 차단
        if (userDetails == null) {
            return "redirect:/user/login.do";
        }

        // active set에 없으면 차단 (대기열을 거치지 않은 직접 접근)
        if (!registrationService.isActive(userDetails.getUsername(), workId, scheduleId)) {
            return "redirect:/";
        }

        model.addAttribute("workId", workId);
        model.addAttribute("scheduleId", scheduleId);
        return "seat";
    }

    @GetMapping("/payment-success.do")
    public String paymentSuccessPage() {
        return "payment-success";
    }

    @GetMapping("/payment-fail.do")
    public String paymentFailPage() {
        return "payment-fail";
    }

    @GetMapping("/payment.do")
    public String paymentPage(  Model model,
                                @AuthenticationPrincipal UserDetails userDetails,
                                @RequestParam("workId") Long workId,
                                @RequestParam("scheduleId") Long scheduleId){

        // 미인증 사용자 차단
        if (userDetails == null) {
            return "redirect:/user/login.do";
        }

        // active set에 없으면 차단 (TTL 만료 or 직접 접근)
        if (!registrationService.isActive(userDetails.getUsername(), workId, scheduleId)) {
            // 본인이 선점한 좌석만 해제
            seatReservationService.releaseByUser(scheduleId, userDetails.getUsername());
            return "redirect:/";
        }

        model.addAttribute("workId", workId);
        model.addAttribute("scheduleId", scheduleId);
        model.addAttribute("tossClientKey", tossClientKey);

        return "payment";
    }


}
