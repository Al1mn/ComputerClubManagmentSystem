package floopy.dev.computer_club_menegment_system.club;

import java.time.*;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static floopy.dev.computer_club_menegment_system.club.ClubException.require;

@Service
@Transactional
class BookingService {
    private final Accounts accounts;
    private final Computers computers;
    private final Bookings bookings;
    private final WalletService wallet;
    private final Clock clock;

    BookingService(Accounts accounts, Computers computers, Bookings bookings, WalletService wallet, Clock clock) {
        this.accounts = accounts;
        this.computers = computers;
        this.bookings = bookings;
        this.wallet = wallet;
        this.clock = clock;
    }

    Booking reserve(Account customer, long computerId, LocalDateTime start, int minutes) {
        require(!customer.isAdmin(), "Выберите клиента.");
        require(minutes >= 15 && minutes <= 360 && minutes % 15 == 0, "Длительность от 15 до 360 минут с шагом 15.");
        // Serialize decisions about the same wallet, even for non-overlapping slots.
        var owner = accounts.lockById(customer.id).orElseThrow(ClubException::missing);
        var computer = computers.lockById(computerId).orElseThrow(ClubException::missing);
        require(!computer.maintenance, "Компьютер на обслуживании.");
        var now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        var requested = start == null ? now : start.atZone(ClubClock.ZONE).toInstant();
        require(!requested.isBefore(now) && !requested.isAfter(now.plus(30, ChronoUnit.DAYS)),
                "Укажите будущее время в пределах 30 дней.");
        var booking = new Booking(owner, computer, requested, minutes);
        require(!bookings.conflicts(computerId, owner.id, requested, booking.endsAt),
                "Компьютер или игрок уже занят в это время.");
        require(wallet.balance(owner.id).available() >= booking.hold(), "Недостаточно средств. Пополните кошелёк.");
        if (start == null) booking.startedAt = now;
        return bookings.saveAndFlush(booking);
    }

    enum Action { START, CANCEL, FINISH }

    void change(Account actor, long id, Action action) {
        var booking = bookings.lockById(id).orElseThrow(ClubException::missing);
        require(actor.isAdmin() || booking.customer.id.equals(actor.id), "Нет доступа к брони.");
        accounts.lockById(booking.customer.id).orElseThrow(ClubException::missing);
        var now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        require(booking.open(), "Бронь уже закрыта.");
        if (booking.expire(now)) return;
        switch (action) {
            case START -> {
                require(booking.startedAt == null && !now.isBefore(booking.startsAt),
                        "Начать можно в первые 10 минут брони.");
                booking.startedAt = now;
            }
            case CANCEL -> {
                require(booking.startedAt == null, "Игра уже началась.");
                booking.cancelledAt = now;
            }
            case FINISH -> {
                require(booking.startedAt != null, "Игра ещё не началась.");
                booking.finish(now);
            }
        }
    }

    void expire(long id) {
        bookings.lockById(id).filter(Booking::open).ifPresent(booking -> {
            accounts.lockById(booking.customer.id).orElseThrow(ClubException::missing);
            booking.expire(clock.instant());
        });
    }
}
