package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
public class PaymentCancel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_cancel_seq")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_seq",nullable = false)
    private Payment payment;

    private String cancelKey;

    @Column(nullable = false)
    private Integer cancelAmount;

    private String cancelReason;
    @Column(nullable = false)
    private LocalDateTime canceledAt;

}
