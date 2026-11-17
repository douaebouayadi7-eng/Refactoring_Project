package Hotel.auth;

import Hotel.infrastructure.db.ConnectionFactory;

import java.sql.SQLException;
import java.util.Objects;

public final class JdbcAuthRepository implements AuthRepository {
    private final ConnectionFactory connections;

    public JdbcAuthRepository(ConnectionFactory connections) {
        this.connections = Objects.requireNonNull(connections);
    }

    @Override
    public boolean matches(AccountType accountType, String username, String password) throws SQLException {
        String sql = switch (accountType) {
            case STAFF -> "SELECT 1 FROM login WHERE username = ? AND password = ? LIMIT 1";
            case ADMIN -> "SELECT 1 FROM admin WHERE username = ? AND password = ? LIMIT 1";
        };

        try (var connection = connections.open();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, password);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        }
    }
}
