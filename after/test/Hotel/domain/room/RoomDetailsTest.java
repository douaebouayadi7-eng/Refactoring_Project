package Hotel.domain.room;

import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class RoomDetailsTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsMissingRoomNumbers(String number) {
        assertThrows(IllegalArgumentException.class,
                () -> new RoomDetails(number, BigDecimal.ONE, "Cleaned", "Single Bed"));
    }

    @ParameterizedTest
    @MethodSource("invalidPrices")
    void rejectsMissingZeroAndNegativePrices(BigDecimal price) {
        assertThrows(IllegalArgumentException.class, () -> new RoomDetails("001", price, "Cleaned", "Single Bed"));
    }

    static Stream<BigDecimal> invalidPrices() {
        return Stream.of(null, BigDecimal.ZERO, new BigDecimal("-0.01"), new BigDecimal("-100"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "cleaned", "Unknown"})
    void rejectsInvalidCleaningStatuses(String cleaning) {
        assertThrows(IllegalArgumentException.class, () -> new RoomDetails("001", BigDecimal.ONE, cleaning, "Single Bed"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "Single", "Unknown"})
    void rejectsInvalidBedTypes(String bed) {
        assertThrows(IllegalArgumentException.class, () -> new RoomDetails("001", BigDecimal.ONE, "Cleaned", bed));
    }

    @Test
    void trimsTheRoomNumberAndKeepsLeadingZerosQuotesAndExactPrices() {
        var room = new RoomDetails("  00'1  ", new BigDecimal("100.0500"), "Cleaned", "Suite");
        assertEquals("00'1", room.roomNumber());
        assertEquals(new BigDecimal("100.0500"), room.price());
    }

    @Test
    void acceptsAllSupportedBedTypesAndCleaningStatuses() {
        for (String bed : RoomDetails.BED_TYPES) {
            for (String cleaning : RoomStatusUpdate.CLEANING_STATUSES) {
                assertDoesNotThrow(() -> new RoomDetails("001", new BigDecimal("0.01"), cleaning, bed));
            }
        }
    }
}
