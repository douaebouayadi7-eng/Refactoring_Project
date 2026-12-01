package Hotel.domain.room;

public record RoomStatusSnapshot(String roomNumber, String availability, String cleaningStatus) {
    public RoomStatusSnapshot {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("A room number is required.");
        }
        // Keep the original values to spot changes made by someone else.
    }
}
