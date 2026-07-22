package portfolio.ticketplay.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import portfolio.ticketplay.Entity.Work;

import java.util.List;

public interface CustomWorkRepository {
    public List<Work> findByWorkName(String workName);
    public Page<Work> findAllByCategory(String category, String searchText, Pageable pageable);
}
