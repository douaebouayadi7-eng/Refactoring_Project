package Hotel.infrastructure.db;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SqliteConnectionFactoryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void opensAConnectionToTheRequestedDatabase() throws Exception {
        Path database = temporaryDirectory.resolve("test.db");
        ConnectionFactory factory = new SqliteConnectionFactory(database);

        try (var connection = factory.open();
             var statement = connection.createStatement()) {

            statement.executeUpdate(
                    "CREATE TABLE connection_check (id INTEGER PRIMARY KEY)"
            );
            statement.executeUpdate(
                    "INSERT INTO connection_check (id) VALUES (1)"
            );
        }

        // Reopening the connection checks that the data was persisted.
        try (var connection = factory.open();
             var statement = connection.createStatement();
             var result = statement.executeQuery(
                     "SELECT COUNT(*) FROM connection_check"
             )) {

            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }

    @Test
    void enablesForeignKeyEnforcement() throws Exception {
        ConnectionFactory factory = new SqliteConnectionFactory(
                temporaryDirectory.resolve("foreign-keys.db")
        );

        try (var connection = factory.open();
             var statement = connection.createStatement();
             var result = statement.executeQuery("PRAGMA foreign_keys")) {

            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }
}