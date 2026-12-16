package floopy.dev.computer_club_menegment_system.club;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrencyTests {
    @Autowired Accounts accounts;
    @Autowired Computers computers;
    @Autowired BookingService service;
    @Autowired WalletService wallet;
    @Autowired TopUps topUps;
    @Autowired Clock clock;
    @Autowired JdbcTemplate jdbc;

    private final List<Long> created = new ArrayList<>();
    private Account staff;
    private LocalDateTime tomorrow;

    private Account account(Account.Role role) {
        var account = accounts.save(new Account(UUID.randomUUID() + "@example.org", "Race", "unused", role));
        created.add(account.id);
        return account;
    }

    @BeforeEach void setup() {
        staff = account(Account.Role.ADMIN);
        tomorrow = LocalDateTime.now(clock).plusDays(1).withNano(0);
    }

    // Separate threads need committed fixtures. Remove only this test's records.
    @AfterEach void clean() {
        for (long id : created) {
            jdbc.update("delete from booking where customer_id = ?", id);
            jdbc.update("delete from top_up where customer_id = ?", id);
        }
        accounts.deleteAllById(created);
    }

    private Account funded() {
        var customer = account(Account.Role.CUSTOMER);
        wallet.request(customer, 600);
        var request = topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(customer.id).getFirst();
        wallet.review(staff, request.id, true);
        return customer;
    }

    private void race(Runnable first, Runnable second) throws Exception {
        var gate = new CyclicBarrier(2);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var jobs = List.of(first, second).stream().map(action -> executor.submit(() -> {
                gate.await(5, TimeUnit.SECONDS);
                try {
                    action.run();
                    return true;
                } catch (ClubException expected) {
                    return false;
                }
            })).toList();
            assertThat(List.of(jobs.getFirst().get(10, TimeUnit.SECONDS), jobs.getLast().get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        }
    }

    @Test void oneComputerCannotBeSoldTwice() throws Exception {
        var first = funded();
        var second = funded();
        var pc = computers.findAllByOrderByCode().getFirst();
        race(() -> service.reserve(first, pc.id, tomorrow, 60),
                () -> service.reserve(second, pc.id, tomorrow, 60));
        assertThat(wallet.balance(first.id).reserved() + wallet.balance(second.id).reserved()).isEqualTo(600);
    }

    @Test void differentTimeSlotsStillShareOneWallet() throws Exception {
        var customer = funded();
        var pcs = computers.findAllByOrderByCode();
        race(() -> service.reserve(customer, pcs.getFirst().id, tomorrow, 60),
                () -> service.reserve(customer, pcs.get(1).id, tomorrow.plusHours(2), 60));
        assertThat(wallet.balance(customer.id).available()).isZero();
    }

    @Test void simultaneousReviewsCreditOnce() throws Exception {
        var customer = account(Account.Role.CUSTOMER);
        wallet.request(customer, 2000);
        var id = topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(customer.id).getFirst().id;
        race(() -> wallet.review(staff, id, true), () -> wallet.review(staff, id, true));
        assertThat(wallet.balance(customer.id).total()).isEqualTo(2000);
    }
}
