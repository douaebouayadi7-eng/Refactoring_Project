package Hotel.service.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.GuestSummary;
import Hotel.domain.guest.StayDetails;
import Hotel.domain.guest.StaySnapshot;
import Hotel.domain.guest.StayUpdate;
import Hotel.domain.room.RoomDetails;
import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.domain.room.RoomSummary;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.repository.guest.GuestRepository;
import Hotel.repository.room.RoomRepository;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class StayServiceTest {
    @Test
    void rejectsAnUnavailableRoomWithoutInsertingTheGuest() {
        Connection connection = unusedConnection();
        GuestRepository guests = new GuestRepositoryStub() {
            public boolean existsByDocumentNumber(Connection c, String number) {
                fail("Guest lookup must not run after the room was rejected.");
                return false;
            }
            public void add(Connection c, Guest guest) { fail("Rejected guests must not be inserted."); }
        };
        RoomRepository rooms = new RoomRepositoryStub() {
            public List<String> findAvailableRoomNumbers(Connection c) { return List.of(); }
            public boolean occupyIfAvailable(Connection c, String number) { return false; }
        };
        StayService service = new StayService(() -> connection, guests, rooms);

        assertThrows(IllegalStateException.class, () -> service.checkIn(guest()));
    }

    @Test
    void usesOneConnectionAcrossBothRepositories() throws SQLException {
        Connection expected = unusedConnection();
        GuestRepository guests = new GuestRepositoryStub() {
            public boolean existsByDocumentNumber(Connection c, String number) {
                assertSame(expected, c);
                return false;
            }
            public void add(Connection c, Guest guest) { assertSame(expected, c); }
        };
        RoomRepository rooms = new RoomRepositoryStub() {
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
        GuestRepository guests = new GuestRepositoryStub() {
            public boolean existsByDocumentNumber(Connection c, String number) { return false; }
            public void add(Connection c, Guest guest) throws SQLException {
                if (!failOnCommit) {
                    throw original;
                }
            }
        };
        RoomRepository rooms = new RoomRepositoryStub() {
            public List<String> findAvailableRoomNumbers(Connection c) { return List.of(); }
            public boolean occupyIfAvailable(Connection c, String number) { return true; }
        };

        SQLException actual = assertThrows(SQLException.class,
                () -> new StayService(() -> connection, guests, rooms).checkIn(guest()));
        assertSame(original, actual);
        assertArrayEquals(new Throwable[]{rollbackFailure}, actual.getSuppressed());
    }

    @Test
    void checkoutUsesOneConnectionAndThePersistedRoomThenCommitsAndCloses() throws SQLException {
        List<String> operations = new ArrayList<>();
        Connection expected = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    operations.add(method.getName());
                    if (method.getName().equals("setAutoCommit")) {
                        assertEquals(false, args[0]);
                    }
                    return null;
                });
        GuestRepository guests = new GuestRepositoryStub() {
            public StayDetails removeStay(Connection c, String number) {
                assertSame(expected, c);
                assertEquals("DOC-1", number);
                operations.add("delete");
                return new StayDetails(number, "saved-room", "today");
            }
        };
        RoomRepository rooms = new RoomRepositoryStub() {
            public boolean releaseIfUnoccupied(Connection c, String number) {
                assertSame(expected, c);
                assertEquals("saved-room", number);
                operations.add("release");
                return true;
            }
        };

        new StayService(() -> expected, guests, rooms).checkOut("DOC-1");

        assertEquals(List.of("setAutoCommit", "delete", "release", "commit", "close"), operations);
    }

    @ParameterizedTest
    @ValueSource(strings = {"delete", "release", "commit"})
    void checkoutPreservesTheOriginalFailureWhenRollbackAlsoFails(String stage) {
        SQLException original = new SQLException(stage + " rejected");
        SQLException rollbackFailure = new SQLException("rollback rejected");
        List<String> operations = new ArrayList<>();
        Connection connection = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    operations.add(method.getName());
                    if (method.getName().equals("commit") && stage.equals("commit")) {
                        throw original;
                    }
                    if (method.getName().equals("rollback")) {
                        throw rollbackFailure;
                    }
                    return null;
                });
        GuestRepository guests = new GuestRepositoryStub() {
            public StayDetails removeStay(Connection c, String number) throws SQLException {
                if (stage.equals("delete")) {
                    throw original;
                }
                return new StayDetails(number, "101", "today");
            }
        };
        RoomRepository rooms = new RoomRepositoryStub() {
            public boolean releaseIfUnoccupied(Connection c, String number) throws SQLException {
                if (stage.equals("release")) {
                    throw original;
                }
                return true;
            }
        };

        SQLException actual = assertThrows(SQLException.class,
                () -> new StayService(() -> connection, guests, rooms).checkOut("DOC-1"));

        assertSame(original, actual);
        assertArrayEquals(new Throwable[]{rollbackFailure}, actual.getSuppressed());
        assertEquals("rollback", operations.get(operations.size() - 2));
        assertEquals("close", operations.get(operations.size() - 1));
        assertEquals(stage.equals("commit"), operations.contains("commit"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsMissingCheckoutSelectionsBeforeOpeningAConnection(String number) {
        StayService service = new StayService(() -> {
            throw new AssertionError("Missing selections must not open a connection.");
        }, new GuestRepositoryStub() {}, new RoomRepositoryStub() {});

        assertThrows(IllegalArgumentException.class, () -> service.checkOut(number));
        assertThrows(IllegalArgumentException.class, () -> service.stayDetails(number));
    }

    private static class GuestRepositoryStub implements GuestRepository {
        public List<GuestSummary> findAll(Connection c) { throw new AssertionError(); }
        public boolean existsByDocumentNumber(Connection c, String number) { throw new AssertionError(); }
        public void add(Connection c, Guest guest) throws SQLException { throw new AssertionError(); }
        public List<String> findActiveDocumentNumbers(Connection c) { throw new AssertionError(); }
        public StayDetails findStay(Connection c, String number) { throw new AssertionError(); }
        public StayDetails removeStay(Connection c, String number) throws SQLException { throw new AssertionError(); }
        public StaySnapshot findSnapshot(Connection c, String number) { throw new AssertionError(); }
        public boolean updateIfUnchanged(Connection c, StayUpdate update) { throw new AssertionError(); }
    }

    private static class RoomRepositoryStub implements RoomRepository {
        public List<RoomSummary> findRooms(Connection c, String bedType, boolean availableOnly) { throw new AssertionError(); }
        public boolean addIfAbsent(Connection c, RoomDetails room) { throw new AssertionError(); }
        public List<String> findRoomNumbers(Connection c) { throw new AssertionError(); }
        public RoomStatusSnapshot findStatus(Connection c, String number) { throw new AssertionError(); }
        public boolean updateStatusIfUnchanged(Connection c, RoomStatusUpdate update) { throw new AssertionError(); }
        public List<String> findAvailableRoomNumbers(Connection c) { throw new AssertionError(); }
        public boolean occupyIfAvailable(Connection c, String number) { throw new AssertionError(); }
        public boolean releaseIfUnoccupied(Connection c, String number) throws SQLException { throw new AssertionError(); }
        public boolean isOccupiedByGuest(Connection c, String room, String number) { throw new AssertionError(); }
        public BigDecimal findPrice(Connection c, String number) { throw new AssertionError(); }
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
