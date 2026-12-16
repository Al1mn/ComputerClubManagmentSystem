package floopy.dev.cybercore.repository;

import floopy.dev.cybercore.model.Computer;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface ComputerRepository extends JpaRepository<Computer, Long> {
    @EntityGraph(attributePaths = "zone")
    List<Computer> findAllByOrderByCode();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Computer c where c.id = :id")
    Optional<Computer> lockById(long id);
}
