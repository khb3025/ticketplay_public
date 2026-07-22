package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import portfolio.ticketplay.Entity.Work;
import portfolio.ticketplay.dto.ScheduleDto;
import portfolio.ticketplay.dto.WorkDto;
import portfolio.ticketplay.repository.WorkRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkService {

    private final WorkRepository workRepository;

    public Page<WorkDto> findAllByCategory(String category, String searchText,Pageable pageable) {
        Page<Work> workPage = workRepository.findAllByCategory(category, searchText, pageable);
        if (category == null || category.isBlank()) {
            throw new WorkException(400, "카테고리는 필수입니다.");
        }
        // @BatchSize를 안쓸경우.
        // 1. ScheduleRepository 작성
        // 2. 하기 메소드 ScheduleRepository 에 추가
        //    @Query("SELECT s FROM Schedule s WHERE s.work.id IN :workIds")
        //    List<Schedule> findAllByWorkIds(@Param("workIds") List<Long> workIds);
        // 3. 하기 로직이 최종 반환
        /*
        List<Long> workIds = workPage.getContent().stream()
                .map(Work::getId)
                .toList();

        Map<Long, List<ScheduleDto>> scheduleMap = scheduleRepository.findAllByWorkIds(workIds).stream()
                .collect(Collectors.groupingBy(
                        schedule -> schedule.getWork().getId(),
                        Collectors.mapping(schedule -> {
                            ScheduleDto dto = new ScheduleDto();
                            dto.setScheduleId(schedule.getId());
                            dto.setStartTime(schedule.getStartTime());
                            dto.setEndTime(schedule.getEndTime());
                            return dto;
                        }, Collectors.toList())
                ));

        return workPage.map(work -> new WorkDto(
                work.getId(),
                scheduleMap.getOrDefault(work.getId(), List.of()),
                work.getWorkName(),
                work.getAgeLimit(),
                work.getCategory(),
                work.getPosterUrl(),
                work.getRunningTime()
        ));
        */

        // @BatchSize 설정으로 N+1 성능 이슈 해결
        return workPage.map(work -> new WorkDto(
                work.getId(),
                work.getSchedules().stream().map(schedule->{
                    ScheduleDto scheduleDto = new ScheduleDto();
                    scheduleDto.setScheduleId(schedule.getId());
                    scheduleDto.setStartTime(schedule.getStartTime());
                    scheduleDto.setEndTime(schedule.getEndTime());
                    return scheduleDto;
                }).toList(),
                work.getWorkName(),
                work.getAgeLimit(),
                work.getPlace(),
                work.getPrice(),
                work.getCategory(),
                work.getPosterUrl(),
                work.getRunningTime(),
                work.getRating()
        ));
    }

    public Map<String, List<WorkDto>> findAllWorks(){
        List<String> categories = workRepository.findAllWorksCategories();

        return categories.stream().collect(Collectors.toMap(
          category -> category,
          category -> workRepository.findTop4ByCategoryOrderByIdAsc(category).stream().map(work -> new WorkDto(
                  work.getId(),
                  work.getSchedules().stream().map(schedule -> {
                      ScheduleDto scheduleDto = new ScheduleDto();
                      scheduleDto.setScheduleId(schedule.getId());
                      scheduleDto.setStartTime(schedule.getStartTime());
                      scheduleDto.setEndTime(schedule.getEndTime());
                      return scheduleDto;
                  }).toList(),
                  work.getWorkName(),
                  work.getAgeLimit(),
                  work.getPlace(),
                  work.getPrice(),
                  work.getCategory(),
                  work.getPosterUrl(),
                  work.getRunningTime(),
                  work.getRating()
          )).toList()
        ));
    }

    public Map<String, List<WorkDto>> findWorks(String workName){
        List<String> categories = workRepository.findAllWorksCategories();
        List<Work> works = workRepository.findByWorkName(workName);

        return categories.stream().collect(Collectors.toMap(
            category -> category,
            category -> works.stream()
                  .filter(work -> work.getCategory().equals(category))
                  .map(work -> new WorkDto(
                                work.getId(),
                                work.getSchedules().stream().map(schedule -> {
                                    ScheduleDto scheduleDto = new ScheduleDto();
                                    scheduleDto.setScheduleId(schedule.getId());
                                    scheduleDto.setStartTime(schedule.getStartTime());
                                    scheduleDto.setEndTime(schedule.getEndTime());
                                    return scheduleDto;
                                }).toList(),
                                work.getWorkName(),
                                work.getAgeLimit(),
                                work.getPlace(),
                                work.getPrice(),
                                work.getCategory(),
                                work.getPosterUrl(),
                                work.getRunningTime(),
                                work.getRating()
                  )).toList()
        ));

    }

    public WorkDto getWorkById(Long workId) {
        Work findWork = workRepository.findById(workId).orElseThrow(() -> new WorkException(400, "존재하지 않는 Work 엔티티"));
        return WorkDto.from(findWork);
    }

    public WorkDto findByIdAndSchedule_Id(Long workId, Long scheduleId) {
        Work findWork = workRepository.findByIdAndSchedules_Id(workId, scheduleId).orElseThrow(() -> new WorkException(400, "존재하지 않는 Work 엔티티"));
        return WorkDto.from(findWork);
    }

}
