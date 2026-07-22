package portfolio.ticketplay.repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import portfolio.ticketplay.Entity.Role;
import portfolio.ticketplay.Entity.Sex;
import portfolio.ticketplay.Entity.User;

import java.time.LocalDate;

@Repository
@RequiredArgsConstructor
public class UserJpaRepository {

    private final EntityManager em;

    public Long signUp(
        String userId,
        String userName,
        String email,
        String password,
        String phone,
        LocalDate birth,
        Sex sex,
        Boolean personalInfoAgree,
        Boolean marketingAgree,
        Role role
    ) {
        User newUser = User.signUp(
                userId,
                userName,
                email,
                password,
                phone,
                birth,
                sex,
                personalInfoAgree,
                marketingAgree,
                role
        );
        em.persist(newUser);
        return newUser.getId();
    }

}
