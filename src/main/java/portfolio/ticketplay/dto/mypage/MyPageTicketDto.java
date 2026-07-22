package portfolio.ticketplay.dto.mypage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import portfolio.ticketplay.Entity.Ticket;

import java.util.List;

import static java.util.stream.Collectors.toList;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MyPageTicketDto {
    private MyPageSeatDto seat;
    private MyPageScheduleDto schedule;

    public static MyPageTicketDto from(Ticket ticket) {
        MyPageTicketDto ticketDto = new MyPageTicketDto();
        ticketDto.setSchedule(MyPageScheduleDto.from(ticket.getSchedule()));
        ticketDto.setSeat( MyPageSeatDto.from(ticket.getSeat()) );
        return ticketDto;
    }
}
