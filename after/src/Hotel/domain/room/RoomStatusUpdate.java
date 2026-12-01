package Hotel.domain.room;

import java.util.List;

public record RoomStatusUpdate(RoomStatusSnapshot expected, String availability, String cleaningStatus) {
    public static final List<String> AVAILABILITIES= List.of("Available", "Occupied");
    public static final List<String> CLEANING_STATUSES= List.of("Cleaned", "Dirty");

    public RoomStatusUpdate {
        if (expected == null) {
            throw new IllegalArgumentException("Load a room before updating its status.");
        }
        if (availability == null || !AVAILABILITIES.contains(availability)) {
            throw new IllegalArgumentException("Availability must be Available or Occupied.");
        }
        if (cleaningStatus == null || !CLEANING_STATUSES.contains(cleaningStatus)) {
            throw new IllegalArgumentException("Cleaning status must be Cleaned or Dirty.");
        }
    }
}
