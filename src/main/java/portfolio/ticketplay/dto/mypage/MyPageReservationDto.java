package portfolio.ticketplay.dto.mypage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import portfolio.ticketplay.Entity.Reservation;
import portfolio.ticketplay.Entity.ReservationStatus;
import portfolio.ticketplay.Entity.Ticket;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MyPageReservationDto {
    private ReservationStatus status;
    private LocalDateTime createdAt;
    private MyPageWorkDto work;
    private MyPageScheduleDto schedule;
    private List<MyPageSeatDto> seats;

    public static MyPageReservationDto from(Reservation reservation) {
        MyPageReservationDto dto = new MyPageReservationDto();
        dto.setStatus(reservation.getStatus());
        dto.setCreatedAt(reservation.getCreatedAt());

        Ticket firstTicket = reservation.getReservationItems().get(0).getTicket();
        dto.setWork(MyPageWorkDto.from(firstTicket.getSchedule().getWork()));
        dto.setSchedule(MyPageScheduleDto.from(firstTicket.getSchedule()));

        dto.setSeats(reservation.getReservationItems().stream()
                .map(ri -> MyPageSeatDto.from(ri.getTicket().getSeat()))
                .toList());

        return dto;
    }
}
