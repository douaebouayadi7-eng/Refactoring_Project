package Hotel.domain.guest;

public record GuestSummary(String documentType, String documentNumber, String name,
                           String gender, String country, String roomNumber,
                           String checkInTime, String deposit) {
}
