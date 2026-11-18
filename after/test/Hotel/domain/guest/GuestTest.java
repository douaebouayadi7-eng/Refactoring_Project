package Hotel.domain.guest;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class GuestTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsMissingRequiredFields(String missing) {
        String[] valid = {"Passport", "DOC-1", "Guest", "Female", "Morocco", "101", "today"};
        for (int field = 0; field < valid.length; field++) {
            String[] input = valid.clone();
            input[field] = missing;
            assertThrows(IllegalArgumentException.class, () -> new Guest(
                    input[0], input[1], input[2], input[3], input[4], input[5], input[6], BigDecimal.ZERO));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.01", "123.45", "1000000"})
    void acceptsNonNegativeDepositsWithoutFloatingPointRounding(String amount) {
        assertEquals(new BigDecimal(amount), guest(new BigDecimal(amount)).deposit());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "-1", "-1000"})
    void rejectsNegativeDeposits(String amount) {
        assertThrows(IllegalArgumentException.class, () -> guest(new BigDecimal(amount)));
    }

    @Test
    void rejectsMissingDeposit() {
        assertThrows(IllegalArgumentException.class, () -> guest(null));
    }

    @Test
    void trimsSurroundingWhitespaceButPreservesNamesAndLeadingZeroes() {
        Guest guest = new Guest(" Passport ", " 001 ", " O'Neil ", " Female ",
                " Morocco ", " 0101 ", " today ", BigDecimal.ZERO);
        assertEquals("001", guest.documentNumber());
        assertEquals("0101", guest.roomNumber());
        assertEquals("O'Neil", guest.name());
    }

    private Guest guest(BigDecimal deposit) {
        return new Guest("Passport", "DOC-1", "Guest", "Female", "Morocco", "101", "today", deposit);
    }
}
