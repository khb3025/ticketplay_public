package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@NoArgsConstructor
public class Reservation {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_seq")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_seq", nullable = false)
    private User user;

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL)
    private List<ReservationItem> reservationItems = new ArrayList<>();

    @OneToMany(mappedBy = "reservation", fetch = FetchType.LAZY)
    private List<Payment> payments = new ArrayList<>();

    @Builder
    public Reservation(User user, ReservationStatus status, LocalDateTime createdAt) {
        this.user      = user;
        this.status    = status;
        this.createdAt = createdAt;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void addPayment(Payment payment) {
        payment.setReservation(this);
        this.payments.add(payment);
    }

    public void addReservationItem(ReservationItem item) {
        item.setReservation(this);
        this.reservationItems.add(item);
    }
}
