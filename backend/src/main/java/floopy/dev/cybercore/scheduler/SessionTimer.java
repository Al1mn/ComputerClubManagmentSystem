package floopy.dev.cybercore.scheduler;

import floopy.dev.cybercore.model.Booking;
import floopy.dev.cybercore.repository.BookingRepository;
import floopy.dev.cybercore.service.BookingService;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SessionTimer {
    private final BookingRepository bookings;
    private final BookingService service;
    private final Clock clock;

    public SessionTimer(BookingRepository bookings, BookingService service, Clock clock) {
        this.bookings = bookings;
        this.service = service;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 5000)
    public void settle() {
        var now = clock.instant();
        bookings.due(now, now.minus(Booking.GRACE)).forEach(service::expire);
    }
}
