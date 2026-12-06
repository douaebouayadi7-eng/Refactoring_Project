package Hotel.domain.guest;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class StayUpdateTest {
    private final StaySnapshot original= new StaySnapshot("001", "0101", "Guest", "today", "12.340");

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings= {" ", "\t"})
    void rejectsMissingEditableFields(String missing) {
        assertThrows(IllegalArgumentException.class,
                () -> new StayUpdate(original, missing, "Guest", "today", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new StayUpdate(original, "102", missing, "today", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new StayUpdate(original, "102", "Guest", missing, BigDecimal.ZERO));
    }

    @Test
    void requiresAnOriginalStayWithADocumentAndRoom() {
        assertThrows(IllegalArgumentException.class,
                () -> new StayUpdate(null, "102", "Guest", "today", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new StayUpdate(
                new StaySnapshot(null, "101", "Guest", "today", "0"), "102", "Guest", "today", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new StayUpdate(
                new StaySnapshot("001", " ", "Guest", "today", "0"), "102", "Guest", "today", BigDecimal.ZERO));
    }

    @ParameterizedTest
    @ValueSource(strings={"-0.01", "-1", "-1000"})
    void rejectsNegativeDeposits(String amount) {
        assertThrows(IllegalArgumentException.class,
                () -> new StayUpdate(original, "102", "Guest", "today", new BigDecimal(amount)));
    }

    @Test
    void rejectsMissingDeposit() {
        assertThrows(IllegalArgumentException.class,
                () -> new StayUpdate(original, "102", "Guest", "today", null));
    }

    @Test
    void trimsEditableDetailsButPreservesRoomNumberSnapshotAndDecimalPrecision() {
        StayUpdate update = new StayUpdate(original, " 0102 ", " O'Neil ", " tomorrow ", new BigDecimal("0.001"));

        assertSame(original, update.expected());
        assertEquals("001", update.expected().documentNumber());
        assertEquals("12.340", update.expected().deposit());
        assertEquals(" 0102 ", update.roomNumber());
        assertEquals("O'Neil", update.name());
        assertEquals("tomorrow", update.checkInTime());
        assertEquals(new BigDecimal("0.001"), update.deposit());
    }

    @Test
    void computesDecimalPendingAmountsAndRetainsTheLegacyOverpaymentRule() {
        StayEditDetails details=new StayEditDetails(original, new BigDecimal("100.50"));

        assertEquals(new BigDecimal("88.16"), details.pendingAmount(new BigDecimal("12.34")));
        assertEquals(new BigDecimal("100.50"), details.pendingAmount(BigDecimal.ZERO));
        assertEquals(new BigDecimal("-0.01"), details.pendingAmount(new BigDecimal("100.51")));
        assertThrows(IllegalArgumentException.class, () -> details.pendingAmount(null));
        assertThrows(IllegalArgumentException.class, () -> details.pendingAmount(new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> new StayEditDetails(original, new BigDecimal("-1")));
    }
}
