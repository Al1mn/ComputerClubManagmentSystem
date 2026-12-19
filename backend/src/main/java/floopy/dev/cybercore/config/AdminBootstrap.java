package floopy.dev.cybercore.config;

import floopy.dev.cybercore.dao.Registration;
import floopy.dev.cybercore.service.AccountService;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner createAdmin(@Value("${club.admin.email}") String email,
                                  @Value("${club.admin.password}") String password,
                                  Validator validator, AccountService accounts) {
        return args -> {
            if (email.isBlank() && password.isBlank()) return;
            var input = new Registration("Администратор", email, password);
            if (!validator.validate(input).isEmpty()) {
                throw new IllegalStateException("Проверьте ADMIN_EMAIL и ADMIN_PASSWORD");
            }
            accounts.bootstrapAdmin(input);
        };
    }
}
