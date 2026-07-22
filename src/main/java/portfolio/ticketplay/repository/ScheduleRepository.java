package portfolio.ticketplay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import portfolio.ticketplay.Entity.Schedule;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
}
