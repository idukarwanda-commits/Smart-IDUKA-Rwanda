package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Page<Payment> findAllByShopIdOrderByPaidAtDesc(Long shopId, Pageable pageable);

    List<Payment> findAllByShopIdOrderByPaidAtAsc(Long shopId);

    List<Payment> findAllByShopIdAndRevenueTypeAndPaidAtGreaterThanEqualOrderByPaidAtAsc(
            Long shopId, String revenueType, LocalDateTime start);

    Page<Payment> findByLoanIdAndShopIdOrderByPaidAtDesc(Long loanId, Long shopId, Pageable pageable);

    Page<Payment> findBySaleIdAndShopIdOrderByPaidAtDesc(Long saleId, Long shopId, Pageable pageable);

    boolean existsByLoanIdAndShopId(Long loanId, Long shopId);

    java.util.Optional<Payment> findByIdAndShopId(Long id, Long shopId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p "
            + "where p.shop.id = :shopId and p.revenueType = 'INTEREST_REVENUE'")
    BigDecimal sumInterestRevenueByShopId(@Param("shopId") Long shopId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p "
            + "where p.shop.id = :shopId and p.revenueType = 'INTEREST_REVENUE' "
            + "and p.paidAt >= :start and p.paidAt < :end")
    BigDecimal sumInterestRevenueByShopIdAndPaidAtRange(
            @Param("shopId") Long shopId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
