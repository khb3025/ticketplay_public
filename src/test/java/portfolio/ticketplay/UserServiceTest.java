package portfolio.ticketplay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import portfolio.ticketplay.dto.SignupUserDto;
import portfolio.ticketplay.repository.UserJpaRepository;
import portfolio.ticketplay.service.UserService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @InjectMocks
    private UserService userService; // 테스트할 서비스

    @Mock
    private UserJpaRepository userJpaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    public void signUpTest() {
        //given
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

        // when
        // "비밀번호 암호화 요청 시 'encodedPassword'를 반환해라"
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");

        // "DB 저장 성공 시 ID 100L을 반환해라"
        when(userJpaRepository.signUp(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(1L);
        // 2. When: 실제 테스트할 메서드 실행
        Long resultId = userService.signup(signupUserDto);
        // 3. Then: 검증
        assertThat(resultId).isEqualTo(1L); // 결과값이 Mock이 준 값과 같은가?
        assertThat(signupUserDto.getPassword()).isEqualTo("encodedPassword"); // 암호화가 잘 반영되었는가?

        verify(passwordEncoder, times(1)).encode(anyString());
        verify(userJpaRepository, times(1)).signUp(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }
}
