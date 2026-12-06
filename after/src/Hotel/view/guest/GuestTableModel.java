package Hotel.view.guest;

import Hotel.domain.guest.GuestSummary;
import java.util.List;
import javax.swing.table.AbstractTableModel;

// adapter
public final class GuestTableModel extends AbstractTableModel {
    private static final String[] COLUMNS= {"ID Type", "Number", "Name", "Gender", "Country",
            "Room No", "Check-In Date", "Deposit (dhs)"};
    private List<GuestSummary> guests= List.of();

    public void setGuests(List<GuestSummary> guests) {
        this.guests= List.copyOf(guests);
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return guests.size();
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
        GuestSummary guest= guests.get(row);
        return switch (column) {
            case 0 -> guest.documentType();
            case 1 -> guest.documentNumber();
            case 2 -> guest.name();
            case 3 -> guest.gender();
            case 4 -> guest.country();
            case 5 -> guest.roomNumber();
            case 6 -> guest.checkInTime();
            case 7 -> guest.deposit();
            default -> throw new IndexOutOfBoundsException("Unknown guest column: " + column);
        };
    }
}
