package portfolio.ticketplay.dto.mypage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import portfolio.ticketplay.Entity.Work;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MyPageWorkDto {
    private Long workId;
    private String workName;
    private String place;
    private Integer price;

    public static MyPageWorkDto from(Work work) {
        MyPageWorkDto workDto = new MyPageWorkDto();
        workDto.setWorkId(work.getId());
        workDto.setWorkName(work.getWorkName());
        workDto.setPlace(work.getPlace());
        workDto.setPrice(work.getPrice());
        return workDto;
    }
}
