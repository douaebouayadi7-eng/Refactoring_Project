package Hotel.service.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.GuestSummary;
import Hotel.domain.guest.StayUpdate;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class GuestListingIntegrationTest {
    @TempDir Path directory;
    private ConnectionFactory connections;
    private StayService stays;

    @BeforeEach
    void createIsolatedCustomerTable() throws SQLException {
        connections = new SqliteConnectionFactory(directory.resolve("guest-list.db"));
        stays = new StayService(connections, new JdbcGuestRepository(), new JdbcRoomRepository());
        execute("""
                CREATE TABLE customer (notes TEXT DEFAULT 'keep', deposit TEXT, checkintime TEXT,
                    room TEXT, country TEXT, gender TEXT, name TEXT, number TEXT, document TEXT)
                """);
    }

    @Test
    void returnsAnEmptyListWhenNoGuestsAreCheckedIn() throws SQLException {
        assertTrue(stays.listGuests().isEmpty());
    }

    @Test
    void readsAllEightFieldsByNameWithoutChangingStoredText() throws SQLException {
        var original = new GuestSummary("Passport", "00'1", "  Sam O'Neil  ", "Female", "Morocco",
                "0010", "2026-12-03 14:00:00", "0012.3400");
        insert(original);
        assertEquals(List.of(original), stays.listGuests());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"unknown"})
    void keepsMissingFieldsAndInvalidDepositsVisible(String deposit) throws SQLException {
        var original = new GuestSummary(null, null, null, null, null, "missing-room", null, deposit);
        insert(original);
        assertEquals(List.of(original), stays.listGuests());
    }

    @Test
    void keepsDuplicateRecordsVisibleForReview() throws SQLException {
        var original = new GuestSummary("Passport", "001", "Guest", null, null, null, null, "0");
        insert(original);
        insert(original);
        assertEquals(List.of(original, original), stays.listGuests());
    }

    @Test
    void theListReflectsCheckInEditsAndCheckout() throws SQLException {
        execute("""
                CREATE TABLE room (roomno TEXT, availability TEXT, price TEXT,
                    clean_status TEXT, bed_type TEXT)
                """);
        execute("INSERT INTO room VALUES ('010','Available','100','Cleaned','Single Bed')");
        stays.checkIn(new Guest("Passport", "001", "Sam", "Female", "Morocco", "010", "today",
                new BigDecimal("12.340")));
        assertEquals(List.of(new GuestSummary("Passport", "001", "Sam", "Female", "Morocco", "010", "today", "12.340")),
                stays.listGuests());

        stays.updateStay(new StayUpdate(stays.editDetails("001").stay(), "010", "Updated", "later", new BigDecimal("20.00")));
        assertEquals(List.of(new GuestSummary("Passport", "001", "Updated", "Female", "Morocco", "010", "later", "20.00")),
                stays.listGuests());

        stays.checkOut("001");
        assertTrue(stays.listGuests().isEmpty());
    }

    private void insert(GuestSummary guest) throws SQLException {
        execute("""
                INSERT INTO customer (document, number, name, gender, country, room, checkintime, deposit)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, guest.documentType(), guest.documentNumber(), guest.name(), guest.gender(), guest.country(),
                guest.roomNumber(), guest.checkInTime(), guest.deposit());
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
