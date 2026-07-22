package portfolio.ticketplay.dto.mypage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import portfolio.ticketplay.Entity.Reservation;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MyPageDto {

    // User information
    private String userId;
    private List<MyPageReservationDto> reservations;

    public static MyPageDto from(UserDetails userDetails, List<Reservation> reservations) {

        MyPageDto myPageDto = new MyPageDto();
        myPageDto.setUserId(userDetails.getUsername());
        myPageDto.setReservations( reservations.stream().map( MyPageReservationDto::from ).toList() );
        /*
        myPageDto.setReservations( reservations.stream().map(r ->{
            MyPageReservationDto dto = new MyPageReservationDto();
            dto.setStatus(r.getStatus());
            dto.setCreatedAt(r.getCreatedAt());
            dto.setReservationItems(
                    r.getReservationItems().stream().map(MyPageReservationItemDto::from).toList()
            );
            return dto;
        }).toList());
         */

        return myPageDto;
    }


}
