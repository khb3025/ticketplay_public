package portfolio.ticketplay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import portfolio.ticketplay.Entity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, CustomUserRepository {
    boolean existsByUserId(String userId);
    Optional<User> findByUserId(String userId);
}
