package Hotel.controller.guest;

import Hotel.domain.guest.GuestSummary;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class GuestListControllerTest {
    @TempDir Path directory;

    @Test
    void deliversTheGuestListOnTheEventThread() throws Exception {
        var view = new RecordingView();
        var controller = controller(database(), view);
        SwingUtilities.invokeAndWait(controller::load);
        view.finished.get(10, TimeUnit.SECONDS);
        assertEquals(List.of("001", "002"), view.rows.stream().map(GuestSummary::documentNumber).toList());
        assertEquals(List.of(true, false), view.loadingStates);
        assertTrue(view.onEventThread);
        assertFalse(view.failed);
    }

    @Test
    void anEmptyDatabaseIsNotAnError() throws Exception {
        var connections = database();
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM customer");
        }
        var view = new RecordingView();
        var controller = controller(connections, view);
        SwingUtilities.invokeAndWait(controller::load);
        view.finished.get(10, TimeUnit.SECONDS);
        assertTrue(view.rows.isEmpty());
        assertFalse(view.failed);
        assertEquals(List.of(true, false), view.loadingStates);
    }

    @Test
    void reportsAnErrorAndAllowsRefreshAfterTheDatabaseIsFixed() throws Exception {
        var connections = new SqliteConnectionFactory(directory.resolve("missing-table.db"));
        var view = new RecordingView();
        var controller = controller(connections, view);
        SwingUtilities.invokeAndWait(controller::load);
        view.finished.get(10, TimeUnit.SECONDS);
        assertTrue(view.failed);
        assertTrue(view.onEventThread);
        assertEquals(List.of(true, false), view.loadingStates);

        createGuests(connections);
        SwingUtilities.invokeAndWait(() -> {
            view.failed = false;
            view.finished = new CompletableFuture<>();
            controller.load();
        });
        view.finished.get(10, TimeUnit.SECONDS);
        assertFalse(view.failed);
        assertEquals(2, view.rows.size());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void slowLoadingKeepsTheScreenResponsiveAndIgnoresDuplicateRequests(boolean closed) throws Exception {
        var blocked = new BlockingDatabase(database());
        var view = new RecordingView();
        var controller = controller(blocked, view);
        try {
            SwingUtilities.invokeAndWait(() -> {
                controller.load();
                controller.load();
            });
            assertTrue(blocked.started.await(10, TimeUnit.SECONDS));
            assertEquals(1, blocked.opens.get());
            SwingUtilities.invokeAndWait(() -> view.displayable = !closed);
            blocked.release.countDown();
            if (closed) {
                view.checked.get(10, TimeUnit.SECONDS);
                SwingUtilities.invokeAndWait(() -> {});
                assertTrue(view.rows.isEmpty());
                assertEquals(List.of(true), view.loadingStates);
            } else {
                view.finished.get(10, TimeUnit.SECONDS);
                assertEquals(2, view.rows.size());
                assertEquals(List.of(true, false), view.loadingStates);
            }
            assertFalse(view.failed);
            assertTrue(view.onEventThread);
            assertEquals(1, blocked.opens.get());
        } finally {
            blocked.release.countDown();
        }
    }

    private GuestListController controller(ConnectionFactory connections, RecordingView view) {
        return new GuestListController(new StayService(connections, new JdbcGuestRepository(), new JdbcRoomRepository()), view);
    }

    private ConnectionFactory database() throws SQLException {
        var connections = new SqliteConnectionFactory(directory.resolve("guests.db"));
        createGuests(connections);
        return connections;
    }

    private void createGuests(ConnectionFactory connections) throws SQLException {
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE customer (document TEXT, number TEXT, name TEXT, gender TEXT,
                        country TEXT, room TEXT, checkintime TEXT, deposit TEXT)
                    """);
            statement.executeUpdate("INSERT INTO customer (number,name,room) VALUES ('001','Aya','010'), ('002','Sam','011')");
        }
    }

    private static final class BlockingDatabase implements ConnectionFactory {
        final CountDownLatch started = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger opens = new AtomicInteger();
        private final ConnectionFactory connections;

        BlockingDatabase(ConnectionFactory connections) {
            this.connections = connections;
        }

        public Connection open() throws SQLException {
            opens.incrementAndGet();
            started.countDown();
            try {
                if (!release.await(10, TimeUnit.SECONDS)) {
                    throw new SQLException("Loading was not released by the test.");
                }
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                throw new SQLException(failure);
            }
            return connections.open();
        }
    }

    private static final class RecordingView implements GuestListController.View {
        CompletableFuture<Void> finished = new CompletableFuture<>();
        final CompletableFuture<Void> checked = new CompletableFuture<>();
        final List<Boolean> loadingStates = new ArrayList<>();
        List<GuestSummary> rows = List.of();
        boolean displayable = true;
        boolean failed;
        boolean onEventThread = true;

        public boolean isDisplayable() {
            onEventThread &= SwingUtilities.isEventDispatchThread();
            checked.complete(null);
            return displayable;
        }

        public void setLoading(boolean loading) {
            onEventThread &= SwingUtilities.isEventDispatchThread();
            loadingStates.add(loading);
            if (!loading) {
                finished.complete(null);
            }
        }

        public void showGuests(List<GuestSummary> guests) {
            onEventThread &= SwingUtilities.isEventDispatchThread();
            rows = guests;
        }

        public void showLoadFailure() {
            onEventThread &= SwingUtilities.isEventDispatchThread();
            failed = true;
        }
    }
}
