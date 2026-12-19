package floopy.dev.cybercore.service;

import floopy.dev.cybercore.dao.Registration;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.repository.AccountRepository;
import floopy.dev.cybercore.exception.ClubException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;

    public AccountService(AccountRepository accounts, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.encoder = encoder;
    }

    public void register(Registration input) {
        create(input, Account.Role.CUSTOMER);
    }

    private void create(Registration input, Account.Role role) {
        accounts.saveAndFlush(new Account(input.email(), input.name(), encoder.encode(input.password()), role));
    }

    public Account find(String email) {
        return accounts.findByEmail(Account.normalize(email))
                .orElseThrow(() -> new ClubException("Аккаунт не найден."));
    }

    public void bootstrapAdmin(Registration input) {
        accounts.findByEmail(Account.normalize(input.email())).ifPresentOrElse(existing -> {
            if (!existing.isAdmin()) throw new IllegalStateException("ADMIN_EMAIL уже занят клиентом");
        }, () -> create(input, Account.Role.ADMIN));
    }
}
