package floopy.dev.computer_club_menegment_system.club;

import jakarta.persistence.*;
import java.time.*;
import java.time.temporal.ChronoUnit;

@Entity
class Booking {
    static final Duration GRACE = Duration.ofMinutes(10);

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    Account customer;
    @ManyToOne(optional = false)
    Computer computer;
    Instant startsAt;
    Instant endsAt;
    int hourlyRate;
    Instant startedAt;
    Instant finishedAt;
    Instant cancelledAt;
    Integer charge;

    protected Booking() {}

    Booking(Account customer, Computer computer, Instant start, int minutes) {
        this.customer = customer;
        this.computer = computer;
        startsAt = start;
        endsAt = start.plus(minutes, ChronoUnit.MINUTES);
        hourlyRate = computer.zone.hourlyRate;
    }

    // Round up only once per session, first to minutes, then to whole tenge.
    static int price(int rate, Duration elapsed) {
        long minutes = Math.max(1, Math.ceilDiv(elapsed.toNanos(), 60_000_000_000L));
        return Math.toIntExact(Math.ceilDiv(rate * minutes, 60L));
    }

    int hold() {
        return price(hourlyRate, Duration.between(startsAt, endsAt));
    }

    boolean open() {
        return finishedAt == null && cancelledAt == null;
    }

    boolean expire(Instant now) {
        if (!open()) return false;
        if (startedAt == null && !now.isBefore(startsAt.plus(GRACE))) {
            cancelledAt = now;
            return true;
        }
        if (startedAt != null && !now.isBefore(endsAt)) {
            finish(endsAt);
            return true;
        }
        return false;
    }

    void finish(Instant now) {
        finishedAt = now.isAfter(endsAt) ? endsAt : now;
        charge = price(hourlyRate, Duration.between(startedAt, finishedAt));
    }
}
