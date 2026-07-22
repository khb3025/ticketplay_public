package portfolio.ticketplay.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import portfolio.ticketplay.Entity.Schedule;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleDto {

    private Long scheduleId;
    @ToString.Exclude
    private WorkDto work;
    private Integer orderId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

}
