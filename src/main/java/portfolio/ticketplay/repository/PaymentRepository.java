package portfolio.ticketplay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import portfolio.ticketplay.Entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
