package Hotel.repository.room;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// repository
public final class JdbcRoomRepository implements RoomRepository {
    @Override
    public boolean isOccupiedByGuest(Connection connection, String roomNumber, String documentNumber)
            throws SQLException {
        try (var statement= connection.prepareStatement("""
                SELECT 1 FROM room WHERE roomno = ? AND availability = 'Occupied'
                  AND (SELECT COUNT(*) FROM room WHERE roomno = ?) = 1
                  AND (SELECT COUNT(*) FROM customer WHERE room = ?) = 1
                  AND EXISTS (SELECT 1 FROM customer WHERE room = ? AND number = ?)
                """)) {
            statement.setString(1, roomNumber);
            statement.setString(2, roomNumber);
            statement.setString(3, roomNumber);
            statement.setString(4, roomNumber);
            statement.setString(5, documentNumber);
            try (var result= statement.executeQuery()) {
                return result.next();
            }
        }
    }

    @Override
    public BigDecimal findPrice(Connection connection, String roomNumber) throws SQLException {
        try (var statement=connection.prepareStatement("SELECT price FROM room WHERE roomno = ?")) {
            statement.setString(1, roomNumber);
            try (var result= statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException("The assigned room no longer exists. Review the room records.");
                }
                String price= result.getString("price");
                if (result.next()) {
                    throw new IllegalStateException("The assigned room number is duplicated. Review the room records.");
                }
                try {
                    BigDecimal amount= new BigDecimal(price == null ? "" : price.strip());
                    if (amount.signum() < 0) {
                        throw new NumberFormatException();
                    }
                    return amount;
                } catch (NumberFormatException failure) {
                    throw new IllegalStateException("The assigned room has an invalid price. Review the room records.", failure);
                }
            }
        }
    }

    @Override
    public boolean releaseIfUnoccupied(Connection connection, String roomNumber) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE room SET availability = 'Available'
                WHERE roomno = ? AND availability = 'Occupied'
                  AND NOT EXISTS (SELECT 1 FROM customer WHERE room = ?)
                  AND (SELECT COUNT(*) FROM room WHERE roomno = ?) = 1
                """)) {
            statement.setString(1, roomNumber);
            statement.setString(2, roomNumber);
            statement.setString(3, roomNumber);
            int changed = statement.executeUpdate();
            if (changed > 1) {
                throw new SQLException("Expected to release at most one room.");
            }
            return changed == 1;
        }
    }

    @Override
    public List<String> findAvailableRoomNumbers(Connection connection) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT r.roomno FROM room r
                WHERE r.availability = 'Available'
                  AND r.roomno IS NOT NULL AND TRIM(r.roomno) <> ''
                  AND NOT EXISTS (SELECT 1 FROM customer c WHERE c.room = r.roomno)
                  AND (SELECT COUNT(*) FROM room duplicate
                       WHERE duplicate.roomno = r.roomno) = 1
                ORDER BY r.roomno
                """);
             var result = statement.executeQuery()) {
            List<String> rooms = new ArrayList<>();
            while (result.next()) {
                rooms.add(result.getString("roomno"));
            }
            return List.copyOf(rooms);
        }
    }

    @Override
    public boolean occupyIfAvailable(Connection connection, String roomNumber) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE room SET availability = 'Occupied'
                WHERE roomno = ? AND availability = 'Available'
                  AND NOT EXISTS (SELECT 1 FROM customer WHERE room = ?)
                  AND (SELECT COUNT(*) FROM room WHERE roomno = ?) = 1
                """)) {
            statement.setString(1, roomNumber);
            statement.setString(2, roomNumber);
            statement.setString(3, roomNumber);
            int changed = statement.executeUpdate();
            if (changed > 1) {
                throw new SQLException("Expected to occupy at most one room.");
            }
            return changed == 1;
        }
    }
}
