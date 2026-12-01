package Hotel.domain.room;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class RoomStatusUpdateTest {
    private final RoomStatusSnapshot original = new RoomStatusSnapshot("001", "Available", "Dirty");

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "available", "Unknown", "Occupied' OR '1'='1"})
    void rejectsInvalidAvailability(String value) {
        assertThrows(IllegalArgumentException.class, () -> new RoomStatusUpdate(original, value, "Cleaned"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "cleaned", "Unknown", "Dirty' OR '1'='1"})
    void rejectsInvalidCleaningStatus(String value) {
        assertThrows(IllegalArgumentException.class, () -> new RoomStatusUpdate(original, "Available", value));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsMissingRoomNumbers(String value) {
        assertThrows(IllegalArgumentException.class, () -> new RoomStatusSnapshot(value, "Available", "Dirty"));
    }

    @Test
    void requiresALoadedRoom() {
        assertThrows(IllegalArgumentException.class, () -> new RoomStatusUpdate(null, "Available", "Cleaned"));
    }

    @Test
    void preservesTheOriginalIdentifierAndNullableStoredValues() {
        var snapshot = new RoomStatusSnapshot(" 00'1 ", "Available", null);
        var update = new RoomStatusUpdate(snapshot, "Available", "Cleaned");
        assertSame(snapshot, update.expected());
        assertEquals(" 00'1 ", snapshot.roomNumber());
        assertNull(snapshot.cleaningStatus());
    }

    @Test
    void acceptsEverySupportedStatusCombination() {
        for (String availability : RoomStatusUpdate.AVAILABILITIES) {
            for (String cleaning : RoomStatusUpdate.CLEANING_STATUSES) {
                assertDoesNotThrow(() -> new RoomStatusUpdate(original, availability, cleaning));
            }
        }
    }
}
