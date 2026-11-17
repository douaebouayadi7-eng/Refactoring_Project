package Hotel.auth;

import java.sql.SQLException;

public interface AuthRepository {
    boolean matches(AccountType accountType, String username, String password) throws SQLException;
}
