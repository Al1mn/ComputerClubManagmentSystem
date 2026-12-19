package floopy.dev.cybercore.dao;

import jakarta.validation.constraints.*;

public record ComputerRequest(@Positive Long id, @NotBlank @Size(max = 16) String code,
                              @Positive long zoneId, @NotBlank @Size(max = 160) String hardware,
                              boolean maintenance) {}
