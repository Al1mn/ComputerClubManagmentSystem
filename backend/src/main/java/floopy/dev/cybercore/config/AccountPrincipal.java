package floopy.dev.cybercore.config;

import floopy.dev.cybercore.model.Account;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import java.util.List;

public class AccountPrincipal extends User {
    private final long accountId;

    public AccountPrincipal(Account account) {
        super(account.getEmail(), account.getPasswordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name())));
        accountId = account.getId();
    }

    public long accountId() { return accountId; }
}
