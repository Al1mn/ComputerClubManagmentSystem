package floopy.dev.computer_club_menegment_system.club;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
class DashboardService {
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd.MM · HH:mm").withZone(ClubClock.ZONE);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ClubClock.ZONE);

    record Interval(long start, long end, boolean active) {}
    record Station(long id, String code, String zone, long zoneId, int rate, String hardware,
                   boolean maintenance, List<Interval> slots) {}
    record Floor(long now, List<Station> stations) {}
    record Game(long id, String pc, String customer, String time, String state,
                boolean active, boolean canStart, int amount, long deadline) {}
    record Payment(long id, String customer, String time, String state, int amount) {}
    record Dashboard(List<Game> games, List<Game> history, List<Payment> payments, List<Zone> zones,
                     WalletService.Balance balance, boolean pending, boolean more) {}

    private final Computers computers;
    private final Bookings bookings;
    private final Zones zones;
    private final WalletService wallet;
    private final TopUps topUps;
    private final Clock clock;

    DashboardService(Computers computers, Bookings bookings, Zones zones, WalletService wallet,
                     TopUps topUps, Clock clock) {
        this.computers = computers;
        this.bookings = bookings;
        this.zones = zones;
        this.wallet = wallet;
        this.topUps = topUps;
        this.clock = clock;
    }

    Floor floor() {
        Map<Long, List<Interval>> slots = new HashMap<>();
        for (var b : bookings.occupancy()) {
            slots.computeIfAbsent(b.getComputerId(), k -> new ArrayList<>())
                    .add(new Interval(b.getStartTime().toEpochMilli(), b.getEndTime().toEpochMilli(), b.getStartedAt() != null));
        }
        return new Floor(clock.millis(), computers.findAllByOrderByCode().stream().map(pc ->
                new Station(pc.id, pc.code, pc.zone.name, pc.zone.id, pc.zone.hourlyRate,
                        pc.hardware, pc.maintenance, slots.getOrDefault(pc.id, List.of()))).toList());
    }

    Dashboard dashboard(Account viewer, int page) {
        var admin = viewer.isAdmin();
        var games = admin ? bookings.upcoming() : bookings.upcomingFor(viewer.id);
        var payments = admin ? topUps.findByApprovedIsNullOrderByRequestedAt()
                : topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(viewer.id);
        var history = bookings.history(admin, viewer.id, PageRequest.of(page, 10));
        return new Dashboard(games.stream().map(this::game).toList(),
                history.stream().map(this::game).toList(), payments.stream().map(this::payment).toList(),
                zones.findAllByOrderById(), admin ? null : wallet.balance(viewer.id),
                payments.stream().anyMatch(p -> p.approved == null), history.hasNext());
    }

    private Game game(Booking b) {
        var start = b.startedAt == null ? b.startsAt : b.startedAt;
        var end = b.finishedAt == null ? b.endsAt : b.finishedAt;
        boolean active = b.startedAt != null;
        var state = b.cancelledAt != null ? "Отменено" : b.finishedAt != null ? "Завершено"
                : active ? "В игре" : "Бронь";
        var deadline = active ? b.endsAt : b.startsAt.plus(Booking.GRACE);
        var now = clock.instant();
        return new Game(b.id, b.computer.code, b.customer.email,
                SHORT.format(start) + " – " + TIME.format(end), state, active,
                !now.isBefore(b.startsAt) && now.isBefore(deadline),
                b.open() ? b.hold() : b.charge == null ? 0 : b.charge, deadline.toEpochMilli());
    }

    private Payment payment(TopUp t) {
        String state = t.approved == null ? "Ждёт оплаты" : t.approved ? "Зачислено" : "Отклонено";
        return new Payment(t.id, t.customer.email, SHORT.format(t.requestedAt), state, t.amount);
    }
}
