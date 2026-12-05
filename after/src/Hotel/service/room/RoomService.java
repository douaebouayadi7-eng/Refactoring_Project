package Hotel.service.room;

import Hotel.auth.AuthService.AdminSession;
import Hotel.domain.room.RoomDetails;
import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.domain.room.RoomSummary;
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

    public List<RoomSummary> search(String bedType, boolean availableOnly) throws SQLException {
        if (bedType != null && !RoomDetails.BED_TYPES.contains(bedType)) {
            throw new IllegalArgumentException("Select a valid bed type or All.");
        }
        try (var connection= connections.open()) {
            return rooms.findRooms(connection, bedType, availableOnly);
        }
    }

    public void add(AdminSession session, RoomDetails room) throws SQLException {
        AdminSession.requireActive(session);
        if (room == null) {
            throw new IllegalArgumentException("Room details are required.");
        }
        transactions.execute(connection -> {
            AdminSession.requireActive(session);
            if (!rooms.addIfAbsent(connection, room)) {
                throw new IllegalStateException(
                        "The room was not added. Its number may already exist or be assigned to a guest.");
            }
            AdminSession.requireActive(session);
            return null;
        });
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
        if (!Objects.equals(update.availability(), update.expected().availability())) {
            throw new IllegalStateException(
                    "Availability is managed by check-in and checkout. Only cleaning status can be changed here.");
        }
        transactions.execute(connection -> {
            if (!rooms.updateStatusIfUnchanged(connection, update)) {
                throw new IllegalStateException(
                        "The room has changed, was removed or has a duplicate number. Reload it before updating.");
            }
            return null;
        });
    }
}
