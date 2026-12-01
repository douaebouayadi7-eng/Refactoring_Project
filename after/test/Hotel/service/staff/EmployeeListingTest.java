package Hotel.service.staff;

import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcEmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeListingTest {
    @TempDir
    Path directory;

    private SqliteConnectionFactory connections;
    private EmployeeService employees;

    @BeforeEach
    void setUp() throws Exception {
        connections = new SqliteConnectionFactory(
                directory.resolve("employee-list.db")
        );
        employees = new EmployeeService(
                new JdbcEmployeeRepository(connections)
        );

        try (var connection = connections.open();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE employee (
                        name TEXT, age TEXT, gender TEXT, job TEXT,
                        salary TEXT, phone TEXT, email TEXT, aadhar_card TEXT
                    )
                    """);
        }
    }

    @Test
    void returnsAnEmptyListWhenThereAreNoEmployees() throws Exception {
        assertTrue(employees.listEmployees().isEmpty());
    }

    @Test
    void returnsStoredDetailsIncludingMissingOptionalFields() throws Exception {
        try (var connection = connections.open();
             var statement = connection.prepareStatement("""
                     INSERT INTO employee
                         (name, age, gender, job, salary, phone, email, aadhar_card)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                     """)) {
            statement.setString(1, "Sam O'Neil");
            statement.setString(2, "25");
            statement.setString(3, null);
            statement.setString(4, "Front Desk");
            statement.setString(5, "3500.50");
            statement.setString(6, "0612345678");
            statement.setString(7, "");
            statement.setString(8, "000123");
            statement.executeUpdate();
        }

        var results = employees.listEmployees();

        assertEquals(1, results.size());
        var employee = results.get(0);
        assertEquals("Sam O'Neil", employee.name());
        assertEquals("25", employee.age());
        assertNull(employee.gender());
        assertEquals("Front Desk", employee.job());
        assertEquals("3500.50", employee.salary());
        assertEquals("0612345678", employee.phone());
        assertEquals("", employee.email());
        assertEquals("000123", employee.aadhar());
    }
    @Test
    void returnsOnlyEmployeesWhoseJobIsManager() throws Exception {
        try (var connection = connections.open();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                INSERT INTO employee (name, job, phone, aadhar_card)
                VALUES ('Malak', 'Manager', '0612345678', '000123'),
                       ('Douae', 'Front Desk', '0698765432', '000456'),
                       ('Sam', NULL, NULL, '000789')
                """);
        }

        var managers = employees.listManagers();

        assertEquals(1, managers.size());
        assertEquals("Malak", managers.get(0).name());
        assertEquals("Manager", managers.get(0).job());
        assertEquals("0612345678", managers.get(0).phone());
        assertEquals("000123", managers.get(0).aadhar());
    }

    @Test
    void returnsAnEmptyManagerListWhenOnlyOtherJobsExist() throws Exception {
        try (var connection = connections.open();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                INSERT INTO employee (name, job)
                VALUES ('Sam', 'Front Desk')
                """);
        }

        assertTrue(employees.listManagers().isEmpty());
    }
}
