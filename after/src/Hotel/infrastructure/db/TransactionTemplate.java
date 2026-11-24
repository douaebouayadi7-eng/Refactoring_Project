package Hotel.infrastructure.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

// transaction template: keep commit and rollback in one place
public final class TransactionTemplate {
    private final ConnectionFactory connectionFactory;

    public TransactionTemplate(ConnectionFactory connectionFactory) {
        this.connectionFactory= Objects.requireNonNull(connectionFactory);
    }

    public <T> T execute(Work<T> work) throws SQLException {
        Objects.requireNonNull(work);
        try (Connection connection= connectionFactory.open()) {
            connection.setAutoCommit(false);
            try {
                T result= work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException | Error failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    // don't lose the first error
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    // strategy: each operation supplies its database work
    @FunctionalInterface
    public interface Work<T> {
        T execute(Connection connection) throws SQLException;
    }
}
