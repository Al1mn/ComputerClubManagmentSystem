package floopy.dev.computer_club_menegment_system.club;

import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SessionTimer {
    private final Bookings bookings;
    private final BookingService service;
    private final Clock clock;

    SessionTimer(Bookings bookings, BookingService service, Clock clock) {
        this.bookings = bookings;
        this.service = service;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 5000)
    void settle() {
        var now = clock.instant();
        bookings.due(now, now.minus(Booking.GRACE)).forEach(service::expire);
    }
}
