package floopy.dev.cybercore.model;

import floopy.dev.cybercore.exception.ClubException;
import jakarta.persistence.*;
import java.time.*;
import java.time.temporal.ChronoUnit;

@Entity
public class Booking {
    public static final Duration GRACE = Duration.ofMinutes(10);

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Account customer;
    @ManyToOne(optional = false)
    private Computer computer;
    private Instant startsAt;
    private Instant endsAt;
    private int hourlyRate;
    private Instant startedAt;
    private Instant finishedAt;
    private Instant cancelledAt;
    private Integer charge;

    protected Booking() {}

    public Booking(Account customer, Computer computer, Instant start, int minutes) {
        this.customer = customer;
        this.computer = computer;
        startsAt = start;
        endsAt = start.plus(minutes, ChronoUnit.MINUTES);
        hourlyRate = computer.getZone().getHourlyRate();
    }

    // Round up only once per session, first to minutes, then to whole tenge.
    public static int price(int rate, Duration elapsed) {
        long minutes = Math.max(1, Math.ceilDiv(elapsed.toNanos(), 60_000_000_000L));
        return Math.toIntExact(Math.ceilDiv(rate * minutes, 60L));
    }

    public int hold() {
        return price(hourlyRate, Duration.between(startsAt, endsAt));
    }

    public boolean open() {
        return finishedAt == null && cancelledAt == null;
    }

    public boolean expire(Instant now) {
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

    public void start(Instant now) {
        ClubException.require(open() && startedAt == null && !now.isBefore(startsAt) && now.isBefore(startsAt.plus(GRACE)),
                "Начать можно в первые 10 минут брони.");
        startedAt = now;
    }

    public void cancel(Instant now) {
        ClubException.require(open() && startedAt == null, "Игра уже началась.");
        cancelledAt = now;
    }

    public void finish(Instant now) {
        ClubException.require(open() && startedAt != null, "Игра ещё не началась.");
        finishedAt = now.isAfter(endsAt) ? endsAt : now;
        charge = price(hourlyRate, Duration.between(startedAt, finishedAt));
    }
    public Long getId() { return id; }
    public Account getCustomer() { return customer; }
    public Computer getComputer() { return computer; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public int getHourlyRate() { return hourlyRate; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public Integer getCharge() { return charge; }
}
