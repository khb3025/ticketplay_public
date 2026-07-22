package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "reservation_item")
public class ReservationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_item_seq")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_seq", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_seq", nullable = false)
    private Reservation reservation;

    @Builder
    public ReservationItem(Ticket ticket, Reservation reservation) {
        this.ticket      = ticket;
        this.reservation = reservation;
    }

    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
    }
}
