package Hotel.service.room;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.StayUpdate;
import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class RoomServiceIntegrationTest {
    @TempDir Path directory;
    private ConnectionFactory connections;
    private RoomService rooms;
    private StayService stays;

    @BeforeEach
    void createIsolatedLegacyDatabase() throws SQLException {
        connections = new SqliteConnectionFactory(directory.resolve("room-status.db"));
        rooms = new RoomService(connections, new JdbcRoomRepository());
        stays = new StayService(connections, new JdbcGuestRepository(), new JdbcRoomRepository());
        execute("""
                CREATE TABLE room (roomno TEXT, availability TEXT, price TEXT,
                    clean_status TEXT, bed_type TEXT)
                """);
        execute("""
                CREATE TABLE customer (document TEXT, number TEXT, name TEXT, gender TEXT,
                    country TEXT, room TEXT, checkintime TEXT, deposit TEXT)
                """);
        execute("INSERT INTO room VALUES ('001','Available','100.50','Cleaned','Single Bed')");
        execute("INSERT INTO room VALUES ('002','Available','200','Dirty','Double Bed')");
    }

    @Test
    void listsVacantAndOccupiedRoomsWithoutBlankOrDuplicateNumbers() throws SQLException {
        stays.checkIn(guest("DOC-1", "001"));
        execute("INSERT INTO room (roomno) VALUES (NULL), (''), (' '), (?), ('duplicate'), ('duplicate')", "\t");
        assertEquals(List.of("001", "002"), rooms.roomNumbers());
    }

    @Test
    void listsAnEmptyDatabase() throws SQLException {
        execute("DELETE FROM room");
        assertTrue(rooms.roomNumbers().isEmpty());
    }

    @Test
    void changesCleaningStatusWithoutChangingTheRoomPriceOrGuestData() throws SQLException {
        stays.checkIn(guest("DOC-1", "001"));
        var stay = stays.editDetails("DOC-1");
        rooms.updateStatus(change(rooms.status("001"), "Dirty"));
        assertEquals(new RoomStatusSnapshot("001", "Occupied", "Dirty"), rooms.status("001"));
        assertEquals(stay, stays.editDetails("DOC-1"));
        assertEquals("Single Bed", scalar("SELECT bed_type FROM room WHERE roomno='001'"));
        assertEquals("Dirty", rooms.status("002").cleaningStatus());
    }

    @Test
    void canCleanAVacantRoomAndRepeatAnUnchangedSave() throws SQLException {
        rooms.updateStatus(change(rooms.status("002"), "Cleaned"));
        var saved = rooms.status("002");
        rooms.updateStatus(change(saved, "Cleaned"));
        assertEquals(new RoomStatusSnapshot("002", "Available", "Cleaned"), rooms.status("002"));
    }

    @Test
    void refusesToMakeAGuestsRoomAvailable() throws SQLException {
        stays.checkIn(guest("DOC-1", "001"));
        var original = rooms.status("001");
        assertThrows(IllegalStateException.class,
                () -> rooms.updateStatus(new RoomStatusUpdate(original, "Available", "Dirty")));
        assertEquals(original, rooms.status("001"));
        assertEquals("001", stays.stayDetails("DOC-1").roomNumber());
    }

    @Test
    void refusesToMarkAnEmptyRoomOccupied() throws SQLException {
        var original = rooms.status("001");
        assertThrows(IllegalStateException.class,
                () -> rooms.updateStatus(new RoomStatusUpdate(original, "Occupied", "Dirty")));
        assertEquals(original, rooms.status("001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "UPDATE room SET availability='Occupied' WHERE roomno='001'",
            "UPDATE room SET availability='unknown' WHERE roomno='001'",
            "UPDATE room SET availability=NULL WHERE roomno='001'"
    })
    void refusesToRepairAvailabilityThroughACleaningUpdate(String corruption) throws SQLException {
        execute(corruption);
        var original = rooms.status("001");
        assertThrows(IllegalStateException.class,
                () -> rooms.updateStatus(new RoomStatusUpdate(original, "Available", "Dirty")));
        assertEquals(original, rooms.status("001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "UPDATE room SET availability='Occupied' WHERE roomno='001'",
            "INSERT INTO customer (number,room) VALUES ('DOC-1','001')"
    })
    void canChangeCleaningWithoutRepairingLegacyGuestAssignments(String corruption) throws SQLException {
        execute(corruption);
        var original = rooms.status("001");
        String guests = scalar("SELECT group_concat(number || ':' || room) FROM customer");
        rooms.updateStatus(change(original, "Dirty"));
        assertEquals(new RoomStatusSnapshot("001", original.availability(), "Dirty"), rooms.status("001"));
        assertEquals(guests, scalar("SELECT group_concat(number || ':' || room) FROM customer"));
    }

    @Test
    void cleaningDoesNotChangeMultipleLegacyOccupants() throws SQLException {
        stays.checkIn(guest("DOC-1", "001"));
        execute("INSERT INTO customer (number,room) VALUES ('OTHER','001')");
        var original = rooms.status("001");
        String guests = scalar("SELECT group_concat(number || ':' || room) FROM customer");
        rooms.updateStatus(change(original, "Dirty"));
        assertEquals(new RoomStatusSnapshot("001", "Occupied", "Dirty"), rooms.status("001"));
        assertEquals(guests, scalar("SELECT group_concat(number || ':' || room) FROM customer"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "UPDATE room SET clean_status='Dirty' WHERE roomno='001'",
            "UPDATE room SET clean_status=NULL WHERE roomno='001'",
            "UPDATE room SET availability='Occupied' WHERE roomno='001'",
            "DELETE FROM room WHERE roomno='001'",
            "INSERT INTO room SELECT * FROM room WHERE roomno='001'"
    })
    void rejectsStaleDeletedAndDuplicatedRoomsWithoutWriting(String edit) throws SQLException {
        var original = rooms.status("001");
        execute(edit);
        String before = scalar("SELECT group_concat(COALESCE(availability,'NULL') || ':' || COALESCE(clean_status,'NULL')) FROM room");
        assertThrows(IllegalStateException.class, () -> rooms.updateStatus(change(original, "Dirty")));
        assertEquals(before, scalar("SELECT group_concat(COALESCE(availability,'NULL') || ':' || COALESCE(clean_status,'NULL')) FROM room"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DELETE FROM room WHERE roomno='001'", "INSERT INTO room SELECT * FROM room WHERE roomno='001'"})
    void loadingRejectsMissingOrDuplicateRooms(String edit) throws SQLException {
        execute(edit);
        assertThrows(IllegalStateException.class, () -> rooms.status("001"));
    }

    @Test
    void canCorrectANullLegacyCleaningStatus() throws SQLException {
        execute("UPDATE room SET clean_status=NULL WHERE roomno='001'");
        var original = rooms.status("001");
        assertNull(original.cleaningStatus());
        rooms.updateStatus(change(original, "Cleaned"));
        assertEquals("Cleaned", rooms.status("001").cleaningStatus());
    }

    @Test
    void treatsQuotedAndPaddedIdentifiersAsLiteralData() throws SQLException {
        String number = " 00'3 OR '1'='1 ";
        execute("INSERT INTO room VALUES (?, 'Available', '1', 'Dirty', 'Suite')", number);
        assertTrue(rooms.roomNumbers().contains(number));
        rooms.updateStatus(change(rooms.status(number), "Cleaned"));
        assertEquals(new RoomStatusSnapshot(number, "Available", "Cleaned"), rooms.status(number));
        assertEquals("Dirty", rooms.status("002").cleaningStatus());
    }

    @Test
    void aCheckInAfterLoadingRequiresAReload() throws SQLException {
        var original = rooms.status("001");
        stays.checkIn(guest("DOC-1", "001"));
        assertThrows(IllegalStateException.class, () -> rooms.updateStatus(change(original, "Dirty")));
        assertEquals(new RoomStatusSnapshot("001", "Occupied", "Cleaned"), rooms.status("001"));
    }

    @Test
    void aCheckoutAfterLoadingRequiresAReload() throws SQLException {
        stays.checkIn(guest("DOC-1", "001"));
        var original = rooms.status("001");
        stays.checkOut("DOC-1");
        assertThrows(IllegalStateException.class, () -> rooms.updateStatus(change(original, "Dirty")));
        assertEquals(new RoomStatusSnapshot("001", "Available", "Cleaned"), rooms.status("001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABORT", "IGNORE"})
    void reportsRejectedWritesWithoutPartialChanges(String action) throws SQLException {
        var original = rooms.status("001");
        String rejection = action.equals("IGNORE") ? "RAISE(IGNORE)" : "RAISE(ABORT, 'rejected')";
        execute("CREATE TRIGGER reject_status BEFORE UPDATE ON room BEGIN SELECT " + rejection + "; END");
        Class<? extends Exception> expected = action.equals("ABORT") ? SQLException.class : IllegalStateException.class;
        assertThrows(expected, () -> rooms.updateStatus(change(original, "Dirty")));
        assertEquals(original, rooms.status("001"));
    }

    @Test
    void aCommitFailureRollsBackTheCleaningChange() throws SQLException {
        var original = rooms.status("001");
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
        assertSame(failure, assertThrows(SQLException.class, () -> service.updateStatus(change(original, "Dirty"))));
        assertEquals(original, rooms.status("001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"checkin", "checkout", "move"})
    void concurrentStayOperationsKeepAvailabilityConsistent(String operation) throws Exception {
        if (!operation.equals("checkin")) {
            stays.checkIn(guest("DOC-1", "001"));
        }
        var status = rooms.status("001");
        var executor = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try {
            var cleaning = executor.submit(() -> {
                ready.countDown();
                assertTrue(start.await(10, TimeUnit.SECONDS));
                try {
                    rooms.updateStatus(change(status, "Dirty"));
                } catch (IllegalStateException expectedConflict) {
                    // The room changed while we were editing it.
                }
                return null;
            });
            var stay = executor.submit(() -> {
                ready.countDown();
                assertTrue(start.await(10, TimeUnit.SECONDS));
                switch (operation) {
                    case "checkin" -> stays.checkIn(guest("DOC-1", "001"));
                    case "checkout" -> stays.checkOut("DOC-1");
                    case "move" -> stays.updateStay(new StayUpdate(stays.editDetails("DOC-1").stay(),
                            "002", "Guest", "today", BigDecimal.ZERO));
                    default -> throw new AssertionError(operation);
                }
                return null;
            });
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            cleaning.get(15, TimeUnit.SECONDS);
            stay.get(15, TimeUnit.SECONDS);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
        assertEquals(operation.equals("checkin") ? "Occupied" : "Available", rooms.status("001").availability());
        assertEquals(operation.equals("move") ? "Occupied" : "Available", rooms.status("002").availability());
        assertEquals(operation.equals("checkout") ? "0" : "1", scalar("SELECT COUNT(*) FROM customer"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void missingInputsDoNotOpenAConnection(String number) {
        var service = new RoomService(() -> { throw new AssertionError("Unexpected connection"); }, new JdbcRoomRepository());
        assertThrows(IllegalArgumentException.class, () -> service.status(number));
        assertThrows(IllegalArgumentException.class, () -> service.updateStatus(null));
    }

    private RoomStatusUpdate change(RoomStatusSnapshot original, String cleaning) {
        return new RoomStatusUpdate(original, original.availability(), cleaning);
    }

    private Guest guest(String document, String room) {
        return new Guest("Passport", document, "Guest", "Female", "Morocco", room, "today", BigDecimal.ZERO);
    }

    private void execute(String sql, String... arguments) throws SQLException {
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < arguments.length; index++) {
                statement.setString(index + 1, arguments[index]);
            }
            statement.execute();
        }
    }

    private String scalar(String sql) throws SQLException {
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql);
             var result = statement.executeQuery()) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }
}
