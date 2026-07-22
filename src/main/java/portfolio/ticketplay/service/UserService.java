package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import portfolio.ticketplay.Entity.Role;
import portfolio.ticketplay.Entity.Sex;
import portfolio.ticketplay.dto.SignupUserDto;
import portfolio.ticketplay.repository.UserJpaRepository;
import portfolio.ticketplay.repository.UserRepository;

@Service
@Transactional( readOnly = true )
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepositoryImpl;
    private final UserJpaRepository userJpaRepository;
    private final PasswordEncoder passwordEncoder;

    public boolean checkDuplicateId(String userId){
        return userRepositoryImpl.existsByUserId(userId);
    }

    @Transactional
    public Long signup(SignupUserDto signupUserDto) {
        signupUserDto.setPassword(passwordEncoder.encode(signupUserDto.getPassword()));
        Long userId = userJpaRepository.signUp(
            signupUserDto.getUserId(),
            signupUserDto.getUsername(),
            signupUserDto.getEmail(),
            signupUserDto.getPassword(),
            signupUserDto.getPhone(),
            signupUserDto.getBirth(),
            signupUserDto.getSex().equalsIgnoreCase("male")? Sex.M : Sex.F,
            signupUserDto.getPersonalInfoAgree(),
            signupUserDto.getMarketingAgree(),
            signupUserDto.getRole().equalsIgnoreCase("USER") ? Role.USER : Role.ADMIN
        );
        return userId;
    }
}
