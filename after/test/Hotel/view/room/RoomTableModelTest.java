package Hotel.view.room;

import Hotel.domain.room.RoomSummary;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RoomTableModelTest {
    @Test
    void displaysTheStoredValuesUnderTheRightReadOnlyColumns() {
        var model = new RoomTableModel();
        model.setRooms(List.of(new RoomSummary("00'1", "Available", "100.0500", "Dirty", "Suite")));
        String[] columns = {"Room Number", "Availability", "Price (dhs)", "Clean Status", "Bed Type"};
        String[] values = {"00'1", "Available", "100.0500", "Dirty", "Suite"};
        assertEquals(1, model.getRowCount());
        assertEquals(columns.length, model.getColumnCount());
        for (int column = 0; column < columns.length; column++) {
            assertEquals(columns[column], model.getColumnName(column));
            assertEquals(values[column], model.getValueAt(0, column));
            assertFalse(model.isCellEditable(0, column));
        }
    }

    @Test
    void refreshReplacesOldRowsAndAnEmptyResultClearsTheTable() throws Exception {
        var model = new RoomTableModel();
        var changes = new AtomicInteger();
        model.addTableModelListener(event -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            changes.incrementAndGet();
        });
        SwingUtilities.invokeAndWait(() -> {
            model.setRooms(List.of(new RoomSummary("001", "Occupied", "100", "Cleaned", "Single Bed")));
            model.setRooms(List.of(new RoomSummary("002", "Available", "200", "Dirty", "Double Bed")));
        });
        assertEquals(1, model.getRowCount());
        assertEquals("002", model.getValueAt(0, 0));
        SwingUtilities.invokeAndWait(() -> model.setRooms(List.of()));
        assertEquals(0, model.getRowCount());
        assertEquals(5, model.getColumnCount());
        assertEquals(3, changes.get());
    }

    @Test
    void missingLegacyValuesRemainEmptyWithoutBreakingTheTable() {
        var model = new RoomTableModel();
        model.setRooms(List.of(new RoomSummary(null, null, null, null, null)));
        assertEquals(1, model.getRowCount());
        for (int column = 0; column < model.getColumnCount(); column++) {
            assertNull(model.getValueAt(0, column));
        }
    }
}
