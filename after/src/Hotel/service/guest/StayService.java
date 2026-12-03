package Hotel.service.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.GuestSummary;
import Hotel.domain.guest.StayDetails;
import Hotel.domain.guest.StayEditDetails;
import Hotel.domain.guest.StayUpdate;
import Hotel.infrastructure.db.ConnectionFactory;
import Hotel.infrastructure.db.TransactionTemplate;
import Hotel.repository.guest.GuestRepository;
import Hotel.repository.room.RoomRepository;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

// service layer: guest and room changes
public final class StayService {
    private final ConnectionFactory connectionFactory;
    private final TransactionTemplate transactions;
    private final GuestRepository guests;
    private final RoomRepository rooms;

    // dependency injection
    public StayService(ConnectionFactory connectionFactory, GuestRepository guests,
                       RoomRepository rooms) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory);
        this.transactions = new TransactionTemplate(connectionFactory);
        this.guests = Objects.requireNonNull(guests);
        this.rooms = Objects.requireNonNull(rooms);
    }

    public List<String> availableRoomNumbers() throws SQLException {
        try (Connection connection = connectionFactory.open()) {
            return rooms.findAvailableRoomNumbers(connection);
        }
    }

    public List<GuestSummary> listGuests() throws SQLException {
        try (Connection connection= connectionFactory.open()) {
            return guests.findAll(connection);
        }
    }

    public List<String> activeDocumentNumbers() throws SQLException {
        try (Connection connection = connectionFactory.open()) {
            return guests.findActiveDocumentNumbers(connection);
        }
    }

    public StayDetails stayDetails(String documentNumber) throws SQLException {
        requireDocumentNumber(documentNumber);
        try (Connection connection = connectionFactory.open()) {
            return guests.findStay(connection, documentNumber);
        }
    }

    public void checkOut(String documentNumber) throws SQLException {
        requireDocumentNumber(documentNumber);
        transactions.execute(connection -> {
            StayDetails stay=guests.removeStay(connection, documentNumber);
            if (stay.roomNumber()==null || stay.roomNumber().isBlank()
                    || !rooms.releaseIfUnoccupied(connection, stay.roomNumber())) {
                throw new IllegalStateException(
                        "The saved room assignment is inconsistent. Review the guest and room records before checkout.");
            }
            return null;
        });
    }

    public StayEditDetails editDetails(String documentNumber) throws SQLException {
        requireDocumentNumber(documentNumber);
        return transactions.execute(connection -> {
            var stay= guests.findSnapshot(connection, documentNumber);
            return new StayEditDetails(stay, rooms.findPrice(connection, stay.roomNumber()));
        });
    }

    public void updateStay(StayUpdate update) throws SQLException {
        Objects.requireNonNull(update, "Stay update is required.");
        transactions.execute(connection -> {
            var expected= update.expected();
            boolean moving=!expected.roomNumber().equals(update.roomNumber());
            // reserve the new room first
            if (moving&&!rooms.occupyIfAvailable(connection, update.roomNumber())) {
                throw new IllegalStateException("The destination room is unavailable or inconsistent. Reload the stay.");
            }
            if (moving && !rooms.isOccupiedByGuest(connection, expected.roomNumber(), expected.documentNumber())) {
                throw new IllegalStateException("The saved room assignment is inconsistent. Review the guest and room records.");
            }
            if (!guests.updateIfUnchanged(connection, update)) {
                throw new IllegalStateException("The stay has changed or is no longer unique. Reload it before updating.");
            }
            if (moving) {
                if (!rooms.releaseIfUnoccupied(connection, expected.roomNumber())) {
                    throw new IllegalStateException("The previous room could not be released. Review the room records.");
                }
            } else if (!rooms.isOccupiedByGuest(connection, expected.roomNumber(), expected.documentNumber())) {
                throw new IllegalStateException("The saved room assignment is inconsistent. Review the guest and room records.");
            }
            return null;
        });
    }

    public void checkIn(Guest guest) throws SQLException {
        Objects.requireNonNull(guest, "Guest is required.");
        transactions.execute(connection -> {
            if (!rooms.occupyIfAvailable(connection, guest.roomNumber())) {
                throw new IllegalStateException(
                        "The selected room is unavailable or has inconsistent data. Choose another room.");
            }
            // take the room before checking for another stay with this ID
            if (guests.existsByDocumentNumber(connection, guest.documentNumber())) {
                throw new IllegalStateException("This document number already has an active stay.");
            }
            guests.add(connection, guest);
            return null;
        });
    }

    private void requireDocumentNumber(String documentNumber) {
        if (documentNumber == null||documentNumber.isBlank()) {
            throw new IllegalArgumentException("Select a guest.");
        }
    }
}
