package portfolio.ticketplay;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.Rollback;
import portfolio.ticketplay.Entity.Role;
import portfolio.ticketplay.Entity.Sex;
import portfolio.ticketplay.dto.SignupUserDto;
import portfolio.ticketplay.repository.UserJpaRepository;
import portfolio.ticketplay.repository.UserRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Rollback(true)
@Import({TestcontainersConfiguration.class, UserJpaRepository.class})
public class UserDataJpaTest {

    @Autowired
    UserRepository userRepository;

    @Autowired
    UserJpaRepository userJpaRepository;

    @Test
    void existUserTest(){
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
        Long userId = userJpaRepository.signUp(
                signupUserDto.getUserId(),
                signupUserDto.getUsername(),
                signupUserDto.getEmail(),
                signupUserDto.getPassword(),
                signupUserDto.getPhone(),
                signupUserDto.getBirth(),
                signupUserDto.getSex() == "male" ? Sex.M : Sex.F,
                signupUserDto.getPersonalInfoAgree(),
                signupUserDto.getMarketingAgree(),
                signupUserDto.getRole() == "USER" ? Role.USER : Role.ADMIN
        );

        // then
        assertThat(userId).isNotNull();
        assertThat(userRepository.existsByUserId("testuser")).isTrue();
    }
}
