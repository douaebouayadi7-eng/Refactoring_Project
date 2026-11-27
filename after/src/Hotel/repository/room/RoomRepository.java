package Hotel.repository.room;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// repository
public interface RoomRepository {
    List<String> findAvailableRoomNumbers(Connection connection) throws SQLException;

    boolean occupyIfAvailable(Connection connection, String roomNumber) throws SQLException;

    boolean releaseIfUnoccupied(Connection connection, String roomNumber) throws SQLException;

    boolean isOccupiedByGuest(Connection connection, String roomNumber, String documentNumber) throws SQLException;

    BigDecimal findPrice(Connection connection, String roomNumber) throws SQLException;
}
