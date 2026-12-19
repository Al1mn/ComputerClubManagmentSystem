package floopy.dev.cybercore.service;

import floopy.dev.cybercore.config.AccountPrincipal;
import floopy.dev.cybercore.dao.*;
import floopy.dev.cybercore.repository.TopUpRepository;
import java.security.Principal;
import java.time.Clock;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;

import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.repository.AccountRepository;
import floopy.dev.cybercore.exception.ClubException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import static floopy.dev.cybercore.exception.ClubException.require;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final ChatDao chat;
    private final TopUpRepository topUps;
    private final WalletService wallet;
    private final Clock clock;

    public AccountService(AccountRepository accounts, PasswordEncoder encoder, ChatDao chat,
                          TopUpRepository topUps, WalletService wallet, Clock clock) {
        this.chat = chat;
        this.topUps = topUps;
        this.wallet = wallet;
        this.clock = clock;
        this.accounts = accounts;
        this.encoder = encoder;
    }

    public void register(Registration input) {
        create(input, Account.Role.CUSTOMER);
    }

    private void create(Registration input, Account.Role role) {
        accounts.saveAndFlush(new Account(input.email(), input.name(), encoder.encode(input.password()), role));
    }

    public List<AccountView> list() {
        return accounts.findByDeletedAtIsNullOrderByIdDesc().stream().map(AccountView::of).toList();
    }

    @Transactional
    public void removePlayer(long id) {
        var player = accounts.lockById(id).orElseThrow(ClubException::missing);
        require(!player.isAdmin(), "Удалять аккаунты администраторов нельзя.");
        require(!topUps.existsByCustomerIdAndApprovedIsNull(id), "Сначала обработайте заявку на пополнение.");
        var balance = wallet.balance(id);
        require(balance.reserved() == 0, "Сначала закройте брони и сеансы игрока.");
        require(balance.total() == 0, "Удаление возможно только при нулевом балансе.");
        chat.clear(id);
        player.anonymize(clock.instant());
    }

    public Account current(Principal principal) {
        if (principal instanceof Authentication auth && auth.getPrincipal() instanceof AccountPrincipal user) {
            return accounts.findByIdAndDeletedAtIsNull(user.accountId()).orElseThrow(ClubException::missing);
        }
        return find(principal.getName());
    }

    public Account find(String email) {
        return accounts.findByEmailAndDeletedAtIsNull(Account.normalize(email))
                .orElseThrow(() -> new ClubException("Аккаунт не найден."));
    }

    public void bootstrapAdmin(Registration input) {
        accounts.findByEmail(Account.normalize(input.email())).ifPresentOrElse(existing -> {
            if (!existing.isAdmin()) throw new IllegalStateException("ADMIN_EMAIL уже занят клиентом");
        }, () -> create(input, Account.Role.ADMIN));
    }
}
