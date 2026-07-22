package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_seq")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_seq", nullable = false)
    private Reservation reservation;

    @Column(nullable = false)
    private String orderId;

    private String paymentKey;

    @Column(nullable = false)
    private Integer amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentStatus paymentStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "method")
    private PaymentMethod paymentMethod;

    @Column(nullable = false)
    private String pgProvider;

    private LocalDateTime paidAt;
    private LocalDateTime canceledAt;
    private String cancelReason;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Builder
    public Payment(Reservation reservation, String orderId, String paymentKey,
                   Integer amount, PaymentStatus paymentStatus, PaymentMethod paymentMethod,
                   String pgProvider, LocalDateTime paidAt, LocalDateTime createdAt) {
        this.reservation   = reservation;
        this.orderId       = orderId;
        this.paymentKey    = paymentKey;
        this.amount        = amount;
        this.paymentStatus = paymentStatus;
        this.paymentMethod = paymentMethod;
        this.pgProvider    = pgProvider;
        this.paidAt        = paidAt;
        this.createdAt     = createdAt;
    }

    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
    }
}
