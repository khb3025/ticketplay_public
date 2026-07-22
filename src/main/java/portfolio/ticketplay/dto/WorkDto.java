package portfolio.ticketplay.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import portfolio.ticketplay.Entity.Work;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WorkDto {

    private Long workId;

    private List<ScheduleDto> schedules;

    private String workName;

    private Integer ageLimit;

    private String place;

    private Integer price;

    private String category;

    private String posterUrl;

    private Integer runningTime;

    private Double rating;

    public static WorkDto from(Work work){
        WorkDto workDto = new WorkDto();
        workDto.setWorkId(work.getId());
        workDto.setSchedules(work.getSchedules().stream().map(sche -> {
            ScheduleDto dto = new ScheduleDto();
            dto.setScheduleId(sche.getId());
            dto.setStartTime(sche.getStartTime());
            dto.setEndTime(sche.getEndTime());
            return dto;
        }).toList());
        workDto.setWorkName(work.getWorkName());
        workDto.setAgeLimit(work.getAgeLimit());
        workDto.setPlace(work.getPlace());
        workDto.setPrice(work.getPrice());
        workDto.setCategory(work.getCategory());
        workDto.setPosterUrl(work.getPosterUrl());
        workDto.setRunningTime(work.getRunningTime());
        workDto.setRating(work.getRating());
        return workDto;
    }
}
