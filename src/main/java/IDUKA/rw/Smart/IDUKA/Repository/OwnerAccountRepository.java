package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.OwnerAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OwnerAccountRepository extends JpaRepository<OwnerAccount, Long> {

    Optional<OwnerAccount> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
