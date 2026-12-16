package floopy.dev.cybercore.integration;

import floopy.dev.cybercore.exception.ClubException;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.model.Booking;
import floopy.dev.cybercore.model.Computer;
import floopy.dev.cybercore.repository.AccountRepository;
import floopy.dev.cybercore.repository.BookingRepository;
import floopy.dev.cybercore.repository.ComputerRepository;
import floopy.dev.cybercore.repository.TopUpRepository;
import floopy.dev.cybercore.scheduler.SessionTimer;
import floopy.dev.cybercore.service.BookingService;
import floopy.dev.cybercore.service.DashboardService;
import floopy.dev.cybercore.service.FloorService;
import floopy.dev.cybercore.service.WalletService;
import java.time.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;
import static floopy.dev.cybercore.service.BookingService.Action.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClubTests {
    @Autowired AccountRepository accounts;
    @Autowired ComputerRepository computers;
    @Autowired BookingService bookings;
    @Autowired TopUpRepository topUps;
    @Autowired WalletService wallet;
    @Autowired FloorService floor;
    @Autowired Clock clock;
    @Autowired DashboardService dashboard;
    @Autowired BookingRepository repository;
    @Autowired SessionTimer timer;

    private Account gamer, staff, other;
    private Computer pc;
    private LocalDateTime tomorrow;

    @BeforeEach void setup() {
        gamer = accounts.save(new Account("gamer@test.com", "Gamer", "unused", Account.Role.CUSTOMER));
        other = accounts.save(new Account("other@test.com", "Other", "unused", Account.Role.CUSTOMER));
        staff = accounts.save(new Account("staff@test.com", "Staff", "unused", Account.Role.ADMIN));
        pc = computers.findAllByOrderByCode().getFirst();
        tomorrow = LocalDateTime.now(clock).plusDays(1).withNano(0);
    }

    private void credit(Account player, int amount) {
        wallet.request(player, amount);
        var request = topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(player.getId()).getFirst();
        assertThat(wallet.balance(player.getId()).total()).isZero();
        wallet.review(staff, request.getId(), true);
    }

    @Test void playAndSettle() {
        credit(gamer, 600);
        var current = bookings.reserve(gamer, pc.getId(), null, 60);
        assertThat(wallet.balance(gamer.getId()).available()).isZero();
        bookings.change(staff, current.getId(), FINISH);
        assertThat(wallet.balance(gamer.getId()).available()).isEqualTo(590);
        assertThatThrownBy(() -> bookings.change(gamer, current.getId(), FINISH)).isInstanceOf(ClubException.class);
    }

    @Test void futureReservationAndAdminCancellation() {
        credit(gamer, 600);
        var future = bookings.reserve(gamer, pc.getId(), tomorrow, 60);
        assertThat(wallet.balance(gamer.getId()).reserved()).isEqualTo(600);
        bookings.change(staff, future.getId(), CANCEL);
        assertThat(wallet.balance(gamer.getId()).available()).isEqualTo(600);
    }

    @Test void cannotOverdrawEvenForSeparateSlots() {
        credit(gamer, 600);
        bookings.reserve(gamer, pc.getId(), tomorrow, 60);
        assertThatThrownBy(() -> bookings.reserve(gamer, pc.getId(), tomorrow.plusHours(1), 15))
                .hasMessageContaining("Недостаточно");
    }

    @Test void doubleBookingBlocked() {
        credit(gamer, 600);
        credit(other, 600);
        bookings.reserve(gamer, pc.getId(), tomorrow, 60);
        assertThatThrownBy(() -> bookings.reserve(other, pc.getId(), tomorrow.plusMinutes(59), 15))
                .hasMessageContaining("занят");
    }

    @Test void cannotCancelOtherPlayersBooking() {
        credit(gamer, 600);
        var slot = bookings.reserve(gamer, pc.getId(), tomorrow, 60);
        assertThatThrownBy(() -> bookings.change(other, slot.getId(), CANCEL)).hasMessageContaining("доступа");
    }

    @Test void cannotReviewTwice() {
        credit(gamer, 600);
        var request = topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(gamer.getId()).getFirst();
        assertThatThrownBy(() -> wallet.review(staff, request.getId(), true)).hasMessageContaining("обработана");
    }

    @Test void maintenanceBlocksPlay() {
        floor.save(pc.getId(), pc.getCode(), pc.getZone().getId(), pc.getHardware(), true);
        assertThatThrownBy(() -> bookings.reserve(gamer, pc.getId(), null, 15)).hasMessageContaining("обслуживании");
    }

    @Test void timerSettlesExpiredGameAndReleasesStation() {
        credit(gamer, 600);
        var start = clock.instant().minusSeconds(7200);
        var game = new Booking(gamer, pc, start, 60);
        game.start(start);
        repository.saveAndFlush(game);
        assertThat(dashboard.floor().stations().getFirst().slots()).hasSize(1);
        timer.settle();
        timer.settle();
        assertThat(dashboard.floor().stations().getFirst().slots()).isEmpty();
        assertThat(wallet.balance(gamer.getId()).total()).isZero();
        assertThat(dashboard.dashboard(gamer, 0).history().getFirst().amount()).isEqualTo(600);
    }

    @Test void playerChecksInDuringGracePeriod() {
        credit(gamer, 600);
        var slot = repository.saveAndFlush(new Booking(gamer, pc, clock.instant().minusSeconds(35), 60));
        bookings.change(gamer, slot.getId(), START);
        assertThat(dashboard.floor().stations().getFirst().slots().getFirst().active()).isTrue();
        assertThat(dashboard.dashboard(other, 0).games()).isEmpty();
        assertThat(dashboard.dashboard(staff, 0).games()).hasSize(1);
    }
}
