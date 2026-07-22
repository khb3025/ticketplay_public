package portfolio.ticketplay.controller.api;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import portfolio.ticketplay.Entity.Work;
import portfolio.ticketplay.dto.WorkDto;
import portfolio.ticketplay.dto.response.ApiResponse;
import portfolio.ticketplay.service.UserService;
import portfolio.ticketplay.service.WorkService;

import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/work")
@RequiredArgsConstructor
@Slf4j
public class WorkApiController {

    private final UserService userService;
    private final WorkService workService;

    @GetMapping("/{category}/list")
    public ResponseEntity<ApiResponse<Page<WorkDto>>> getWorksByCategory(@PathVariable String category,
                                                                         @RequestParam(defaultValue = "0") Integer page,
                                                                         @RequestParam(defaultValue = "10") Integer size,
                                                                         @RequestParam(name="searchText", required = false) String searchText) {
        log.info("category : " + category);
        log.info("page : " + page);
        log.info("size : " + size);
        Page<WorkDto> pageRequest = workService.findAllByCategory(category, searchText, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        log.info("pageRequest : " + pageRequest);
        return ResponseEntity.ok(ApiResponse.success(pageRequest));
    }

    @GetMapping("/main") public ResponseEntity<ApiResponse<Map<String, List<WorkDto>>>> getWorkList() {

        Map<String, List<WorkDto>> result = workService.findAllWorks();
        log.info("result : " + result);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Map<String, List<WorkDto>>>> searchWorkList(@RequestParam("searchText") String searchText) {
        Map<String, List<WorkDto>> result = workService.findWorks(searchText);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{workId}/schedule/{scheduleId}")
    public ResponseEntity<ApiResponse<WorkDto>> createWork(@PathVariable Long workId,
                                                           @PathVariable Long scheduleId) {
        WorkDto findWork = workService.findByIdAndSchedule_Id(workId, scheduleId);
        return ResponseEntity.ok(ApiResponse.success(findWork));
    }

}
