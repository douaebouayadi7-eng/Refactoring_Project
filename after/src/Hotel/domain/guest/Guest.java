package Hotel.domain.guest;

import java.math.BigDecimal;

/** An active stay, mapped to the legacy customer table without changing its schema. */
public record Guest(String documentType, String documentNumber, String name,
                    String gender, String country, String roomNumber,
                    String checkInTime, BigDecimal deposit) {
    public Guest {
        documentType = required(documentType, "Document type");
        documentNumber = required(documentNumber, "Document number");
        name = required(name, "Guest name");
        gender = required(gender, "Gender");
        country = required(country, "Country");
        // Existing room numbers can contain spaces.
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Room number is required.");
        }
        checkInTime = required(checkInTime, "Check-in time");
        if (deposit == null || deposit.signum() < 0) {
            throw new IllegalArgumentException("Deposit must be a non-negative amount.");
        }
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.strip();
    }
}
