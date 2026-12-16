package floopy.dev.cybercore.service;

import floopy.dev.cybercore.config.ClubClock;
import floopy.dev.cybercore.exception.ClubException;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.model.Booking;
import floopy.dev.cybercore.repository.AccountRepository;
import floopy.dev.cybercore.repository.BookingRepository;
import floopy.dev.cybercore.repository.ComputerRepository;
import java.time.*;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static floopy.dev.cybercore.exception.ClubException.require;

@Service
@Transactional
public class BookingService {
    private final AccountRepository accounts;
    private final ComputerRepository computers;
    private final BookingRepository bookings;
    private final WalletService wallet;
    private final Clock clock;

    public BookingService(AccountRepository accounts, ComputerRepository computers, BookingRepository bookings, WalletService wallet, Clock clock) {
        this.accounts = accounts;
        this.computers = computers;
        this.bookings = bookings;
        this.wallet = wallet;
        this.clock = clock;
    }

    public Booking reserve(Account customer, long computerId, LocalDateTime start, int minutes) {
        require(!customer.isAdmin(), "Выберите клиента.");
        require(minutes >= 15 && minutes <= 360 && minutes % 15 == 0, "Длительность от 15 до 360 минут с шагом 15.");
        // Serialize decisions about the same wallet, even for non-overlapping slots.
        var owner = accounts.lockById(customer.getId()).orElseThrow(ClubException::missing);
        var computer = computers.lockById(computerId).orElseThrow(ClubException::missing);
        require(!computer.isMaintenance(), "Компьютер на обслуживании.");
        var now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        var requested = start == null ? now : start.atZone(ClubClock.ZONE).toInstant();
        require(!requested.isBefore(now) && !requested.isAfter(now.plus(30, ChronoUnit.DAYS)),
                "Укажите будущее время в пределах 30 дней.");
        var booking = new Booking(owner, computer, requested, minutes);
        require(!bookings.conflicts(computerId, owner.getId(), requested, booking.getEndsAt()),
                "Компьютер или игрок уже занят в это время.");
        require(wallet.balance(owner.getId()).available() >= booking.hold(), "Недостаточно средств. Пополните кошелёк.");
        if (start == null) booking.start(now);
        return bookings.saveAndFlush(booking);
    }

    public enum Action { START, CANCEL, FINISH }

    public void change(Account actor, long id, Action action) {
        var booking = bookings.lockById(id).orElseThrow(ClubException::missing);
        require(actor.isAdmin() || booking.getCustomer().getId().equals(actor.getId()), "Нет доступа к брони.");
        accounts.lockById(booking.getCustomer().getId()).orElseThrow(ClubException::missing);
        var now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        require(booking.open(), "Бронь уже закрыта.");
        if (booking.expire(now)) return;
        switch (action) {
            case START -> booking.start(now);
            case CANCEL -> booking.cancel(now);
            case FINISH -> booking.finish(now);
        }
    }

    public void expire(long id) {
        bookings.lockById(id).filter(Booking::open).ifPresent(booking -> {
            accounts.lockById(booking.getCustomer().getId()).orElseThrow(ClubException::missing);
            booking.expire(clock.instant());
        });
    }
}
