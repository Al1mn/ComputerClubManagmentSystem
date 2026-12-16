package floopy.dev.cybercore.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record BookingRequest(@Positive long computerId, @Min(15) @Max(360) int minutes,
                             LocalDateTime start, @Email @Size(max = 254) String email) {}
