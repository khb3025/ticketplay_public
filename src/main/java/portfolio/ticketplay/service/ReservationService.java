package portfolio.ticketplay.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import portfolio.ticketplay.Entity.Reservation;
import portfolio.ticketplay.dto.mypage.MyPageDto;
import portfolio.ticketplay.repository.ReservationRepository;
import portfolio.ticketplay.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;

    public MyPageDto findReservationsByUser(UserDetails userDetails) {

        List<Reservation> reservations= reservationRepository.findReservationsByUser(userDetails.getUsername());
        return MyPageDto.from(userDetails, reservations);

    }
}
