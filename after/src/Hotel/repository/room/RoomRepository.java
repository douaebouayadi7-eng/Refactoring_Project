package Hotel.repository.room;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface RoomRepository {
    List<String> findAvailableRoomNumbers(Connection connection) throws SQLException;

    boolean occupyIfAvailable(Connection connection, String roomNumber) throws SQLException;

    boolean releaseIfUnoccupied(Connection connection, String roomNumber) throws SQLException;
}
