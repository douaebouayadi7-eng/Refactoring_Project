package Hotel.controller.room;

import Hotel.domain.room.RoomSummary;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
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

class RoomSearchControllerTest {
    @TempDir Path directory;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void deliversTheRequestedResultsOnTheEventThread(boolean filtered) throws Exception {
        var connections = database();
        var view = new RecordingView();
        var controller = controller(connections, view);
        SwingUtilities.invokeAndWait(() -> controller.search(filtered ? "Suite" : null, filtered));
        view.finished.get(10, TimeUnit.SECONDS);
        assertEquals(filtered ? List.of("001") : List.of("001", "002"),
                view.rows.stream().map(RoomSummary::roomNumber).toList());
        assertEquals(List.of(true, false), view.loadingStates);
        assertTrue(view.onEventThread);
        assertFalse(view.failed);
    }

    @Test
    void reportsAnEmptySearchWithoutAnError() throws Exception {
        var view = new RecordingView();
        var controller = controller(database(), view);
        SwingUtilities.invokeAndWait(() -> controller.search("Double Bed", false));
        view.finished.get(10, TimeUnit.SECONDS);
        assertTrue(view.rows.isEmpty());
        assertFalse(view.failed);
        assertEquals(List.of(true, false), view.loadingStates);
    }

    @Test
    void reportsDatabaseErrorsAndAllowsAnotherSearch() throws Exception {
        var connections = new SqliteConnectionFactory(directory.resolve("missing-table.db"));
        var view = new RecordingView();
        var controller = controller(connections, view);
        SwingUtilities.invokeAndWait(() -> controller.search(null, false));
        view.finished.get(10, TimeUnit.SECONDS);
        assertTrue(view.failed);
        assertTrue(view.onEventThread);
        assertEquals(List.of(true, false), view.loadingStates);

        createRooms(connections);
        SwingUtilities.invokeAndWait(() -> {
            view.failed = false;
            view.finished = new CompletableFuture<>();
            controller.search("Suite", true);
        });
        view.finished.get(10, TimeUnit.SECONDS);
        assertFalse(view.failed);
        assertEquals(List.of("001"), view.rows.stream().map(RoomSummary::roomNumber).toList());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aSlowSearchDoesNotBlockTheScreenOrStartDuplicateRequests(boolean closed) throws Exception {
        var connections = database();
        var blocked = new BlockingDatabase(connections);
        var view = new RecordingView();
        var controller = controller(blocked, view);
        try {
            SwingUtilities.invokeAndWait(() -> {
                controller.search(null, false);
                controller.search("Suite", true);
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

    private RoomSearchController controller(ConnectionFactory connections, RecordingView view) {
        return new RoomSearchController(new RoomService(connections, new JdbcRoomRepository()), view);
    }

    private ConnectionFactory database() throws SQLException {
        var connections = new SqliteConnectionFactory(directory.resolve("rooms.db"));
        createRooms(connections);
        return connections;
    }

    private void createRooms(ConnectionFactory connections) throws SQLException {
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE room (roomno TEXT, availability TEXT, price TEXT, clean_status TEXT, bed_type TEXT)");
            statement.executeUpdate("""
                    INSERT INTO room VALUES ('001','Available','100.50','Dirty','Suite'),
                                            ('002','Occupied','200','Cleaned','Single Bed')
                    """);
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
                    throw new SQLException("Search was not released by the test.");
                }
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                throw new SQLException(failure);
            }
            return connections.open();
        }
    }

    private static final class RecordingView implements RoomSearchController.View {
        CompletableFuture<Void> finished = new CompletableFuture<>();
        final CompletableFuture<Void> checked = new CompletableFuture<>();
        final List<Boolean> loadingStates = new ArrayList<>();
        List<RoomSummary> rows = List.of();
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

        public void showRooms(List<RoomSummary> rooms) {
            onEventThread &= SwingUtilities.isEventDispatchThread();
            rows = rooms;
        }

        public void showLoadFailure() {
            onEventThread &= SwingUtilities.isEventDispatchThread();
            failed = true;
        }
    }
}
