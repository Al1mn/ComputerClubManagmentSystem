package floopy.dev.computer_club_menegment_system.club;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class BookingTests {
    private final Instant start = Instant.parse("2026-12-01T11:00:00Z");

    private Booking booking() {
        var pc = new Computer();
        pc.zone = new Zone();
        pc.zone.hourlyRate = 900;
        return new Booking(new Account(), pc, start, 60);
    }

    @Test void earlyFinishChargesStartedMinutesAtAgreedRate() {
        var booking = booking();
        booking.startedAt = start.plusSeconds(60);
        booking.computer.zone.hourlyRate = 1800;
        booking.finish(start.plusSeconds(121));
        assertThat(booking.hold()).isEqualTo(900);
        assertThat(booking.charge).isEqualTo(30);
    }

    @Test void missedReservationReleasesHoldWithoutCharge() {
        var booking = booking();
        assertThat(booking.expire(start.plusSeconds(599))).isFalse();
        assertThat(booking.expire(start.plusSeconds(600))).isTrue();
        assertThat(booking.open()).isFalse();
        assertThat(booking.charge).isNull();
    }

    @Test void lateTimerIsCappedAtDeadlineAndIdempotent() {
        var booking = booking();
        booking.startedAt = start;
        assertThat(booking.expire(start.plusSeconds(7200))).isTrue();
        assertThat(booking.expire(start.plusSeconds(7300))).isFalse();
        assertThat(booking.charge).isEqualTo(900);
        assertThat(booking.finishedAt).isEqualTo(booking.endsAt);
    }
}
