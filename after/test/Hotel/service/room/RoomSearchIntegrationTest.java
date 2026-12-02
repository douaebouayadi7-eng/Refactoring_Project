package Hotel.service.room;

import Hotel.domain.room.RoomSummary;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class RoomSearchIntegrationTest {
    @TempDir Path directory;
    private ConnectionFactory connections;
    private RoomService rooms;

    @BeforeEach
    void createIsolatedRoomInventory() throws SQLException {
        connections = new SqliteConnectionFactory(directory.resolve("room-search.db"));
        rooms = new RoomService(connections, new JdbcRoomRepository());
        execute("""
                CREATE TABLE room (notes TEXT, bed_type TEXT, roomno TEXT,
                    price TEXT, clean_status TEXT, availability TEXT)
                """);
        execute("""
                INSERT INTO room (roomno, availability, price, clean_status, bed_type) VALUES
                    ('001','Available','100.0500','Dirty','Single Bed'),
                    ('002','Occupied','200','Cleaned','Single Bed'),
                    ('003','Available','300','Cleaned','Double Bed'),
                    ('004','Occupied','400','Dirty','Double Bed'),
                    ('005','Available','500','Dirty','Suite'),
                    ('006','Occupied','600','Cleaned','Suite')
                """);
    }

    @ParameterizedTest
    @MethodSource("filters")
    void appliesEveryBedTypeAndAvailabilityCombination(String bedType, boolean availableOnly,
                                                       List<String> expected) throws SQLException {
        var numbers = rooms.search(bedType, availableOnly).stream().map(RoomSummary::roomNumber).toList();
        assertEquals(expected, numbers);
    }

    static Stream<Arguments> filters() {
        return Stream.of(
                Arguments.of(null, false, List.of("001", "002", "003", "004", "005", "006")),
                Arguments.of(null, true, List.of("001", "003", "005")),
                Arguments.of("Single Bed", false, List.of("001", "002")),
                Arguments.of("Single Bed", true, List.of("001")),
                Arguments.of("Double Bed", false, List.of("003", "004")),
                Arguments.of("Double Bed", true, List.of("003")),
                Arguments.of("Suite", false, List.of("005", "006")),
                Arguments.of("Suite", true, List.of("005"))
        );
    }

    @Test
    void preservesDecimalTextAndIncludesDirtyRoomsMarkedAvailable() throws SQLException {
        assertEquals(List.of(new RoomSummary("001", "Available", "100.0500", "Dirty", "Single Bed")),
                rooms.search("Single Bed", true));
    }

    @Test
    void preservesMissingAndInvalidLegacyValuesWhenListingAllRooms() throws SQLException {
        execute("INSERT INTO room (roomno, price) VALUES ('007', 'unknown'), (NULL, NULL)");
        var results = rooms.search(null, false);
        assertTrue(results.contains(new RoomSummary("007", null, "unknown", null, null)));
        assertTrue(results.contains(new RoomSummary(null, null, null, null, null)));
        assertEquals(3, rooms.search(null, true).size());
    }

    @Test
    void preservesQuotedRoomNumbersAsStored() throws SQLException {
        execute("INSERT INTO room (roomno, bed_type) VALUES (?, 'Suite')", "00'7");
        assertTrue(rooms.search("Suite", false).stream().anyMatch(room -> "00'7".equals(room.roomNumber())));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void returnsAnEmptyListForAnEmptyTable(boolean availableOnly) throws SQLException {
        execute("DELETE FROM room");
        assertTrue(rooms.search(null, availableOnly).isEmpty());
    }

    @Test
    void returnsAnEmptyListWhenNoRoomMatches() throws SQLException {
        execute("DELETE FROM room WHERE bed_type='Suite'");
        assertTrue(rooms.search("Suite", false).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "All", "single bed", "Suite' OR '1'='1"})
    void rejectsInvalidBedTypesBeforeOpeningAConnection(String bedType) {
        var service = new RoomService(() -> { throw new AssertionError("Unexpected connection"); }, new JdbcRoomRepository());
        assertThrows(IllegalArgumentException.class, () -> service.search(bedType, false));
    }

    @Test
    void theRepositoryBindsTheBedTypeAsLiteralData() throws SQLException {
        String bed = "Suite' OR '1'='1";
        execute("INSERT INTO room (roomno, bed_type) VALUES ('007', ?)", bed);
        try (var connection = connections.open()) {
            var results = new JdbcRoomRepository().findRooms(connection, bed, false);
            assertEquals(List.of(new RoomSummary("007", null, null, null, bed)), results);
        }
    }

    private void execute(String sql, String... arguments) throws SQLException {
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < arguments.length; index++) {
                statement.setString(index + 1, arguments[index]);
            }
            statement.execute();
        }
    }
}
