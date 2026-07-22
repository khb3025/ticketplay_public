package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity
public class Seat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seat_seq")
    private Long id;

    @Column(nullable = false)
    private String rowNo;

    @Column(nullable = false)
    private String seatNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatType seatType;

    @Builder
    public Seat(String rowNo, String seatNo, SeatType seatType) {
        this.rowNo    = rowNo;
        this.seatNo   = seatNo;
        this.seatType = seatType;
    }
}
