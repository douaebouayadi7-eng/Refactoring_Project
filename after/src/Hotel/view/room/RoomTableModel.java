package Hotel.view.room;

import Hotel.domain.room.RoomSummary;
import java.util.List;
import javax.swing.table.AbstractTableModel;

// adapter
public final class RoomTableModel extends AbstractTableModel {
    private static final String[] COLUMNS= {"Room Number", "Availability", "Price (dhs)", "Clean Status", "Bed Type"};
    private List<RoomSummary> rooms= List.of();

    public void setRooms(List<RoomSummary> rooms) {
        this.rooms= List.copyOf(rooms);
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return rooms.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        RoomSummary room= rooms.get(row);
        return switch (column) {
            case 0 -> room.roomNumber();
            case 1 -> room.availability();
            case 2 -> room.price();
            case 3 -> room.cleaningStatus();
            case 4 -> room.bedType();
            default -> throw new IndexOutOfBoundsException("Unknown room column: " + column);
        };
    }
}
