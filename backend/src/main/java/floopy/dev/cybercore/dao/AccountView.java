package floopy.dev.cybercore.dao;

import floopy.dev.cybercore.model.Account;

public record AccountView(long id, String name, String email, boolean admin) {
    public static AccountView of(Account account) {
        return new AccountView(account.getId(), account.getName(), account.getEmail(), account.isAdmin());
    }
}
