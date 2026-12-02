package Hotel.repository.room;

import Hotel.domain.room.RoomDetails;
import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.domain.room.RoomSummary;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// repository
public final class JdbcRoomRepository implements RoomRepository {
    @Override
    public List<RoomSummary> findRooms(Connection connection, String bedType, boolean availableOnly) throws SQLException {
        String sql= "SELECT roomno, availability, price, clean_status, bed_type FROM room WHERE 1 = 1";
        if (bedType != null) {
            sql+= " AND bed_type = ?";
        }
        if (availableOnly) {
            sql+= " AND availability = 'Available'";
        }
        sql+= " ORDER BY roomno";
        try (var statement= connection.prepareStatement(sql)) {
            if (bedType != null) {
                statement.setString(1, bedType);
            }
            try (var result= statement.executeQuery()) {
                List<RoomSummary> rooms= new ArrayList<>();
                while (result.next()) {
                    rooms.add(new RoomSummary(result.getString("roomno"), result.getString("availability"),
                            result.getString("price"), result.getString("clean_status"), result.getString("bed_type")));
                }
                return List.copyOf(rooms);
            }
        }
    }

    @Override
    public boolean addIfAbsent(Connection connection, RoomDetails room) throws SQLException {
        // Check the number while saving so two requests cannot add the same room.
        try (var statement= connection.prepareStatement("""
                INSERT INTO room (roomno, availability, price, clean_status, bed_type)
                SELECT ?, 'Available', ?, ?, ?
                WHERE NOT EXISTS (SELECT 1 FROM room WHERE roomno = ?)
                  AND NOT EXISTS (SELECT 1 FROM customer WHERE room = ?)
                """)) {
            statement.setString(1, room.roomNumber());
            statement.setString(2, room.price().toPlainString());
            statement.setString(3, room.cleaningStatus());
            statement.setString(4, room.bedType());
            statement.setString(5, room.roomNumber());
            statement.setString(6, room.roomNumber());
            int added= statement.executeUpdate();
            if (added > 1) {
                throw new SQLException("Expected to add at most one room.");
            }
            return added == 1;
        }
    }

    @Override
    public List<String> findRoomNumbers(Connection connection) throws SQLException {
        try (var statement= connection.prepareStatement("""
                SELECT roomno FROM room
                WHERE roomno IS NOT NULL AND TRIM(roomno) <> ''
                GROUP BY roomno HAVING COUNT(*) = 1
                ORDER BY roomno
                """);
             var result= statement.executeQuery()) {
            List<String> numbers= new ArrayList<>();
            while (result.next()) {
                String number= result.getString("roomno");
                if (!number.isBlank()) {
                    numbers.add(number);
                }
            }
            return List.copyOf(numbers);
        }
    }

    @Override
    public RoomStatusSnapshot findStatus(Connection connection, String roomNumber) throws SQLException {
        try (var statement= connection.prepareStatement(
                "SELECT roomno, availability, clean_status FROM room WHERE roomno = ?")) {
            statement.setString(1, roomNumber);
            try (var result= statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException("The room no longer exists. Reload the room list.");
                }
                var status= new RoomStatusSnapshot(result.getString("roomno"),
                        result.getString("availability"), result.getString("clean_status"));
                if (result.next()) {
                    throw new IllegalStateException("The room number is duplicated. Review the room records.");
                }
                return status;
            }
        }
    }

    @Override
    public boolean updateStatusIfUnchanged(Connection connection, RoomStatusUpdate update) throws SQLException {
        // Check for guests while saving, in case someone just checked in.
        try (var statement= connection.prepareStatement("""
                UPDATE room SET availability = ?, clean_status = ?
                WHERE roomno = ? AND availability IS ? AND clean_status IS ?
                  AND (SELECT COUNT(*) FROM room WHERE roomno = ?) = 1
                  AND ((availability = 'Available'
                        AND (SELECT COUNT(*) FROM customer WHERE room = ?) = 0)
                    OR (availability = 'Occupied'
                        AND (SELECT COUNT(*) FROM customer WHERE room = ?) = 1))
                  AND ((? = 'Available'
                        AND (SELECT COUNT(*) FROM customer WHERE room = ?) = 0)
                    OR (? = 'Occupied'
                        AND (SELECT COUNT(*) FROM customer WHERE room = ?) = 1))
                """)) {
            var expected= update.expected();
            statement.setString(1, update.availability());
            statement.setString(2, update.cleaningStatus());
            statement.setString(3, expected.roomNumber());
            statement.setString(4, expected.availability());
            statement.setString(5, expected.cleaningStatus());
            statement.setString(6, expected.roomNumber());
            statement.setString(7, expected.roomNumber());
            statement.setString(8, expected.roomNumber());
            statement.setString(9, update.availability());
            statement.setString(10, expected.roomNumber());
            statement.setString(11, update.availability());
            statement.setString(12, expected.roomNumber());
            int changed= statement.executeUpdate();
            if (changed > 1) {
                throw new SQLException("Expected to update at most one room.");
            }
            return changed == 1;
        }
    }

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
