package Hotel.auth;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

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

    public Optional<AdminSession> signInAdmin(String username, String password) throws SQLException {
        return authenticate(AccountType.ADMIN, username, password)
                ? Optional.of(new AdminSession())
                : Optional.empty();
    }

    public static final class AdminSession {
        private volatile boolean active = true;

        private AdminSession() {
        }

        public static boolean isActive(AdminSession session) {
            return session != null && session.active;
        }

        public static AdminSession requireActive(AdminSession session) {
            if (!isActive(session)) {
                throw new SecurityException("An active admin session is required.");
            }
            return session;
        }

        public void end() {
            active = false;
        }
    }
}
