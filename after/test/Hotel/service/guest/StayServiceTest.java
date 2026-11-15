package Hotel.service.guest;

import Hotel.domain.guest.Guest;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.repository.guest.GuestRepository;
import Hotel.repository.room.RoomRepository;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class StayServiceTest {
    @Test
    void rejectsAnUnavailableRoomWithoutInsertingTheGuest() {
        Connection connection = unusedConnection();
        GuestRepository guests = new GuestRepository() {
            public boolean existsByDocumentNumber(Connection c, String number) {
                fail("Guest lookup must not run after the room was rejected.");
                return false;
            }
            public void add(Connection c, Guest guest) { fail("Rejected guests must not be inserted."); }
        };
        RoomRepository rooms = new RoomRepository() {
            public List<String> findAvailableRoomNumbers(Connection c) { return List.of(); }
            public boolean occupyIfAvailable(Connection c, String number) { return false; }
        };
        StayService service = new StayService(() -> connection, guests, rooms);

        assertThrows(IllegalStateException.class, () -> service.checkIn(guest()));
    }

    @Test
    void usesOneConnectionAcrossBothRepositories() throws SQLException {
        Connection expected = unusedConnection();
        GuestRepository guests = new GuestRepository() {
            public boolean existsByDocumentNumber(Connection c, String number) {
                assertSame(expected, c);
                return false;
            }
            public void add(Connection c, Guest guest) { assertSame(expected, c); }
        };
        RoomRepository rooms = new RoomRepository() {
            public List<String> findAvailableRoomNumbers(Connection c) { return List.of(); }
            public boolean occupyIfAvailable(Connection c, String number) {
                assertSame(expected, c);
                return true;
            }
        };
        ConnectionFactory factory = () -> expected;

        new StayService(factory, guests, rooms).checkIn(guest());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void attemptsRollbackAndPreservesTheOriginalFailure(boolean failOnCommit) {
        SQLException original = new SQLException(failOnCommit ? "commit rejected" : "insert rejected");
        SQLException rollbackFailure = new SQLException("rollback rejected");
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if (method.getName().equals("commit") && failOnCommit) {
                        throw original;
                    }
                    if (method.getName().equals("rollback")) {
                        throw rollbackFailure;
                    }
                    return null;
                });
        GuestRepository guests = new GuestRepository() {
            public boolean existsByDocumentNumber(Connection c, String number) { return false; }
            public void add(Connection c, Guest guest) throws SQLException {
                if (!failOnCommit) {
                    throw original;
                }
            }
        };
        RoomRepository rooms = new RoomRepository() {
            public List<String> findAvailableRoomNumbers(Connection c) { return List.of(); }
            public boolean occupyIfAvailable(Connection c, String number) { return true; }
        };

        SQLException actual = assertThrows(SQLException.class,
                () -> new StayService(() -> connection, guests, rooms).checkIn(guest()));
        assertSame(original, actual);
        assertArrayEquals(new Throwable[]{rollbackFailure}, actual.getSuppressed());
    }

    private Connection unusedConnection() {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setAutoCommit", "commit", "rollback", "close": return null;
                        default: throw new AssertionError("Unexpected JDBC operation: " + method.getName());
                    }
                });
    }

    private Guest guest() {
        return new Guest("Passport", "DOC-1", "Guest", "Female", "Morocco", "101", "today", BigDecimal.ZERO);
    }
}
