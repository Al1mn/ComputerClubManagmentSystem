package floopy.dev.computer_club_menegment_system.club;

import java.time.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;
import static floopy.dev.computer_club_menegment_system.club.BookingService.Action.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClubTests {
    @Autowired Accounts accounts;
    @Autowired Computers computers;
    @Autowired BookingService bookings;
    @Autowired TopUps topUps;
    @Autowired WalletService wallet;
    @Autowired FloorService floor;
    @Autowired Clock clock;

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
        var request = topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(player.id).getFirst();
        assertThat(wallet.balance(player.id).total()).isZero();
        wallet.review(staff, request.id, true);
    }

    @Test void playAndSettle() {
        credit(gamer, 600);
        var current = bookings.reserve(gamer, pc.id, null, 60);
        assertThat(wallet.balance(gamer.id).available()).isZero();
        bookings.change(staff, current.id, FINISH);
        assertThat(wallet.balance(gamer.id).available()).isEqualTo(590);
        assertThatThrownBy(() -> bookings.change(gamer, current.id, FINISH)).isInstanceOf(ClubException.class);
    }

    @Test void futureReservationAndAdminCancellation() {
        credit(gamer, 600);
        var future = bookings.reserve(gamer, pc.id, tomorrow, 60);
        assertThat(wallet.balance(gamer.id).reserved()).isEqualTo(600);
        bookings.change(staff, future.id, CANCEL);
        assertThat(wallet.balance(gamer.id).available()).isEqualTo(600);
    }

    @Test void cannotOverdrawEvenForSeparateSlots() {
        credit(gamer, 600);
        bookings.reserve(gamer, pc.id, tomorrow, 60);
        assertThatThrownBy(() -> bookings.reserve(gamer, pc.id, tomorrow.plusHours(1), 15))
                .hasMessageContaining("Недостаточно");
    }

    @Test void doubleBookingBlocked() {
        credit(gamer, 600);
        credit(other, 600);
        bookings.reserve(gamer, pc.id, tomorrow, 60);
        assertThatThrownBy(() -> bookings.reserve(other, pc.id, tomorrow.plusMinutes(59), 15))
                .hasMessageContaining("занят");
    }

    @Test void cannotCancelOtherPlayersBooking() {
        credit(gamer, 600);
        var slot = bookings.reserve(gamer, pc.id, tomorrow, 60);
        assertThatThrownBy(() -> bookings.change(other, slot.id, CANCEL)).hasMessageContaining("доступа");
    }

    @Test void cannotReviewTwice() {
        credit(gamer, 600);
        var request = topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(gamer.id).getFirst();
        assertThatThrownBy(() -> wallet.review(staff, request.id, true)).hasMessageContaining("обработана");
    }

    @Test void maintenanceBlocksPlay() {
        floor.save(pc.id, pc.code, pc.zone.id, pc.hardware, true);
        assertThatThrownBy(() -> bookings.reserve(gamer, pc.id, null, 15)).hasMessageContaining("обслуживании");
    }
}
