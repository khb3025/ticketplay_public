package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Entity
public class Schedule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "schedule_seq")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_seq",nullable = false)
    private Work work;

    @Column(nullable = false)
    private Integer orderId;

    @Column(nullable = false)
    LocalDateTime startTime;
    @Column(nullable = false)
    LocalDateTime endTime;

    public void setWork(Work work){
        this.work = work;
        if(!work.getSchedules().contains(this)){
            work.getSchedules().add(this);
        }
    }
}