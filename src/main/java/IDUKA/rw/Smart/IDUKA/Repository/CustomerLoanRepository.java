package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.CustomerLoan;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.query.Param;

public interface CustomerLoanRepository extends JpaRepository<CustomerLoan, Long> {

    Page<CustomerLoan> findAllByShopIdOrderByCreatedAtDesc(Long shopId, Pageable pageable);

    @Query("select l from CustomerLoan l left join fetch l.customer "
            + "where l.shop.id = :shopId order by l.createdAt")
    List<CustomerLoan> findAllByShopIdOrderByCreatedAtAsc(@Param("shopId") Long shopId);

    @Query("select l from CustomerLoan l where l.customer is null")
    Page<CustomerLoan> findUnlinkedCustomers(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from CustomerLoan l where l.id = :id and l.shop.id = :shopId")
    Optional<CustomerLoan> findByIdForUpdateAndShopId(@Param("id") Long id, @Param("shopId") Long shopId);

    Optional<CustomerLoan> findByIdAndShopId(Long id, Long shopId);

    @Query("select coalesce(sum(l.amount - l.amountPaid), 0) from CustomerLoan l where l.shop.id = :shopId")
    BigDecimal sumOutstandingBalance(@Param("shopId") Long shopId);

    @Query("select coalesce(sum(l.amount - l.amountPaid), 0) from CustomerLoan l "
            + "where l.shop.id = :shopId and l.createdAt >= :start and l.createdAt < :end "
            + "and l.amountPaid < l.amount")
    BigDecimal sumOutstandingBalanceByShopIdAndCreatedAtRange(
            @Param("shopId") Long shopId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("select coalesce(sum(l.amountPaid), 0) from CustomerLoan l where l.shop.id = :shopId")
    BigDecimal sumPaymentsReceived(@Param("shopId") Long shopId);

    @Query("select count(l) from CustomerLoan l where l.shop.id = :shopId and l.amount > l.amountPaid")
    long countOpenLoans(@Param("shopId") Long shopId);
}
