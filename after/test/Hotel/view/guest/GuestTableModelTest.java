package Hotel.view.guest;

import Hotel.domain.guest.GuestSummary;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuestTableModelTest {
    @Test
    void showsAllStoredFieldsUnderTheRightReadOnlyColumns() {
        var model = new GuestTableModel();
        String[] columns = {"ID Type", "Number", "Name", "Gender", "Country", "Room No", "Check-In Date", "Deposit (dhs)"};
        String[] values = {"Passport", "00'1", "O'Neil", "Female", "Morocco", "0010", "today", "12.3400"};
        model.setGuests(List.of(new GuestSummary("Passport", "00'1", "O'Neil", "Female", "Morocco", "0010", "today", "12.3400")));
        assertEquals(1, model.getRowCount());
        assertEquals(columns.length, model.getColumnCount());
        for (int column = 0; column < columns.length; column++) {
            assertEquals(columns[column], model.getColumnName(column));
            assertEquals(values[column], model.getValueAt(0, column));
            assertFalse(model.isCellEditable(0, column));
        }
    }

    @Test
    void refreshReplacesOldRowsAndAnEmptyListClearsTheTable() throws Exception {
        var model = new GuestTableModel();
        var changes = new AtomicInteger();
        model.addTableModelListener(event -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            changes.incrementAndGet();
        });
        SwingUtilities.invokeAndWait(() -> {
            model.setGuests(List.of(guest("001")));
            model.setGuests(List.of(guest("002")));
        });
        assertEquals(1, model.getRowCount());
        assertEquals("002", model.getValueAt(0, 1));
        SwingUtilities.invokeAndWait(() -> model.setGuests(List.of()));
        assertEquals(0, model.getRowCount());
        assertEquals(8, model.getColumnCount());
        assertEquals(3, changes.get());
    }

    @Test
    void missingLegacyFieldsDoNotBreakTheTable() {
        var model = new GuestTableModel();
        model.setGuests(List.of(new GuestSummary(null, null, null, null, null, null, null, null)));
        assertEquals(1, model.getRowCount());
        for (int column = 0; column < model.getColumnCount(); column++) {
            assertNull(model.getValueAt(0, column));
        }
    }

    private GuestSummary guest(String number) {
        return new GuestSummary("Passport", number, "Guest", "Female", "Morocco", "010", "today", "0");
    }
}
