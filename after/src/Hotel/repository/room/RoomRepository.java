package Hotel.repository.room;

import Hotel.domain.room.RoomDetails;
import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.domain.room.RoomSummary;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// repository
public interface RoomRepository {
    List<RoomSummary> findRooms(Connection connection, String bedType, boolean availableOnly) throws SQLException;

    boolean addIfAbsent(Connection connection, RoomDetails room) throws SQLException;

    List<String> findRoomNumbers(Connection connection) throws SQLException;

    RoomStatusSnapshot findStatus(Connection connection, String roomNumber) throws SQLException;

    boolean updateStatusIfUnchanged(Connection connection, RoomStatusUpdate update) throws SQLException;

    List<String> findAvailableRoomNumbers(Connection connection) throws SQLException;

    boolean occupyIfAvailable(Connection connection, String roomNumber) throws SQLException;

    boolean releaseIfUnoccupied(Connection connection, String roomNumber) throws SQLException;

    boolean isOccupiedByGuest(Connection connection, String roomNumber, String documentNumber) throws SQLException;

    BigDecimal findPrice(Connection connection, String roomNumber) throws SQLException;
}
