package portfolio.ticketplay.dto.mypage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import portfolio.ticketplay.Entity.Seat;
import portfolio.ticketplay.Entity.SeatType;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MyPageSeatDto {
    private String rowNo;
    private String seatNo;
    private SeatType seatType;
    public static MyPageSeatDto from(Seat seat) {
        MyPageSeatDto dto = new MyPageSeatDto();
        dto.setRowNo(seat.getRowNo());
        dto.setSeatNo(seat.getSeatNo());
        dto.setSeatType(seat.getSeatType());
        return dto;
    }
}
