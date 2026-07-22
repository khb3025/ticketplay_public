package portfolio.ticketplay;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;

class UnitTest {

    @Test
    void 패스워드_암호화(){
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        String encodedPassword = passwordEncoder.encode("1234");
        System.out.println("1234 >>> " + encodedPassword);
        
        assertThat(passwordEncoder.matches("1234", encodedPassword)).isTrue();
    }
}
