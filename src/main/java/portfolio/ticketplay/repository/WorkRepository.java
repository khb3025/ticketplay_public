package portfolio.ticketplay.repository;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import portfolio.ticketplay.Entity.Work;

import java.util.List;
import java.util.Optional;

public interface WorkRepository extends JpaRepository<Work, Long>, CustomWorkRepository {

    // @BatchSize Schedule 설정으로 fetch안해도 정보를 조인해 가져옴.
    /* -> CustomWorkRepository 로 빠짐 (사용x dataJpa 사용자 정의 쿼리 참고용)
    @Query(value="SELECT w FROM Work w " +
                 "WHERE w.category = :category",
           countQuery = "SELECT COUNT(w) FROM Work w WHERE w.category = :category")
    Page<Work> findAllByCategory(String category,Pageable pageable);
    */

    @Query("SELECT w.category FROM Work w GROUP BY w.category")
    List<String> findAllWorksCategories();

    public List<Work> findTop4ByCategoryOrderByIdDesc(String category);
    public List<Work> findTop4ByCategoryOrderByIdAsc(String category);
    public Optional<Work> findById(Long workId);

    @Query("SELECT w FROM Work w join fetch w.schedules s  WHERE w.id = :workId AND s.id = :scheduleId")
    public Optional<Work>findByIdAndSchedules_Id(Long workId, Long scheduleId);
}
