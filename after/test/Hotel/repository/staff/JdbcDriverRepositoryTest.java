package Hotel.repository.staff;

import Hotel.domain.staff.DriverDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcDriverRepositoryTest {
    @TempDir Path directory;
    private JdbcDriverRepository drivers;
    private final DriverDetails available = new DriverDetails("O'Neil", "32", "Male", "0612345678",
            "Example Motors", "D'Lite", "Yes", "Airport");

    @BeforeEach
    void setUp() throws Exception {
        var connections = new SqliteConnectionFactory(directory.resolve("drivers.db"));
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE driver (name TEXT, age TEXT, gender TEXT, phone TEXT,
                            carc TEXT, carn TEXT, avl TEXT, loc TEXT)
                    """);
        }
        drivers = new JdbcDriverRepository(connections);
    }

    @Test
    void savesAndReadsAllEightFields() throws Exception {
        drivers.add(available);
        assertEquals(List.of(available), drivers.findAvailable(null));
    }

    @Test
    void showsOnlyAvailableDriversForAllCarsAndForOneCar() throws Exception {
        var otherCar = new DriverDetails("Aya", "27", "Female", "0002", "Ford", "Fiesta", "Yes", "Hotel");
        var unavailable = new DriverDetails("Sam", "30", "Male", "0003", "Example Motors", "D'Lite", "No", "Hotel");
        drivers.add(available);
        drivers.add(otherCar);
        drivers.add(unavailable);

        var all = drivers.findAvailable(null);
        assertEquals(2, all.size());
        assertTrue(all.containsAll(List.of(available, otherCar)));
        assertEquals(List.of(available), drivers.findAvailable("D'Lite"));
        assertTrue(drivers.findAvailable("Missing").isEmpty());
    }

    @Test
    void anEmptyTableHasNoAvailableDrivers() throws Exception {
        assertTrue(drivers.findAvailable(null).isEmpty());
    }
}
