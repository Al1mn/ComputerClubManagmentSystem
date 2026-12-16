package floopy.dev.cybercore.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class ClubClock {
    public static final ZoneId ZONE = ZoneId.of("Asia/Almaty");

    @Bean
    Clock clock() {
        return Clock.system(ZONE);
    }
}
