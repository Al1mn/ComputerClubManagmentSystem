package floopy.dev.cybercore.repository;

import floopy.dev.cybercore.model.Account;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByEmail(String email);

    Optional<Account> findByEmailAndDeletedAtIsNull(String email);
    Optional<Account> findByIdAndDeletedAtIsNull(long id);
    boolean existsByIdAndDeletedAtIsNull(long id);
    java.util.List<Account> findByDeletedAtIsNullOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id and a.deletedAt is null")
    Optional<Account> lockById(long id);
}
