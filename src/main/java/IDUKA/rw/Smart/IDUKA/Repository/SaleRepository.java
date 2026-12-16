package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.Sale;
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

public interface SaleRepository extends JpaRepository<Sale, Long> {

    Page<Sale> findAllByShopIdOrderByCreatedAtDesc(Long shopId, Pageable pageable);

    @Query("select distinct s from Sale s left join fetch s.items i left join fetch i.product "
            + "where s.shop.id = :shopId and s.createdAt >= :start order by s.createdAt")
    List<Sale> findAllForAiForecastByShopIdSince(
            @Param("shopId") Long shopId, @Param("start") LocalDateTime start);

    @Query("select distinct s from Sale s left join fetch s.items i left join fetch i.product "
            + "left join fetch s.customer "
            + "where s.shop.id = :shopId order by s.createdAt")
    List<Sale> findAllForAnalyticsByShopId(@Param("shopId") Long shopId);

    @Query("select s from Sale s where s.shop.id = :shopId and s.amountPaid < s.totalAmount")
    Page<Sale> findOutstandingByShopId(@Param("shopId") Long shopId, Pageable pageable);

    @Query("select s from Sale s where s.customer is null and s.customerName is not null "
            + "and trim(s.customerName) <> ''")
    Page<Sale> findUnlinkedNamedCustomers(Pageable pageable);

    @Query("select coalesce(sum(s.totalAmount - s.amountPaid), 0) from Sale s "
            + "where s.shop.id = :shopId and s.amountPaid < s.totalAmount")
    BigDecimal sumOutstandingBalance(@Param("shopId") Long shopId);

    @Query("select coalesce(sum(s.totalAmount), 0) from Sale s "
            + "where s.shop.id = :shopId and s.createdAt >= :start and s.createdAt < :end")
    BigDecimal sumSalesRevenueByShopIdAndCreatedAtRange(
            @Param("shopId") Long shopId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("select coalesce(sum(s.totalAmount - s.amountPaid), 0) from Sale s "
            + "where s.shop.id = :shopId and s.createdAt >= :start and s.createdAt < :end "
            + "and s.amountPaid < s.totalAmount")
    BigDecimal sumOutstandingBalanceByShopIdAndCreatedAtRange(
            @Param("shopId") Long shopId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("select coalesce(sum(coalesce(i.unitCost, i.product.unitCost) * i.quantity), 0) "
            + "from SaleItem i where i.sale.shop.id = :shopId "
            + "and i.sale.createdAt >= :start and i.sale.createdAt < :end")
    BigDecimal sumCostOfGoodsSoldByShopIdAndCreatedAtRange(
            @Param("shopId") Long shopId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("select count(s) from Sale s where s.shop.id = :shopId and s.amountPaid < s.totalAmount")
    long countOutstanding(@Param("shopId") Long shopId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.id = :id and s.shop.id = :shopId")
    Optional<Sale> findByIdForUpdateAndShopId(@Param("id") Long id, @Param("shopId") Long shopId);

    Optional<Sale> findByIdAndShopId(Long id, Long shopId);

    boolean existsByItemsProductIdAndShopId(Long productId, Long shopId);
}
