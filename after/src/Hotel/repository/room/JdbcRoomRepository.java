package Hotel.repository.room;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class JdbcRoomRepository implements RoomRepository {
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
