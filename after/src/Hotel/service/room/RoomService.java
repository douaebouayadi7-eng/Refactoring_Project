package Hotel.service.room;

import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.TransactionTemplate;
import Hotel.repository.room.RoomRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

// service layer
public final class RoomService {
    private final ConnectionFactory connections;
    private final TransactionTemplate transactions;
    private final RoomRepository rooms;

    // dependency injection
    public RoomService(ConnectionFactory connections, RoomRepository rooms) {
        this.connections= Objects.requireNonNull(connections);
        this.transactions= new TransactionTemplate(connections);
        this.rooms= Objects.requireNonNull(rooms);
    }

    public List<String> roomNumbers() throws SQLException {
        try (var connection= connections.open()) {
            return rooms.findRoomNumbers(connection);
        }
    }

    public RoomStatusSnapshot status(String roomNumber) throws SQLException {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Select a room.");
        }
        try (var connection= connections.open()) {
            return rooms.findStatus(connection, roomNumber);
        }
    }

    public void updateStatus(RoomStatusUpdate update) throws SQLException {
        if (update == null) {
            throw new IllegalArgumentException("Load a room before updating its status.");
        }
        transactions.execute(connection -> {
            if (!rooms.updateStatusIfUnchanged(connection, update)) {
                throw new IllegalStateException(
                        "The room has changed or its guest assignment is inconsistent. Reload it and review the records. "
                        + "Availability is managed by check-in and checkout.");
            }
            return null;
        });
    }
}
