package floopy.dev.cybercore.repository;

import floopy.dev.cybercore.model.Booking;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.*;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    String OPEN = "b.finishedAt is null and b.cancelledAt is null";

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> lockById(long id);

    @Query("select b.id from Booking b where " + OPEN +
            " and (b.endsAt <= :now or (b.startedAt is null and b.startsAt <= :cutoff))")
    List<Long> due(Instant now, Instant cutoff);

    @Query("select count(b) > 0 from Booking b where " + OPEN +
            " and (b.computer.id = :pc or b.customer.id = :customer) and b.startsAt < :until and b.endsAt > :start")
    boolean conflicts(long pc, long customer, Instant start, Instant until);

    @Query("select count(b) > 0 from Booking b where " + OPEN + " and b.computer.id = :pc")
    boolean inUse(long pc);

    @EntityGraph(attributePaths = {"computer.zone", "customer"})
    @Query("select b from Booking b where " + OPEN + " order by b.startsAt")
    List<Booking> upcoming();

    interface Occupancy {
        Long getComputerId();
        Instant getStartTime();
        Instant getEndTime();
        Instant getStartedAt();
    }

    @Query("select b.computer.id as computerId, b.startsAt as startTime, b.endsAt as endTime, " +
            "b.startedAt as startedAt from Booking b where " + OPEN + " order by b.startsAt")
    List<Occupancy> occupancy();

    @EntityGraph(attributePaths = {"computer.zone", "customer"})
    @Query("select b from Booking b where " + OPEN + " and b.customer.id = :customer order by b.startsAt")
    List<Booking> upcomingFor(long customer);

    @Query("select coalesce(sum(b.charge),0) from Booking b where b.customer.id = :customer")
    long spent(long customer);

    @EntityGraph(attributePaths = {"computer.zone", "customer"})
    @Query("select b from Booking b where (b.finishedAt is not null or b.cancelledAt is not null) " +
            "and (:admin = true or b.customer.id = :customer) order by coalesce(b.finishedAt,b.cancelledAt) desc")
    Slice<Booking> history(boolean admin, long customer, Pageable page);
}
