package portfolio.ticketplay.dto.mypage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import portfolio.ticketplay.Entity.Schedule;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MyPageScheduleDto {
    private Long scheduleId;
    private Integer orderId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public static MyPageScheduleDto from(Schedule schedule) {
        MyPageScheduleDto dto = new MyPageScheduleDto();
        dto.setScheduleId(schedule.getId());
        dto.setOrderId(schedule.getOrderId());
        dto.setStartTime(schedule.getStartTime());
        dto.setEndTime(schedule.getEndTime());
        return dto;
    }
}
