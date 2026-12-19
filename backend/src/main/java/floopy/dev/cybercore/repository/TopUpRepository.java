package floopy.dev.cybercore.repository;

import floopy.dev.cybercore.model.TopUp;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface TopUpRepository extends JpaRepository<TopUp, Long> {
    boolean existsByCustomerIdAndApprovedIsNull(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TopUp t where t.id = :id")
    Optional<TopUp> lockById(long id);

    @Query("select coalesce(sum(t.amount),0) from TopUp t where t.customer.id = :customer and t.approved = true")
    long credited(long customer);

    @EntityGraph(attributePaths = "customer")
    List<TopUp> findByApprovedIsNullOrderByRequestedAt();

    List<TopUp> findTop20ByCustomerIdOrderByRequestedAtDesc(long id);
}
