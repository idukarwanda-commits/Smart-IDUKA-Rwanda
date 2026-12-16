package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.Shop;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopRepository extends JpaRepository<Shop, Long> {

    Optional<Shop> findByOwnerEmailIgnoreCase(String email);
}
