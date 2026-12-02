package Hotel.service.room;

import Hotel.auth.AuthService;
import Hotel.auth.AuthService.AdminSession;
import Hotel.domain.room.RoomDetails;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.repository.room.RoomRepository;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class RoomCreationIntegrationTest {
    @TempDir Path directory;
    private ConnectionFactory connections;
    private RoomService rooms;
    private AdminSession session;

    @BeforeEach
    void createIsolatedLegacyDatabase() throws SQLException {
        connections = new SqliteConnectionFactory(directory.resolve("room-creation.db"));
        rooms = new RoomService(connections, new JdbcRoomRepository());
        session = new AuthService((type, name, password) -> true)
                .signInAdmin("admin", "password").orElseThrow();
        execute("""
                CREATE TABLE room (notes TEXT DEFAULT 'keep', bed_type TEXT, clean_status TEXT,
                    price TEXT, availability TEXT, roomno TEXT)
                """);
        execute("CREATE TABLE customer (number TEXT, room TEXT)");
    }

    @Test
    void savesAValidatedRoomAsAvailableUsingNamedColumns() throws SQLException {
        rooms.add(session, new RoomDetails(" 001 ", new BigDecimal("100.0500"), "Dirty", "Suite"));
        try (var connection = connections.open(); var statement = connection.createStatement();
             var row = statement.executeQuery("SELECT * FROM room")) {
            assertTrue(row.next());
            assertEquals("001", row.getString("roomno"));
            assertEquals("Available", row.getString("availability"));
            assertEquals("100.0500", row.getString("price"));
            assertEquals("Dirty", row.getString("clean_status"));
            assertEquals("Suite", row.getString("bed_type"));
            assertEquals("keep", row.getString("notes"));
            assertFalse(row.next());
        }
        assertTrue(rooms.roomNumbers().contains("001"));
    }

    @Test
    void treatsQuotedNumbersAsLiteralData() throws SQLException {
        rooms.add(session, details("00'1 OR '1'='1"));
        rooms.add(session, details("002"));
        assertEquals("2", scalar("SELECT COUNT(*) FROM room"));
        assertEquals("Available", rooms.status("00'1 OR '1'='1").availability());
        assertEquals("Available", rooms.status("002").availability());
    }

    @Test
    void rejectsAnExistingRoomWithoutChangingItsDetails() throws SQLException {
        rooms.add(session, details("001"));
        assertThrows(IllegalStateException.class,
                () -> rooms.add(session, new RoomDetails(" 001 ", BigDecimal.ONE, "Dirty", "Suite")));
        assertEquals("1", scalar("SELECT COUNT(*) FROM room"));
        assertEquals("100.50", scalar("SELECT price FROM room"));
        assertEquals("Cleaned", scalar("SELECT clean_status FROM room"));
        assertEquals("Single Bed", scalar("SELECT bed_type FROM room"));
    }

    @Test
    void rejectsAlreadyDuplicatedRoomNumbers() throws SQLException {
        execute("INSERT INTO room (roomno) VALUES ('001'), ('001')");
        assertThrows(IllegalStateException.class, () -> rooms.add(session, details("001")));
        assertEquals("2", scalar("SELECT COUNT(*) FROM room"));
    }

    @Test
    void refusesToCreateAnAvailableRoomForAnExistingGuestAssignment() throws SQLException {
        execute("INSERT INTO customer VALUES ('DOC-1', '001')");
        assertThrows(IllegalStateException.class, () -> rooms.add(session, details("001")));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room"));
        assertEquals("001", scalar("SELECT room FROM customer"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void requiresAnActiveAdminBeforeOpeningAConnection(boolean expired) {
        var service = new RoomService(() -> { throw new AssertionError("Unexpected connection"); }, new JdbcRoomRepository());
        if (expired) {
            session.end();
        }
        assertThrows(SecurityException.class, () -> service.add(expired ? session : null, details("001")));
    }

    @Test
    void rejectsMissingDetailsBeforeOpeningAConnection() {
        var service = new RoomService(() -> { throw new AssertionError("Unexpected connection"); }, new JdbcRoomRepository());
        assertThrows(IllegalArgumentException.class, () -> service.add(session, null));
    }

    @Test
    void rejectsASessionThatEndsWhileOpeningTheDatabase() throws SQLException {
        ConnectionFactory endedSession = () -> {
            Connection connection = connections.open();
            session.end();
            return connection;
        };
        var service = new RoomService(endedSession, new JdbcRoomRepository());
        assertThrows(SecurityException.class, () -> service.add(session, details("001")));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room"));
    }

    @Test
    void rollsBackIfTheSessionEndsAfterTheInsert() throws SQLException {
        RoomRepository repository = (RoomRepository) Proxy.newProxyInstance(RoomRepository.class.getClassLoader(),
                new Class<?>[]{RoomRepository.class}, (proxy, method, arguments) -> {
                    assertEquals("addIfAbsent", method.getName());
                    boolean added = new JdbcRoomRepository().addIfAbsent((Connection) arguments[0], (RoomDetails) arguments[1]);
                    session.end();
                    return added;
                });
        var service = new RoomService(connections, repository);
        assertThrows(SecurityException.class, () -> service.add(session, details("001")));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABORT", "IGNORE"})
    void reportsRejectedInsertsWithoutSavingARoom(String action) throws SQLException {
        String rejection = action.equals("IGNORE") ? "RAISE(IGNORE)" : "RAISE(ABORT, 'rejected')";
        execute("CREATE TRIGGER reject_room BEFORE INSERT ON room BEGIN SELECT " + rejection + "; END");
        Class<? extends Exception> expected = action.equals("ABORT") ? SQLException.class : IllegalStateException.class;
        assertThrows(expected, () -> rooms.add(session, details("001")));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room"));
    }

    @Test
    void rollsBackIfTheCommitFails() throws SQLException {
        SQLException failure = new SQLException("commit rejected");
        ConnectionFactory failingCommit = () -> {
            Connection real = connections.open();
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, arguments) -> {
                        if (method.getName().equals("commit")) {
                            throw failure;
                        }
                        try {
                            return method.invoke(real, arguments);
                        } catch (InvocationTargetException exception) {
                            throw exception.getCause();
                        }
                    });
        };
        var service = new RoomService(failingCommit, new JdbcRoomRepository());
        assertSame(failure, assertThrows(SQLException.class, () -> service.add(session, details("001"))));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room"));
    }

    @Test
    void simultaneousRequestsCanOnlyCreateOneRoomWithTheSameNumber() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        java.util.concurrent.Callable<Integer> save = () -> {
            ready.countDown();
            assertTrue(start.await(10, TimeUnit.SECONDS));
            try {
                rooms.add(session, details("001"));
                return 1;
            } catch (IllegalStateException duplicate) {
                return 0;
            }
        };
        try {
            var first = executor.submit(save);
            var second = executor.submit(save);
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            assertEquals(1, first.get(15, TimeUnit.SECONDS) + second.get(15, TimeUnit.SECONDS));
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
        assertEquals("1", scalar("SELECT COUNT(*) FROM room"));
        assertEquals("Available", rooms.status("001").availability());
    }

    private RoomDetails details(String number) {
        return new RoomDetails(number, new BigDecimal("100.50"), "Cleaned", "Single Bed");
    }

    private void execute(String sql) throws SQLException {
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String scalar(String sql) throws SQLException {
        try (var connection = connections.open(); var statement = connection.createStatement();
             var row = statement.executeQuery(sql)) {
            assertTrue(row.next());
            return row.getString(1);
        }
    }
}
