package floopy.dev.computer_club_menegment_system.club;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
class ClubClock {
    static final ZoneId ZONE = ZoneId.of("Asia/Almaty");

    @Bean
    Clock clock() {
        return Clock.system(ZONE);
    }
}
