package Hotel.service.staff;

import Hotel.auth.AuthService;
import Hotel.auth.AuthService.AdminSession;
import Hotel.domain.staff.EmployeeDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcEmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeServiceTest {
    @TempDir
    Path directory;

    private SqliteConnectionFactory connections;
    private EmployeeService employees;
    private AdminSession session;

    @BeforeEach
    void setUp() throws Exception {
        connections = new SqliteConnectionFactory(directory.resolve("staff.db"));
        try (var connection = connections.open();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE employee (name TEXT, age TEXT, gender TEXT, job TEXT,
                                           salary TEXT, phone TEXT, email TEXT, aadhar_card TEXT)
                    """);
        }
        employees = new EmployeeService(new JdbcEmployeeRepository(connections));
        session = new AuthService((type, username, password) -> true)
                .signInAdmin("test-admin", "test-password").orElseThrow();
    }

    @Test
    void savesValidEmployeeWithOptionalFieldsAndPreservesIdentifiers() throws Exception {
        employees.add(session, details("  Sam O'Neil  ", "25", "3500.50", "0612-345678", ""));
        try (var connection = connections.open();
             var statement = connection.createStatement();
             var row = statement.executeQuery("SELECT * FROM employee")) {
            assertTrue(row.next());
            assertEquals("Sam O'Neil", row.getString("name"));
            assertEquals("25", row.getString("age"));
            assertEquals("3500.50", row.getString("salary"));
            assertEquals("0612-345678", row.getString("phone"));
            assertEquals("000123", row.getString("aadhar_card"));
            assertEquals("", row.getString("email"));
            assertEquals("Front Desk", row.getString("job"));
            assertFalse(row.next());
        }
    }

    @ParameterizedTest
    @CsvSource({
            "'', 25, 3500, 0612345678, sam@example.com, Name",
            "Sam, 0, 3500, 0612345678, sam@example.com, Age",
            "Sam, 25.5, 3500, 0612345678, sam@example.com, Age",
            "Sam, 25, -1, 0612345678, sam@example.com, Salary",
            "Sam, 25, 0.00, 0612345678, sam@example.com, Salary",
            "Sam, 25, 3500, abc, sam@example.com, Phone",
            "Sam, 25, 3500, 0612345678, sam.example.com, email"
    })
    void rejectsInvalidInputWithoutSaving(String name, String age, String salary,
                                         String phone, String email, String field) throws Exception {
        var error = assertThrows(IllegalArgumentException.class,
                () -> employees.add(session, details(name, age, salary, phone, email)));
        assertTrue(error.getMessage().contains(field));
        assertNoEmployees();
    }

    @Test
    void refusesToSaveWithoutAnActiveAdminSession() throws Exception {
        var employee = details("Sam", "25", "3500", "0612345678", "sam@example.com");
        assertThrows(SecurityException.class, () -> employees.add(null, employee));
        session.end();
        assertThrows(SecurityException.class, () -> employees.add(session, employee));
        assertNoEmployees();
    }

    private void assertNoEmployees() throws Exception {
        try (var connection = connections.open();
             var statement = connection.createStatement();
             var row = statement.executeQuery("SELECT COUNT(*) FROM employee")) {
            assertTrue(row.next());
            assertEquals(0, row.getInt(1));
        }
    }

    private static EmployeeDetails details(String name, String age, String salary,
                                           String phone, String email) {
        return new EmployeeDetails(name, age, null, "Front Desk", salary, phone, email, "000123");
    }
}
