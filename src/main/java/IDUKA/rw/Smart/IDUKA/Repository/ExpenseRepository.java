package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.Expense;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    Page<Expense> findAllByShopIdOrderByIncurredOnDesc(Long shopId, Pageable pageable);

    List<Expense> findAllByShopIdAndIncurredOnBetweenOrderByIncurredOnAsc(
            Long shopId, LocalDate startDate, LocalDate endDate);

    Optional<Expense> findFirstByShopIdOrderByIncurredOnAsc(Long shopId);

    Optional<Expense> findByIdAndShopId(Long id, Long shopId);

    @Query("select coalesce(sum(e.amount), 0) from Expense e "
            + "where e.shop.id = :shopId and e.incurredOn >= :start and e.incurredOn < :end")
    BigDecimal sumByShopIdAndIncurredOnRange(
            @Param("shopId") Long shopId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);
}
