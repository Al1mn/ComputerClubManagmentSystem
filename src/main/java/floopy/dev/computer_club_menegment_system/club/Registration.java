package floopy.dev.computer_club_menegment_system.club;

import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;

record Registration(
        @NotBlank @Size(max = 60) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password) {

    @AssertTrue
    public boolean isPasswordWithinLimit() {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
