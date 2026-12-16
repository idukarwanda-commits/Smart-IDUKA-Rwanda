package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    Page<StockMovement> findByProductIdAndProductShopIdOrderByCreatedAtDesc(
            Long productId, Long shopId, Pageable pageable);

    boolean existsByProductIdAndProductShopId(Long productId, Long shopId);
}
