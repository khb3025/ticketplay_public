package portfolio.ticketplay.Entity;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
public class Work {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "work_seq")
    private Long id;

    @OneToMany(mappedBy = "work")
    @BatchSize(size = 100)
    private List<Schedule> schedules = new ArrayList<>();
    @Column(nullable = false)
    private String workName;
    @Column(nullable = false)
    private Integer ageLimit;
    @Column(nullable= false)
    private String place;
    @Column(nullable= false)
    private Integer price;
    @Column(nullable = false)
    private String category;
    @Column(nullable = false)
    private String posterUrl;
    @Column(nullable = false)
    private Integer runningTime;
    private Double rating;

    public void addSchedule(Schedule schedule){
        this.schedules.add(schedule);
        schedule.setWork(this);
    }

}
