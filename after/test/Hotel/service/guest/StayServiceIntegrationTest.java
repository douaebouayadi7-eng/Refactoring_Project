package Hotel.service.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.StayDetails;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class StayServiceIntegrationTest {
    @TempDir Path directory;
    private ConnectionFactory connections;
    private StayService service;

    @BeforeEach
    void createIsolatedLegacySchema() throws SQLException {
        connections = new SqliteConnectionFactory(directory.resolve("hotel-test.db"));
        service = new StayService(connections, new JdbcGuestRepository(), new JdbcRoomRepository());
        execute("""
                CREATE TABLE customer (document TEXT, number TEXT, name TEXT, gender TEXT,
                    country TEXT, room TEXT, checkintime TEXT, deposit TEXT)
                """);
        execute("""
                CREATE TABLE room (roomno TEXT, availability TEXT, price TEXT,
                    clean_status TEXT, bed_type TEXT)
                """);
        execute("INSERT INTO room VALUES ('101','Available','100','Cleaned','Single Bed')");
        execute("INSERT INTO room VALUES ('102','Available','200','Dirty','Double Bed')");
    }

    @Test
    void checkInPersistsTheGuestAndOccupiesExactlyTheirRoom() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));

        assertEquals("1", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("101", scalar("SELECT room FROM customer WHERE number='DOC-1'"));
        assertEquals("12.34", scalar("SELECT deposit FROM customer WHERE number='DOC-1'"));
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability("102"));
    }

    @ParameterizedTest
    @ValueSource(strings = {" 101 ", "101 ", " 101", "\t101\t"})
    void checkInAndCheckoutUseTheExactRoomNumberSelected(String roomNumber) throws SQLException {
        execute("INSERT INTO room VALUES ('" + roomNumber + "','Available','150','Cleaned','Single Bed')");
        String selected = service.availableRoomNumbers().stream()
                .filter(roomNumber::equals)
                .findFirst().orElseThrow();

        service.checkIn(guest("DOC-1", selected));

        assertEquals(roomNumber, service.stayDetails("DOC-1").roomNumber());
        assertEquals("Occupied", availability(roomNumber));
        assertEquals("Available", availability("101"));

        service.checkOut("DOC-1");

        assertEquals("0", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("Available", availability(roomNumber));
        assertEquals("Available", availability("101"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Occupied", "unknown"})
    void rejectsRoomsWhoseStatusIsNotAvailable(String status) throws SQLException {
        execute("UPDATE room SET availability='" + status + "' WHERE roomno='101'");

        assertThrows(IllegalStateException.class, () -> service.checkIn(guest("DOC-1", "101")));
        assertEquals("0", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals(status, availability("101"));
    }

    @Test
    void rejectsAMissingRoom() throws SQLException {
        assertThrows(IllegalStateException.class, () -> service.checkIn(guest("DOC-1", "missing")));
        assertEquals("0", scalar("SELECT COUNT(*) FROM customer"));
    }

    @Test
    void deniesASecondGuestEvenWhenTheScreenHadListedTheRoomAsAvailable() throws SQLException {
        assertTrue(service.availableRoomNumbers().contains("101"));
        service.checkIn(guest("FIRST", "101"));

        assertThrows(IllegalStateException.class, () -> service.checkIn(guest("SECOND", "101")));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer"));
    }

    @Test
    void rejectsADuplicateGuestAndRollsBackTheOtherRoomClaim() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));

        assertThrows(IllegalStateException.class, () -> service.checkIn(guest("DOC-1", "102")));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("Available", availability("102"));
    }

    @Test
    void detectsAnExistingGuestDespiteAStaleAvailableFlag() throws SQLException {
        service.checkIn(guest("FIRST", "101"));
        execute("UPDATE room SET availability='Available' WHERE roomno='101'");

        assertThrows(IllegalStateException.class, () -> service.checkIn(guest("SECOND", "101")));
        assertFalse(service.availableRoomNumbers().contains("101"));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer"));
    }

    @Test
    void excludesDuplicateRoomNumbersAndDoesNotUpdateEitherRow() throws SQLException {
        execute("INSERT INTO room VALUES ('101','Available','100','Cleaned','Single Bed')");

        assertFalse(service.availableRoomNumbers().contains("101"));
        assertThrows(IllegalStateException.class, () -> service.checkIn(guest("DOC-1", "101")));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT RAISE(ABORT, 'fixture rejection')", "SELECT RAISE(IGNORE)"})
    void rollsBackTheRoomIfTheSecondWriteFailsOrInsertsNoGuest(String triggerBody) throws SQLException {
        execute("CREATE TRIGGER reject_guest BEFORE INSERT ON customer BEGIN " + triggerBody + "; END");

        assertThrows(SQLException.class, () -> service.checkIn(guest("DOC-1", "101")));
        assertEquals("Available", availability("101"));
        assertEquals("0", scalar("SELECT COUNT(*) FROM customer"));
    }

    @Test
    void preservesApostrophesInNamesAndDocumentNumbers() throws SQLException {
        Guest quoted = new Guest("Passport", "DOC'001", "O'Neil", "Female", "Côte d'Ivoire",
                "101", "today", BigDecimal.ZERO);

        service.checkIn(quoted);

        assertEquals("O'Neil", scalar("SELECT name FROM customer"));
        assertEquals("DOC'001", scalar("SELECT number FROM customer"));
        assertEquals("Available", availability("102"));
    }

    @Test
    void listsOnlyUnambiguousUnoccupiedRoomsAndRetainsLegacyCleaningSemantics() throws SQLException {
        execute("INSERT INTO room VALUES ('103','Occupied','100','Cleaned','Suite')");
        execute("INSERT INTO room VALUES ('','Available','100','Cleaned','Suite')");

        // The old application allows Available + Dirty. Changing that rule needs agreement.
        assertEquals(List.of("101", "102"), service.availableRoomNumbers());
    }

    @Test
    void concurrentRequestsForOneRoomAcceptOnlyOneGuest() throws Exception {
        assertEquals(1, race(guest("FIRST", "101"), guest("SECOND", "101")));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("Occupied", availability("101"));
    }

    @Test
    void concurrentRequestsForOneDocumentAcceptOnlyOneRoom() throws Exception {
        assertEquals(1, race(guest("SAME", "101"), guest("SAME", "102")));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("1", scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'"));
    }

    @Test
    void checkoutWorksWithoutAPreviousDetailsLookupAndReleasesOnlyTheSavedRoom() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        service.checkIn(guest("DOC-2", "102"));

        service.checkOut("DOC-1");

        assertEquals(List.of("DOC-2"), service.activeDocumentNumbers());
        assertEquals("Available", availability("101"));
        assertEquals("Occupied", availability("102"));
        assertEquals("Dirty", scalar("SELECT clean_status FROM room WHERE roomno='102'"));
    }

    @Test
    void checkoutUsesTheSelectedGuestEvenAfterLookingUpAnotherGuest() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        service.checkIn(guest("DOC-2", "102"));
        assertEquals("101", service.stayDetails("DOC-1").roomNumber());

        service.checkOut("DOC-2");

        assertEquals(List.of("DOC-1"), service.activeDocumentNumbers());
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability("102"));
        assertEquals("Dirty", scalar("SELECT clean_status FROM room WHERE roomno='102'"));
    }

    @Test
    void checkoutRereadsTheAssignmentAfterTheDisplayedDetailsBecomeStale() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        assertEquals("101", service.stayDetails("DOC-1").roomNumber());
        execute("UPDATE customer SET room='102' WHERE number='DOC-1'");
        execute("UPDATE room SET availability='Available' WHERE roomno='101'");
        execute("UPDATE room SET availability='Occupied' WHERE roomno='102'");

        service.checkOut("DOC-1");

        assertEquals("0", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("Available", availability("101"));
        assertEquals("Available", availability("102"));
    }

    @Test
    void rejectsMissingOrAlreadyCheckedOutGuestsWithoutReleasingOtherRooms() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        assertThrows(IllegalStateException.class, () -> service.checkOut("missing"));
        assertEquals("Occupied", availability("101"));
        service.checkOut("DOC-1");
        service.checkIn(guest("DOC-2", "101"));

        assertThrows(IllegalStateException.class, () -> service.checkOut("DOC-1"));
        assertThrows(IllegalStateException.class, () -> service.stayDetails("DOC-1"));
        assertEquals(List.of("DOC-2"), service.activeDocumentNumbers());
        assertEquals("Occupied", availability("101"));
    }

    @Test
    void rejectsDuplicateDocumentsAndRollsBackAllDeletedRows() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        execute("INSERT INTO customer SELECT document,number,name,gender,country,'102',checkintime,deposit FROM customer");
        execute("UPDATE room SET availability='Occupied' WHERE roomno='102'");

        assertEquals(List.of("DOC-1"), service.activeDocumentNumbers());
        assertThrows(IllegalStateException.class, () -> service.stayDetails("DOC-1"));
        assertThrows(IllegalStateException.class, () -> service.checkOut("DOC-1"));
        assertEquals("2", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("Occupied", availability("101"));
        assertEquals("Occupied", availability("102"));
    }

    @Test
    void doesNotReleaseARoomStillAssignedToAnotherGuest() throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        execute("INSERT INTO customer SELECT document,'OTHER',name,gender,country,room,checkintime,deposit FROM customer");

        assertThrows(IllegalStateException.class, () -> service.checkOut("DOC-1"));
        assertEquals("2", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("Occupied", availability("101"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DELETE FROM room WHERE roomno='101'",
            "INSERT INTO room SELECT * FROM room WHERE roomno='101'",
            "UPDATE room SET availability='Available' WHERE roomno='101'",
            "UPDATE room SET availability='unknown' WHERE roomno='101'",
            "UPDATE customer SET room=NULL",
            "UPDATE customer SET room=' '"
    })
    void inconsistentAssignmentsRollBackTheGuestDeletion(String corruption) throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        execute(corruption);
        String previousRooms = scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'");

        assertThrows(IllegalStateException.class, () -> service.checkOut("DOC-1"));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer WHERE number='DOC-1'"));
        assertEquals(previousRooms, scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT RAISE(ABORT, 'fixture rejection')", "SELECT RAISE(IGNORE)"})
    void failedRoomReleasesRollBackTheGuestDeletion(String triggerBody) throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        execute("CREATE TRIGGER reject_release BEFORE UPDATE ON room BEGIN " + triggerBody + "; END");

        Class<? extends Exception> expected = triggerBody.contains("ABORT")
                ? SQLException.class : IllegalStateException.class;
        assertThrows(expected, () -> service.checkOut("DOC-1"));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer WHERE number='DOC-1'"));
        assertEquals("Occupied", availability("101"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELECT RAISE(ABORT, 'fixture rejection')", "SELECT RAISE(IGNORE)"})
    void failedGuestDeletionsDoNotReleaseTheRoom(String triggerBody) throws SQLException {
        service.checkIn(guest("DOC-1", "101"));
        execute("CREATE TRIGGER reject_checkout BEFORE DELETE ON customer BEGIN " + triggerBody + "; END");

        Class<? extends Exception> expected = triggerBody.contains("ABORT")
                ? SQLException.class : IllegalStateException.class;
        assertThrows(expected, () -> service.checkOut("DOC-1"));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer WHERE number='DOC-1'"));
        assertEquals("Occupied", availability("101"));
    }

    @Test
    void checkoutTreatsSqlLookingDocumentNumbersAsLiteralData() throws SQLException {
        String number = "DOC' OR '1'='1";
        service.checkIn(guest(number, "101"));
        service.checkIn(guest("OTHER", "102"));
        assertEquals(new StayDetails(number, "101", "today"), service.stayDetails(number));

        service.checkOut(number);

        assertEquals(List.of("OTHER"), service.activeDocumentNumbers());
        assertEquals("Available", availability("101"));
        assertEquals("Occupied", availability("102"));
    }

    @Test
    void listsOnlyNonblankDocumentsAndReadsLegacyStaysWithoutParsingMoney() throws SQLException {
        execute("INSERT INTO customer (number,room,checkintime,deposit) VALUES ('001','101','old time','unknown')");
        execute("INSERT INTO customer (number) VALUES (NULL),(''),('   ')");
        execute("UPDATE room SET availability='Occupied' WHERE roomno='101'");

        assertEquals(List.of("001"), service.activeDocumentNumbers());
        assertEquals(new StayDetails("001", "101", "old time"), service.stayDetails("001"));
        service.checkOut("001");
        assertEquals("Available", availability("101"));
    }

    @Test
    void concurrentCheckoutsAcceptOnlyOneRequest() throws Exception {
        service.checkIn(guest("DOC-1", "101"));
        var executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> checkout = () -> {
            ready.countDown();
            assertTrue(start.await(10, TimeUnit.SECONDS));
            try {
                service.checkOut("DOC-1");
                return 1;
            } catch (IllegalStateException expectedConflict) {
                return 0;
            }
        };
        try {
            var one = executor.submit(checkout);
            var two = executor.submit(checkout);
            assertTrue(ready.await(10, TimeUnit.SECONDS), "Both checkout workers should be ready");
            start.countDown();
            assertEquals(1, one.get(15, TimeUnit.SECONDS) + two.get(15, TimeUnit.SECONDS));
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
        assertEquals("0", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("Available", availability("101"));
    }

    private int race(Guest first, Guest second) throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            var one = executor.submit(attempt(first, ready, start));
            var two = executor.submit(attempt(second, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS), "Both check-in workers should be ready");
            start.countDown();
            return one.get(15, TimeUnit.SECONDS) + two.get(15, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private Callable<Integer> attempt(Guest guest, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            ready.countDown();
            start.await();
            try {
                service.checkIn(guest);
                return 1;
            } catch (IllegalStateException expectedConflict) {
                return 0;
            }
        };
    }

    private Guest guest(String number, String room) {
        return new Guest("Passport", number, "Test guest", "Female", "Morocco", room, "today",
                new BigDecimal("12.34"));
    }

    private String availability(String room) throws SQLException {
        return scalar("SELECT availability FROM room WHERE roomno='" + room + "'");
    }

    private void execute(String sql) throws SQLException {
        try (var connection = connections.open(); var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String scalar(String sql) throws SQLException {
        try (var connection = connections.open(); var statement = connection.createStatement();
             var result = statement.executeQuery(sql)) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }
}
