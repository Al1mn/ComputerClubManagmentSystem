package floopy.dev.cybercore.repository;

import floopy.dev.cybercore.model.Zone;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface ZoneRepository extends JpaRepository<Zone, Long> {
    List<Zone> findAllByOrderById();
}
