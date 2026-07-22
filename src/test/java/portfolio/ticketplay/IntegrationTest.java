package portfolio.ticketplay;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import portfolio.ticketplay.dto.SignupUserDto;
import portfolio.ticketplay.service.UserService;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class) // 실제 DB(MariaDB 컨테이너) 연결
@Transactional // 테스트 후 롤백
public class IntegrationTest {

    @Autowired
    private UserService userService;

    @Test
    void 회원가입_성공_테스트() {
        // given
        SignupUserDto signupUserDto = new SignupUserDto();
        signupUserDto.setUserId("testuser123");
        signupUserDto.setPassword("password1234");
        signupUserDto.setUsername("테스트유저");
        signupUserDto.setEmail("test@example.com");
        signupUserDto.setPhone("01012345678");
        signupUserDto.setBirth(LocalDate.of(1995, 1, 1));
        signupUserDto.setSex("male");
        signupUserDto.setPersonalInfoAgree(true);
        signupUserDto.setMarketingAgree(false);
        signupUserDto.setRole("USER");

        // when
        Long savedId = userService.signup(signupUserDto);

        // then
        assertThat(savedId).isNotNull(); // DB에서 생성된 PK가 반환되었는지 확인
        System.out.println("회원가입 완료! 생성된 ID: " + savedId);
    }
}
