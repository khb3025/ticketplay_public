package portfolio.ticketplay.controller;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import portfolio.ticketplay.dto.DuplicateUserIdResponseDto;
import portfolio.ticketplay.dto.ResponseDto;
import portfolio.ticketplay.dto.SignupUserDto;
import portfolio.ticketplay.dto.LoginDto;
import portfolio.ticketplay.service.UserService;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);
    private final UserService userService;

    @GetMapping("/mypage.do")
    public String mypage() {
        return "mypage";
    }

    @GetMapping("/login.do")
    public String login() {
        return "login";
    }

    @GetMapping("/signup.do")
    public String signup() {
        return "signup";
    }

    @PostMapping("/signup.do")
    @ResponseBody
    public ResponseDto signupPost(@RequestBody @Validated SignupUserDto signupUserDto) {
        log.info("signupUserDto : " + signupUserDto);
        ResponseDto response = new ResponseDto();
        try {
            Long userSeq = userService.signup(signupUserDto);
            log.info("userSeq : " + userSeq);
            response.setStatus("success");
            response.setMessage("회원가입이 완료되었습니다.");
        } catch (Exception e) {
            response.setStatus("fail");
            response.setMessage(e.getMessage());
        }
        return response;
    }

    @PostMapping("/check-duplicate-id")
    @ResponseBody
    public DuplicateUserIdResponseDto checkDuplicateId(@RequestBody Map<String, String> body) {

        String userId = body.get("userId");
        log.info("userId : " + userId);
        boolean isExist = userService.checkDuplicateId(userId);
        DuplicateUserIdResponseDto responseDto = new DuplicateUserIdResponseDto();
        if (isExist) {
            responseDto.setDuplicate(isExist);
            responseDto.setMessage("이미 존재하는 ID 입니다.");
        }else{
            responseDto.setDuplicate(isExist);
            responseDto.setMessage("사용가능한 ID 입니다.");
        }
        return responseDto;
    }

    @PostMapping("/login.do")
    @ResponseBody
    public Map<String,Object> loginPost(@RequestBody LoginDto userDto) {
        Map<String, Object> result = new HashMap<>();
        log.info("PostMapping userDto : " + userDto);
        result.put("success", true);
        result.put("redirectUrl", "/");

        return result;
    }

    @GetMapping("/payment")
    public String payment() {
        return "payment";
    }

    @GetMapping("/waiting")
    public String waiting() {
        return "waiting";
    }
}
