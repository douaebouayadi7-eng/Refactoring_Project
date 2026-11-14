package Hotel.auth;

import Hotel.infrastructure.db.SqliteConnectionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {
    @TempDir
    Path directory;

    private AuthService auth;

    @Test
    void onlyValidAdminCredentialsCreateAnActiveSession() throws Exception {
        assertTrue(auth.signInAdmin("staff", "staff-pass").isEmpty());
        assertTrue(auth.signInAdmin("admin", "incorrect").isEmpty());
        var session = auth.signInAdmin("admin", "admin-pass").orElseThrow();
        assertSame(session, AuthService.AdminSession.requireActive(session));
        assertThrows(SecurityException.class, () -> AuthService.AdminSession.requireActive(null));

        session.end();
        assertFalse(AuthService.AdminSession.isActive(session));
        assertThrows(SecurityException.class, () -> AuthService.AdminSession.requireActive(session));
    }

    @BeforeEach
    void createAccounts() throws Exception {
        var factory = new SqliteConnectionFactory(directory.resolve("accounts.db"));
        try (var connection = factory.open();
             var statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE login (username TEXT, password TEXT)");
            statement.executeUpdate("CREATE TABLE admin (username TEXT, password TEXT)");
            statement.executeUpdate("INSERT INTO login VALUES ('staff', 'staff-pass')");
            statement.executeUpdate("INSERT INTO admin VALUES ('admin', 'admin-pass')");
        }
        auth = new AuthService(new JdbcAuthRepository(factory));
    }

    @Test
    void acceptsEachAccountInItsOwnSignInFlow() throws Exception {
        assertTrue(auth.authenticate(AccountType.STAFF, "staff", "staff-pass"));
        assertTrue(auth.authenticate(AccountType.ADMIN, "admin", "admin-pass"));
    }

    @Test
    void rejectsInvalidCredentialsAndKeepsAccountTypesSeparate() throws Exception {
        assertFalse(auth.authenticate(AccountType.STAFF, "staff", "incorrect"));
        assertFalse(auth.authenticate(AccountType.STAFF, " ", "staff-pass"));
        assertFalse(auth.authenticate(AccountType.STAFF, "staff", ""));
        assertFalse(auth.authenticate(AccountType.ADMIN, "staff", "staff-pass"));
        assertFalse(auth.authenticate(AccountType.STAFF, "admin", "admin-pass"));
    }
}
