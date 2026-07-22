package portfolio.ticketplay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import portfolio.ticketplay.Entity.Ticket;
import portfolio.ticketplay.Entity.TicketStatus;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Query("SELECT t FROM Ticket t JOIN FETCH t.seat s " +
           "WHERE t.schedule.id = :scheduleId AND t.status = :status")
    List<Ticket> findByScheduleIdAndStatus(@Param("scheduleId") Long scheduleId,
                                           @Param("status")     TicketStatus status);
}
