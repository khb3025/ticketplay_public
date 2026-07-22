package portfolio.ticketplay;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import portfolio.ticketplay.controller.AuthController;
import portfolio.ticketplay.controller.UserController;
import portfolio.ticketplay.dto.SignupUserDto;
import portfolio.ticketplay.security.jwt.CustomUserDetailsService;
import portfolio.ticketplay.security.jwt.JwtProvider;
import portfolio.ticketplay.service.AuthService;
import portfolio.ticketplay.service.UserService;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, UserController.class})
@Import(AuthControllerTest.Config.class)
@TestPropertySource(properties = {
    "jwt.access-expiration=1800",
    "jwt.refresh-expiration=604800",
    "security.cookie-secure=false"
})
public class AuthControllerTest {

    @TestConfiguration
    static class Config {
        @Bean
        public ObjectMapper objectMapper() {
            return JsonMapper.builder()
                    .addModule(new JavaTimeModule())
                    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                    .build();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    AuthController authController;

    @Autowired
    UserController userController;
    
    @MockitoBean
    AuthService authService;

    @MockitoBean
    UserService userService;

    @MockitoBean
    JwtProvider jwtProvider;

    @MockitoBean
    CustomUserDetailsService customUserDetailsService;

    @Test
    public void controllerInjectionTest() {
        // 컨트롤러 주입 확인용 테스트
    }

    @Test
    public void signupTest() throws Exception {
        // given: 테스트용 데이터 준비
        SignupUserDto signupUserDto = new SignupUserDto();
        signupUserDto.setUserId("testuser");
        signupUserDto.setPassword("password123");
        signupUserDto.setUsername("테스터");
        signupUserDto.setEmail("test@test.com");
        signupUserDto.setPhone("01012345678");
        signupUserDto.setBirth(LocalDate.of(1990, 1, 1));
        signupUserDto.setSex("male");
        signupUserDto.setPersonalInfoAgree(true);
        signupUserDto.setMarketingAgree(false);
        signupUserDto.setRole("USER");

        // 서비스의 동작을 Mocking (Stubbing)
        // 실제 DB를 타지 않고, 무조건 1L을 반환하도록 설정
        when(userService.signup(any(SignupUserDto.class))).thenReturn(1L);

        // when & then: API 요청 시뮬레이션 및 검증
        mockMvc.perform(post("/user/signup.do")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupUserDto)))
                .andExpect(status().isOk()) // HTTP 200 응답 확인
                .andExpect(jsonPath("$.status").value("success")) // JSON 응답 필드 확인
                .andExpect(jsonPath("$.message").value("회원가입이 완료되었습니다."));
    }
}
