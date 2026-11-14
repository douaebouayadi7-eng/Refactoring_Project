package Hotel.auth;

import java.sql.SQLException;
import java.util.Objects;

public final class AuthService {
    private final AuthRepository accounts;

    public AuthService(AuthRepository accounts) {
        this.accounts = Objects.requireNonNull(accounts);
    }

    public boolean authenticate(AccountType accountType, String username, String password) throws SQLException {
        Objects.requireNonNull(accountType);
        return username != null && !username.isBlank()
                && password != null && !password.isBlank()
                && accounts.matches(accountType, username, password);
    }
}
