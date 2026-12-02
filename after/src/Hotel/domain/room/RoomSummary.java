package Hotel.domain.room;

public record RoomSummary(String roomNumber, String availability, String price,
                          String cleaningStatus, String bedType) {
}
