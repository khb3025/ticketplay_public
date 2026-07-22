package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity
public class Ticket {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_seq")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_seq", nullable = false)
    private Schedule schedule;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_seq", nullable = false)
    private Seat seat;

    @Builder
    public Ticket(Schedule schedule, Seat seat, TicketStatus status) {
        this.schedule = schedule;
        this.seat     = seat;
        this.status   = status;
    }

    public void sold() {
        this.status = TicketStatus.SOLD;
    }
}
