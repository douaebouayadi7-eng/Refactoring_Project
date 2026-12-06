package Hotel.domain.guest;

import java.math.BigDecimal;

// new values and the original stay
public record StayUpdate(StaySnapshot expected, String roomNumber, String name,
                         String checkInTime, BigDecimal deposit) {
    public StayUpdate {
        if (expected == null||expected.documentNumber() == null || expected.documentNumber().isBlank()
                ||expected.roomNumber() == null || expected.roomNumber().isBlank()) {
            throw new IllegalArgumentException("Load a guest with a valid room assignment before updating.");
        }
        // Existing room numbers can contain spaces.
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Room number is required.");
        }
        name= required(name, "Guest name");
        checkInTime=required(checkInTime, "Check-in time");
        if (deposit == null || deposit.signum()<0) {
            throw new IllegalArgumentException("Deposit must be a non-negative amount.");
        }
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label+" is required.");
        }
        return value.strip();
    }
}
