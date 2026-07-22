package portfolio.ticketplay.repository;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import portfolio.ticketplay.Entity.Work;
import static portfolio.ticketplay.Entity.QWork.work;

import java.util.List;

@RequiredArgsConstructor
public class CustomWorkRepositoryImpl implements CustomWorkRepository{

    private final JPAQueryFactory queryFactory;

    @Override
    public List<Work> findByWorkName(String workName) {

        List<Work> findWorks = queryFactory.selectFrom(work)
                .where(isWorkNameContains(workName))
                .fetch();
        return findWorks;
    }

    @Override
    public Page<Work> findAllByCategory(String category, String searchText, Pageable pageable) {
        List<Work> content = queryFactory.selectFrom(work)
                                         .where(isCategoryContains(category),
                                                isWorkNameContains(searchText))
                                         .offset(pageable.getOffset())
                                         .limit(pageable.getPageSize())
                                         .fetch();

        Long total = queryFactory.select(work.count())
                                 .from(work)
                                 .where(isCategoryContains(category),
                                        isWorkNameContains(searchText))
                                 .fetchOne();

        return new PageImpl<>(content, pageable, total == null? 0 : total);
    }

    private BooleanExpression isWorkNameContains(String workName) {
        return workName != null ? work.workName.contains(workName) : null;
    }

    private BooleanExpression isCategoryContains(String category) {
        return category != null ? work.category.contains(category) : null;
    }

}
