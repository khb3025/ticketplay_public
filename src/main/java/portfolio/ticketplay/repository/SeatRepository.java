package portfolio.ticketplay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import portfolio.ticketplay.Entity.Seat;

public interface SeatRepository extends JpaRepository<Seat, Long> {
}
