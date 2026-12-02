package Hotel.domain.room;

import java.math.BigDecimal;
import java.util.List;

public record RoomDetails(String roomNumber, BigDecimal price, String cleaningStatus, String bedType) {
    public static final List<String> BED_TYPES= List.of("Single Bed", "Double Bed", "Suite");

    public RoomDetails {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Room number is required.");
        }
        roomNumber= roomNumber.strip();
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Price must be a positive number.");
        }
        if (cleaningStatus == null || !RoomStatusUpdate.CLEANING_STATUSES.contains(cleaningStatus)) {
            throw new IllegalArgumentException("Cleaning status must be Cleaned or Dirty.");
        }
        if (bedType == null || !BED_TYPES.contains(bedType)) {
            throw new IllegalArgumentException("Select a valid bed type.");
        }
    }
}
