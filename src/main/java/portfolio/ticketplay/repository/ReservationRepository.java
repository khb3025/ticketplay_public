package portfolio.ticketplay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import portfolio.ticketplay.Entity.Reservation;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long>, CustomReservationRepository {

    @Query("SELECT r FROM Reservation r " +
            "JOIN FETCH r.reservationItems ri " +
            "JOIN FETCH ri.ticket t " +
            "JOIN FETCH t.seat s " +
            "JOIN FETCH t.schedule sc " +
            "JOIN FETCH sc.work w " +
            "WHERE r.user.userId = :userId"
    )
    List<Reservation> findReservationsByUser(@Param("userId") String userId);

}
