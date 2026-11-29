package Hotel.repository.staff;

import Hotel.domain.staff.DepartmentDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JdbcDepartmentRepositoryTest {
    @TempDir Path directory;
    private SqliteConnectionFactory connections;
    private JdbcDepartmentRepository departments;

    @BeforeEach
    void setUp() throws Exception {
        connections = new SqliteConnectionFactory(directory.resolve("departments.db"));
        departments = new JdbcDepartmentRepository(connections);
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE department (department TEXT, budget TEXT)");
        }
    }

    @Test
    void returnsAnEmptyListForAnEmptyTable() throws Exception {
        assertTrue(departments.findAll().isEmpty());
    }

    @Test
    void readsDepartmentNamesAndBudgetsAsStored() throws Exception {
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO department (department, budget)
                    VALUES ('Reception', '05000.00'), ('Maintenance', NULL)
                    """);
        }
        var rows = departments.findAll();
        assertEquals(2, rows.size());
        assertTrue(rows.contains(new DepartmentDetails("Reception", "05000.00")));
        assertTrue(rows.contains(new DepartmentDetails("Maintenance", null)));
    }
}
