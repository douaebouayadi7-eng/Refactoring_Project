package Hotel.controller.staff;

import Hotel.domain.staff.EmployeeDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcEmployeeRepository;
import Hotel.service.staff.EmployeeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeListControllerTest {
    @TempDir Path directory;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void deliversTheRequestedListToTheView(boolean managersOnly) throws Exception {
        var connections = new SqliteConnectionFactory(directory.resolve("staff.db"));
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE employee (name TEXT, age TEXT, gender TEXT, job TEXT,
                        salary TEXT, phone TEXT, email TEXT, aadhar_card TEXT)
                    """);
            statement.executeUpdate("""
                    INSERT INTO employee (name, job) VALUES ('Aya', 'Front Desk'), ('Sam', 'Manager')
                    """);
        }

        var view = load(connections, managersOnly);
        var names = view.rows.stream().map(EmployeeDetails::name).toList();
        assertEquals(managersOnly ? List.of("Sam") : List.of("Aya", "Sam"), names);
        assertTrue(view.onEventThread);
        assertFalse(view.failed);
    }

    @Test
    void reportsADatabaseFailureToTheView() throws Exception {
        var connections = new SqliteConnectionFactory(directory.resolve("missing-table.db"));
        var view = load(connections, false);
        assertTrue(view.failed);
        assertTrue(view.onEventThread);
    }

    private RecordingView load(SqliteConnectionFactory connections, boolean managersOnly) throws Exception {
        var view = new RecordingView();
        var service = new EmployeeService(new JdbcEmployeeRepository(connections));
        var controller = new EmployeeListController(service, view);
        SwingUtilities.invokeAndWait(() -> controller.load(managersOnly));
        view.finished.get(10, TimeUnit.SECONDS);
        return view;
    }

    private static final class RecordingView implements EmployeeListController.View {
        final CompletableFuture<Void> finished = new CompletableFuture<>();
        List<EmployeeDetails> rows = List.of();
        boolean failed;
        boolean onEventThread;

        public boolean isDisplayable() {
            return true;
        }

        public void showEmployees(List<EmployeeDetails> employees) {
            rows = employees;
            finish();
        }

        public void showLoadFailure() {
            failed = true;
            finish();
        }

        private void finish() {
            onEventThread = SwingUtilities.isEventDispatchThread();
            finished.complete(null);
        }
    }
}
