package floopy.dev.computer_club_menegment_system.club;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static floopy.dev.computer_club_menegment_system.club.ClubException.require;

@Service
@Transactional
class WalletService {
    record Balance(long total, long reserved) {
        public long available() { return total - reserved; }
    }

    private final Accounts accounts;
    private final Bookings bookings;
    private final TopUps topUps;
    private final Clock clock;

    WalletService(Accounts accounts, Bookings bookings, TopUps topUps, Clock clock) {
        this.accounts = accounts;
        this.bookings = bookings;
        this.topUps = topUps;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    Balance balance(long customer) {
        long held = bookings.upcomingFor(customer).stream().mapToLong(Booking::hold).sum();
        return new Balance(topUps.credited(customer) - bookings.spent(customer), held);
    }

    void request(Account customer, int amount) {
        require(!customer.isAdmin() && amount > 0 && amount <= 1_000_000, "Введите от 1 до 1 000 000 ₸.");
        topUps.saveAndFlush(new TopUp(customer, amount, clock.instant()));
    }

    void review(Account admin, long id, boolean approve) {
        require(admin.isAdmin(), "Нужны права сотрудника.");
        var request = topUps.lockById(id).orElseThrow(ClubException::missing);
        require(request.approved == null, "Заявка уже обработана.");
        accounts.lockById(request.customer.id).orElseThrow(ClubException::missing);
        request.reviewer = admin;
        request.reviewedAt = clock.instant();
        request.approved = approve;
    }
}
