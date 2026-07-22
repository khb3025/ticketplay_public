package portfolio.ticketplay.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class QueueStatusDto {
    private Long myRank;     // 내 순번 (1-based)
    private Long ahead;      // 내 앞 대기 인원
    private Long total;      // 전체 대기자 수
    private boolean canEnter; // 입장 가능 여부
}
