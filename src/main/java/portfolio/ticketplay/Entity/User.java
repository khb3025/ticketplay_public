package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Getter;
import portfolio.ticketplay.dto.SignupUserDto;

import java.time.LocalDate;
import java.util.List;

@Entity
@Getter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_seq")
    private Long id;
    @Column(nullable = false)
    private String userId;
    @Column(nullable = false)
    private String userName;
    @Column(nullable = false)
    private String userEmail;
    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String phone;
    private LocalDate birth;

    @Enumerated(EnumType.STRING)
    private Sex sex; // 정체성에 기반한 성이 어딧어 꼬추달림 남자고 자궁달림 여자지

    private Boolean personalInfoAgree;
    private Boolean marketingAgree;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<Reservation> reservation;

    protected User() {}

    private User(
            String userId,
            String userName,
            String email,
            String password,
            String phone,
            LocalDate birth,
            Sex sex,
            Boolean personalInfoAgree,
            Boolean marketingAgree,
            Role role
    ) {
        // signupUserDto의 패스워드는 이미 암호화 되어있다.
        this.userId = userId;
        this.userName = userName;
        this.userEmail = email;
        this.password = password;
        this.phone = phone;
        this.birth = birth;
        this.sex = sex;
        this.personalInfoAgree = personalInfoAgree;
        this.marketingAgree = marketingAgree;
        this.role = role;
    }

    // 회원 예약 추가 편의성 메소드
    public void addReservation(Reservation reservation) {
        this.reservation.add(reservation);
        reservation.setUser(this);
    }

    // 가입 DDD
    public static User signUp(
            String userId,
            String userName,
            String email,
            String password,
            String phone,
            LocalDate birth,
            Sex sex,
            Boolean personalInfoAgree,
            Boolean marketingAgree,
            Role role
    ) {
        return new User(
                userId,
                userName,
                email,
                password,
                phone,
                birth,
                sex,
                personalInfoAgree,
                Boolean.TRUE.equals(marketingAgree),
                role
        );
    }
}
