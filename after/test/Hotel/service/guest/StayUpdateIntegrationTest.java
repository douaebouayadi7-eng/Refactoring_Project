package Hotel.service.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.StayEditDetails;
import Hotel.domain.guest.StaySnapshot;
import Hotel.domain.guest.StayUpdate;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class StayUpdateIntegrationTest {
    @TempDir Path directory;
    private ConnectionFactory connections;
    private StayService service;
    private StaySnapshot original;

    @BeforeEach
    void createIsolatedLegacySchemaAndActiveStay() throws SQLException {
        connections=new SqliteConnectionFactory(directory.resolve("stay-update-test.db"));
        service = new StayService(connections, new JdbcGuestRepository(), new JdbcRoomRepository());
        execute("""
                CREATE TABLE customer (document TEXT, number TEXT, name TEXT, gender TEXT,
                    country TEXT, room TEXT, checkintime TEXT, deposit TEXT)
                """);
        execute("""
                CREATE TABLE room (roomno TEXT, availability TEXT, price TEXT,
                    clean_status TEXT, bed_type TEXT)
                """);
        execute("INSERT INTO room VALUES ('101','Available','100.50','Cleaned','Single Bed')");
        execute("INSERT INTO room VALUES ('102','Available','200','Dirty','Double Bed')");
        execute("INSERT INTO room VALUES ('103','Available','300','Cleaned','Single Bed')");
        service.checkIn(guest("DOC-1", "101"));
        original= service.editDetails("DOC-1").stay();
    }

    @Test
    void movingUpdatesTheGuestAndReleasesOnlyTheirPreviousRoom() throws SQLException {
        service.updateStay(change(original, "102"));

        assertEquals(new StaySnapshot("DOC-1", "102", "O'Neil", "new time", "25.60"),
                service.editDetails("DOC-1").stay());
        assertEquals("Available", availability("101"));
        assertEquals("Occupied", availability("102"));
        assertEquals("Available", availability("103"));
        assertEquals("Dirty", scalar("SELECT clean_status FROM room WHERE roomno='102'"));
        assertEquals("Passport", scalar("SELECT document FROM customer"));
        assertEquals("Female", scalar("SELECT gender FROM customer"));
        assertEquals("Morocco", scalar("SELECT country FROM customer"));
    }

    @ParameterizedTest
    @ValueSource(strings = {" 101 ", "101 ", " 101", "\t101\t"})
    void preservesRoomWhitespaceDuringMovesAndEdits(String roomNumber) throws SQLException {
        execute("INSERT INTO room VALUES (?, 'Available', '275.50', 'Cleaned', 'Single Bed')", roomNumber);

        service.updateStay(change(original, roomNumber));

        StayEditDetails loaded = service.editDetails("DOC-1");
        assertEquals(roomNumber, loaded.stay().roomNumber());
        assertEquals(new BigDecimal("275.50"), loaded.roomPrice());
        assertEquals(new BigDecimal("249.90"), loaded.pendingAmount(new BigDecimal("25.60")));
        assertEquals("Occupied", availability(roomNumber));
        assertEquals("Available", availability("101"));

        service.updateStay(change(loaded.stay(), roomNumber));

        StaySnapshot edited = service.editDetails("DOC-1").stay();
        assertEquals(roomNumber, edited.roomNumber());
        assertEquals("Occupied", availability(roomNumber));
        assertEquals("Available", availability("101"));

        service.updateStay(change(edited, "101"));

        assertEquals("101", service.editDetails("DOC-1").stay().roomNumber());
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability(roomNumber));
    }

    @Test
    void sameRoomEditsDoNotReleaseOrReserveAnyRoom() throws SQLException {
        execute("CREATE TRIGGER reject_room_writes BEFORE UPDATE ON room BEGIN SELECT RAISE(ABORT,'no room writes'); END");

        service.updateStay(change(original, "101"));

        assertEquals("O'Neil", service.editDetails("DOC-1").stay().name());
        assertEquals("25.60", scalar("SELECT deposit FROM customer"));
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability("102"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"name='Another edit'", "checkintime='later'", "deposit='12.340'", "room='103'"})
    void staleSnapshotsDoNotOverwriteChangesAndRollBackTheDestination(String otherEdit) throws SQLException {
        execute("UPDATE customer SET " + otherEdit);
        StaySnapshot latest= snapshot();

        assertThrows(IllegalStateException.class, () -> service.updateStay(change(original, "102")));

        assertEquals(latest, snapshot());
        assertEquals("Available", availability("102"));
    }

    @Test
    void sameRoomEditsAlsoRejectStaleSnapshots() throws SQLException {
        execute("UPDATE customer SET name='Another edit'");

        assertThrows(IllegalStateException.class, () -> service.updateStay(change(original, "101")));

        assertEquals("Another edit", snapshot().name());
        assertEquals("Occupied", availability("101"));
    }

    @Test
    void aGuestCheckedOutAfterLoadingCannotBeUpdated() throws SQLException {
        service.checkOut("DOC-1");
        service.checkIn(guest("OTHER", "101"));

        assertThrows(IllegalStateException.class, () -> service.updateStay(change(original, "102")));
        assertEquals("OTHER", scalar("SELECT number FROM customer"));
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability("102"));
    }

    @Test
    void rejectsADestinationTakenAfterLoadingTheStay() throws SQLException {
        service.checkIn(guest("OTHER", "102"));

        assertThrows(IllegalStateException.class, () -> service.updateStay(change(original, "102")));

        assertEquals(original, snapshot());
        assertEquals("Occupied", availability("101"));
        assertEquals("Occupied", availability("102"));
    }

    @ParameterizedTest
    @ValueSource(strings= {
            "DELETE FROM room WHERE roomno='102'",
            "INSERT INTO room SELECT * FROM room WHERE roomno='102'",
            "UPDATE room SET availability='unknown' WHERE roomno='102'",
            "INSERT INTO customer (number,room) VALUES ('OTHER','102')"
    })
    void rejectsMissingDuplicateOrInconsistentDestinations(String corruption) throws SQLException {
        execute(corruption);

        assertThrows(IllegalStateException.class, () -> service.updateStay(change(original, "102")));
        assertEquals(original, snapshot());
        assertEquals("Occupied", availability("101"));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room WHERE roomno='102' AND availability='Occupied'"));
    }

    static Stream<Arguments> corruptSources() {
        return Stream.of("101", "102").flatMap(destination -> Stream.of(
                "DELETE FROM room WHERE roomno='101'",
                "INSERT INTO room SELECT * FROM room WHERE roomno='101'",
                "UPDATE room SET availability='Available' WHERE roomno='101'",
                "UPDATE room SET availability='unknown' WHERE roomno='101'",
                "INSERT INTO customer (number,room) VALUES ('OTHER','101')",
                "INSERT INTO customer (number,room) VALUES ('DOC-1','103')"
        ).map(sql -> Arguments.of(destination, sql)));
    }

    @ParameterizedTest
    @MethodSource("corruptSources")
    void bothMovingAndSameRoomEditsRejectInconsistentSourceAssignments(String destination, String corruption)
            throws SQLException {
        execute(corruption);

        assertThrows(IllegalStateException.class, () -> service.updateStay(change(original, destination)));
        assertEquals("Test guest", scalar("SELECT name FROM customer WHERE number='DOC-1' AND room='101'"));
        assertEquals("12.34", scalar("SELECT deposit FROM customer WHERE number='DOC-1' AND room='101'"));
        assertEquals("Available", availability("102"));
    }

    @ParameterizedTest
    @ValueSource(strings= {"ABORT", "IGNORE"})
    void failedGuestUpdatesRollBackTheDestinationClaim(String failure) throws SQLException {
        execute("CREATE TRIGGER reject_update BEFORE UPDATE ON customer BEGIN SELECT RAISE(" + failure+
                (failure.equals("ABORT") ? ",'fixture rejection'" : "") + "); END");

        assertThrows(failureType(failure),
                () -> service.updateStay(change(original, "102")));
        assertEquals(original, snapshot());
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability("102"));
    }

    @ParameterizedTest
    @ValueSource(strings= {"ABORT", "IGNORE"})
    void failedSourceReleasesRollBackTheGuestAndBothRooms(String failure) throws SQLException {
        execute("CREATE TRIGGER reject_release BEFORE UPDATE ON room WHEN NEW.availability='Available' " +
                "BEGIN SELECT RAISE(" + failure + (failure.equals("ABORT") ? ",'fixture rejection'" : "")+"); END");

        assertThrows(failureType(failure),
                () -> service.updateStay(change(original, "102")));
        assertEquals(original, snapshot());
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability("102"));
    }

    @ParameterizedTest
    @ValueSource(strings= {"ABORT", "IGNORE"})
    void failedDestinationClaimsDoNotChangeTheGuestOrSource(String failure) throws SQLException {
        execute("CREATE TRIGGER reject_claim BEFORE UPDATE ON room WHEN NEW.availability='Occupied' " +
                "BEGIN SELECT RAISE(" + failure+(failure.equals("ABORT") ? ",'fixture rejection'" : "") + "); END");

        assertThrows(failureType(failure),
                () -> service.updateStay(change(original, "102")));
        assertEquals(original, snapshot());
        assertEquals("Occupied", availability("101"));
        assertEquals("Available", availability("102"));
    }

    @Test
    void canRepairNullableLegacyEditableFieldsWithoutLosingTheOptimisticCheck() throws SQLException {
        execute("UPDATE customer SET name=NULL,checkintime=NULL,deposit=NULL");
        StaySnapshot legacy = snapshot();

        service.updateStay(change(legacy, "101"));

        assertEquals("O'Neil", snapshot().name());
        assertEquals("25.60", snapshot().deposit());
    }

    @Test
    void readsDecimalPricesAndPreservesInvalidLegacyDepositsForCorrection() throws SQLException {
        execute("UPDATE customer SET deposit='unknown'");
        StayEditDetails details= service.editDetails("DOC-1");

        assertEquals("unknown", details.stay().deposit());
        assertEquals(new BigDecimal("100.50"), details.roomPrice());
        assertEquals(new BigDecimal("88.16"), details.pendingAmount(new BigDecimal("12.34")));
        service.updateStay(change(details.stay(), "101"));
        assertEquals("25.60", snapshot().deposit());
    }

    @ParameterizedTest
    @ValueSource(strings = {"unknown", "", "-0.01"})
    void reportsInvalidRoomPricesWithoutChangingTheStay(String price) throws SQLException {
        execute("UPDATE room SET price=? WHERE roomno='101'", price);

        assertThrows(IllegalStateException.class, () -> service.editDetails("DOC-1"));
        assertEquals(original, snapshot());
    }

    @Test
    void bindsQuotedAndLeadingZeroIdentifiersAsLiteralData() throws SQLException {
        execute("INSERT INTO room VALUES (?, 'Available', '100', 'Cleaned', 'Single Bed')", "010'2");
        service.checkIn(guest("00'1 OR '1'='1", "103"));
        StaySnapshot quoted= service.editDetails("00'1 OR '1'='1").stay();

        service.updateStay(change(quoted, "010'2"));

        assertEquals("010'2", service.editDetails("00'1 OR '1'='1").stay().roomNumber());
        assertEquals(original, snapshot());
        assertEquals("Available", availability("103"));
    }

    @Test
    void concurrentMovesToOneDestinationAcceptOnlyOneGuest() throws Exception {
        service.checkIn(guest("OTHER", "103"));
        StaySnapshot other= service.editDetails("OTHER").stay();

        assertEquals(1, race(() -> service.updateStay(change(original, "102")),
                () -> service.updateStay(change(other, "102"))));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer WHERE room='102'"));
        assertEquals("2", scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'"));
    }

    @Test
    void concurrentEditsOfOneGuestDoNotLoseUpdatesOrLeakTheLosingRoomClaim() throws Exception {
        assertEquals(1, race(() -> service.updateStay(change(original, "102")),
                () -> service.updateStay(change(original, "103"))));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("1", scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'"));
        assertEquals("Available", availability("101"));
        assertEquals("Occupied", availability(snapshot().roomNumber()));
    }

    @Test
    void concurrentCheckInAndReassignmentCannotDoubleBookTheDestination() throws Exception {
        assertEquals(1, race(() -> service.updateStay(change(original, "102")),
                () -> service.checkIn(guest("OTHER", "102"))));
        assertEquals("1", scalar("SELECT COUNT(*) FROM customer WHERE room='102'"));
        assertEquals(scalar("SELECT COUNT(*) FROM customer"),
                scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'"));
    }

    @Test
    void concurrentCheckoutAndMoveDoNotLeaveAnyOrphanedOccupiedRoom() throws Exception {
        race(() -> service.checkOut("DOC-1"), () -> service.updateStay(change(original, "102")));

        assertEquals("0", scalar("SELECT COUNT(*) FROM customer"));
        assertEquals("0", scalar("SELECT COUNT(*) FROM room WHERE availability='Occupied'"));
    }

    private int race(Operation first, Operation second) throws Exception {
        var executor= Executors.newFixedThreadPool(2);
        CountDownLatch ready=new CountDownLatch(2);
        CountDownLatch start=new CountDownLatch(1);
        try {
            var one= executor.submit(attempt(first, ready, start));
            var two= executor.submit(attempt(second, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            return one.get(15, TimeUnit.SECONDS) + two.get(15, TimeUnit.SECONDS);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Callable<Integer> attempt(Operation operation, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            ready.countDown();
            assertTrue(start.await(10, TimeUnit.SECONDS));
            try {
                operation.execute();
                return 1;
            } catch (IllegalStateException expectedConflict) {
                return 0;
            }
        };
    }

    @FunctionalInterface
    private interface Operation {
        void execute() throws SQLException;
    }

    private StayUpdate change(StaySnapshot expected, String destination) {
        return new StayUpdate(expected, destination, "O'Neil", "new time", new BigDecimal("25.60"));
    }

    private Class<? extends Exception> failureType(String failure) {
        return failure.equals("ABORT") ? SQLException.class : IllegalStateException.class;
    }

    private Guest guest(String number, String room) {
        return new Guest("Passport", number, "Test guest", "Female", "Morocco", room, "today",
                new BigDecimal("12.34"));
    }

    private StaySnapshot snapshot() throws SQLException {
        try (var connection= connections.open()) {
            return new JdbcGuestRepository().findSnapshot(connection, "DOC-1");
        }
    }

    private String availability(String room) throws SQLException {
        return scalar("SELECT availability FROM room WHERE roomno=?", room);
    }

    private void execute(String sql, String... arguments) throws SQLException {
        try (var connection= connections.open(); var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < arguments.length; index++) statement.setString(index+1, arguments[index]);
            statement.execute();
        }
    }

    private String scalar(String sql, String... arguments) throws SQLException {
        try (var connection= connections.open(); var statement= connection.prepareStatement(sql)) {
            for (int index = 0; index < arguments.length; index++) statement.setString(index+1, arguments[index]);
            try (var result= statement.executeQuery()) {
                assertTrue(result.next());
                return result.getString(1);
            }
        }
    }
}
