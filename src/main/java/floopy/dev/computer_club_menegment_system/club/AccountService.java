package floopy.dev.computer_club_menegment_system.club;

import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class AccountService {
    private final Accounts accounts;
    private final PasswordEncoder encoder;

    AccountService(Accounts accounts, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.encoder = encoder;
    }

    void register(Registration input) {
        create(input, Account.Role.CUSTOMER);
    }

    private void create(Registration input, Account.Role role) {
        accounts.saveAndFlush(new Account(input.email(), input.name(), encoder.encode(input.password()), role));
    }

    @Bean
    ApplicationRunner bootstrapAdmin(@Value("${club.admin.email}") String email,
                                     @Value("${club.admin.password}") String password, Validator validator) {
        return args -> {
            if (email.isBlank() && password.isBlank()) return;
            var input = new Registration("Администратор", email, password);
            if (!validator.validate(input).isEmpty()) {
                throw new IllegalStateException("Проверьте ADMIN_EMAIL и ADMIN_PASSWORD");
            }
            accounts.findByEmail(Account.normalize(email)).ifPresentOrElse(existing -> {
                if (!existing.isAdmin()) throw new IllegalStateException("ADMIN_EMAIL уже занят клиентом");
            }, () -> create(input, Account.Role.ADMIN));
        };
    }
}
