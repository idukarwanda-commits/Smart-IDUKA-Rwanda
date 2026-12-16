package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import java.math.BigDecimal;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySkuAndShopId(String sku, Long shopId);

    boolean existsBySkuAndShopIdAndIdNot(String sku, Long shopId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id and p.shop.id = :shopId")
    java.util.Optional<Product> findByIdForUpdateAndShopId(@Param("id") Long id, @Param("shopId") Long shopId);

    java.util.Optional<Product> findByIdAndShopId(Long id, Long shopId);

    org.springframework.data.domain.Page<Product> findAllByShopId(Long shopId, Pageable pageable);

    List<Product> findAllByShopIdOrderByNameAsc(Long shopId);

    long countByShopId(Long shopId);

    @Query("select p from Product p where p.shop.id = :shopId and p.quantity <= p.lowStockThreshold order by p.name")
    Page<Product> findLowStockProducts(@Param("shopId") Long shopId, Pageable pageable);

    @Query("select coalesce(sum(p.quantity), 0) from Product p where p.shop.id = :shopId and p.unit = :unit")
    BigDecimal sumQuantityByShopIdAndUnit(@Param("shopId") Long shopId, @Param("unit") ProductUnit unit);

    @Query("select coalesce(sum(p.quantity * p.unitCost), 0) from Product p where p.shop.id = :shopId")
    BigDecimal sumInventoryCostValue(@Param("shopId") Long shopId);

    @Query("select coalesce(sum(p.quantity * p.unitPrice), 0) from Product p where p.shop.id = :shopId")
    BigDecimal sumInventoryRetailValue(@Param("shopId") Long shopId);

    @Query("select count(p) from Product p where p.shop.id = :shopId and p.quantity <= p.lowStockThreshold")
    long countLowStockProducts(@Param("shopId") Long shopId);
}
