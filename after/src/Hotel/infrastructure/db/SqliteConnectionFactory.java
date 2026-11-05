package Hotel.infrastructure.db;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public final class SqliteConnectionFactory implements ConnectionFactory {
    private final Path databasePath;

    public SqliteConnectionFactory(Path databasePath) {
        this.databasePath = Objects.requireNonNull(databasePath)
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + databasePath
        );

        try {
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA busy_timeout = 5000");
                statement.execute("PRAGMA foreign_keys = ON");
            }
            return connection;
        } catch (SQLException exception) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                exception.addSuppressed(closeException);
            }
            throw exception;
        }
    }
}