package portfolio.ticketplay.dto;

import lombok.Data;
import portfolio.ticketplay.Entity.Seat;
import portfolio.ticketplay.Entity.SeatType;

@Data
public class SeatDto {
    private Long seatSeq;
    private SeatType seatType;
    private String rowNo;
    private String seatNo;

    private static SeatDto from(Seat seat){
        SeatDto dto = new SeatDto();
        dto.setSeatNo(seat.getSeatNo());
        dto.setSeatType(seat.getSeatType());
        dto.setRowNo(seat.getRowNo());
        dto.setSeatSeq(seat.getId());
        return dto;
    }
}
