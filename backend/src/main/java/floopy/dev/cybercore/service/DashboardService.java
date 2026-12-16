package floopy.dev.cybercore.service;

import floopy.dev.cybercore.config.ClubClock;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.model.Booking;
import floopy.dev.cybercore.model.TopUp;
import floopy.dev.cybercore.model.Zone;
import floopy.dev.cybercore.repository.BookingRepository;
import floopy.dev.cybercore.repository.ComputerRepository;
import floopy.dev.cybercore.repository.TopUpRepository;
import floopy.dev.cybercore.repository.ZoneRepository;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class DashboardService {
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd.MM · HH:mm").withZone(ClubClock.ZONE);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ClubClock.ZONE);

    public record Interval(long start, long end, boolean active) {}
    public record Station(long id, String code, String zone, long zoneId, int rate, String hardware,
                   boolean maintenance, List<Interval> slots) {}
    public record Floor(long now, List<Station> stations) {}
    public record Game(long id, String pc, String customer, String time, String state,
                boolean active, boolean canStart, int amount, long deadline) {}
    public record Payment(long id, String customer, String time, String state, int amount) {}
    public record Dashboard(List<Game> games, List<Game> history, List<Payment> payments, List<Zone> zones,
                     WalletService.Balance balance, boolean pending, boolean more) {}

    private final ComputerRepository computers;
    private final BookingRepository bookings;
    private final ZoneRepository zones;
    private final WalletService wallet;
    private final TopUpRepository topUps;
    private final Clock clock;

    public DashboardService(ComputerRepository computers, BookingRepository bookings, ZoneRepository zones, WalletService wallet,
                     TopUpRepository topUps, Clock clock) {
        this.computers = computers;
        this.bookings = bookings;
        this.zones = zones;
        this.wallet = wallet;
        this.topUps = topUps;
        this.clock = clock;
    }

    public Floor floor() {
        Map<Long, List<Interval>> slots = new HashMap<>();
        for (var b : bookings.occupancy()) {
            slots.computeIfAbsent(b.getComputerId(), k -> new ArrayList<>())
                    .add(new Interval(b.getStartTime().toEpochMilli(), b.getEndTime().toEpochMilli(), b.getStartedAt() != null));
        }
        return new Floor(clock.millis(), computers.findAllByOrderByCode().stream().map(pc ->
                new Station(pc.getId(), pc.getCode(), pc.getZone().getName(), pc.getZone().getId(), pc.getZone().getHourlyRate(),
                        pc.getHardware(), pc.isMaintenance(), slots.getOrDefault(pc.getId(), List.of()))).toList());
    }

    public Dashboard dashboard(Account viewer, int page) {
        var admin = viewer.isAdmin();
        var games = admin ? bookings.upcoming() : bookings.upcomingFor(viewer.getId());
        var payments = admin ? topUps.findByApprovedIsNullOrderByRequestedAt()
                : topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(viewer.getId());
        var history = bookings.history(admin, viewer.getId(), PageRequest.of(page, 10));
        return new Dashboard(games.stream().map(this::game).toList(),
                history.stream().map(this::game).toList(), payments.stream().map(this::payment).toList(),
                zones.findAllByOrderById(), admin ? null : wallet.balance(viewer.getId()),
                payments.stream().anyMatch(p -> p.getApproved() == null), history.hasNext());
    }

    private Game game(Booking b) {
        var start = b.getStartedAt() == null ? b.getStartsAt() : b.getStartedAt();
        var end = b.getFinishedAt() == null ? b.getEndsAt() : b.getFinishedAt();
        boolean active = b.getStartedAt() != null;
        var state = b.getCancelledAt() != null ? "Отменено" : b.getFinishedAt() != null ? "Завершено"
                : active ? "В игре" : "Бронь";
        var deadline = active ? b.getEndsAt() : b.getStartsAt().plus(Booking.GRACE);
        var now = clock.instant();
        return new Game(b.getId(), b.getComputer().getCode(), b.getCustomer().getEmail(),
                SHORT.format(start) + " – " + TIME.format(end), state, active,
                !now.isBefore(b.getStartsAt()) && now.isBefore(deadline),
                b.open() ? b.hold() : b.getCharge() == null ? 0 : b.getCharge(), deadline.toEpochMilli());
    }

    private Payment payment(TopUp t) {
        String state = t.getApproved() == null ? "Ждёт оплаты" : t.getApproved() ? "Зачислено" : "Отклонено";
        return new Payment(t.getId(), t.getCustomer().getEmail(), SHORT.format(t.getRequestedAt()), state, t.getAmount());
    }
}
