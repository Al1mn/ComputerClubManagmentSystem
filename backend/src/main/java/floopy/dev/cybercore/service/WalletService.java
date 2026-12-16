package floopy.dev.cybercore.service;

import floopy.dev.cybercore.exception.ClubException;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.model.Booking;
import floopy.dev.cybercore.model.TopUp;
import floopy.dev.cybercore.repository.AccountRepository;
import floopy.dev.cybercore.repository.BookingRepository;
import floopy.dev.cybercore.repository.TopUpRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static floopy.dev.cybercore.exception.ClubException.require;

@Service
@Transactional
public class WalletService {
    public record Balance(long total, long reserved) {
        public long available() { return total - reserved; }
    }

    private final AccountRepository accounts;
    private final BookingRepository bookings;
    private final TopUpRepository topUps;
    private final Clock clock;

    public WalletService(AccountRepository accounts, BookingRepository bookings, TopUpRepository topUps, Clock clock) {
        this.accounts = accounts;
        this.bookings = bookings;
        this.topUps = topUps;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Balance balance(long customer) {
        long held = bookings.upcomingFor(customer).stream().mapToLong(Booking::hold).sum();
        return new Balance(topUps.credited(customer) - bookings.spent(customer), held);
    }

    public void request(Account customer, int amount) {
        require(!customer.isAdmin() && amount > 0 && amount <= 1_000_000, "Введите от 1 до 1 000 000 ₸.");
        topUps.saveAndFlush(new TopUp(customer, amount, clock.instant()));
    }

    public void review(Account admin, long id, boolean approve) {
        require(admin.isAdmin(), "Нужны права сотрудника.");
        var request = topUps.lockById(id).orElseThrow(ClubException::missing);
        require(request.getApproved() == null, "Заявка уже обработана.");
        accounts.lockById(request.getCustomer().getId()).orElseThrow(ClubException::missing);
        request.review(admin, clock.instant(), approve);
    }
}
