package portfolio.ticketplay.dto.mypage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import portfolio.ticketplay.Entity.ReservationItem;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MyPageReservationItemDto {
    private MyPageTicketDto ticket;

    public static MyPageReservationItemDto from(ReservationItem reservationItem) {
        MyPageReservationItemDto reservationItemDto = new MyPageReservationItemDto();
        reservationItemDto.setTicket( MyPageTicketDto.from(reservationItem.getTicket()));
        return reservationItemDto;
    }
}
