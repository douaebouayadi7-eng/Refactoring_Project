package Hotel.repository.guest;

import Hotel.domain.guest.Guest;
import java.sql.Connection;
import java.sql.SQLException;

public final class JdbcGuestRepository implements GuestRepository {
    @Override
    public boolean existsByDocumentNumber(Connection connection, String documentNumber)
            throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT 1 FROM customer WHERE number = ? LIMIT 1")) {
            statement.setString(1, documentNumber);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    @Override
    public void add(Connection connection, Guest guest) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO customer
                    (document, number, name, gender, country, room, checkintime, deposit)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, guest.documentType());
            statement.setString(2, guest.documentNumber());
            statement.setString(3, guest.name());
            statement.setString(4, guest.gender());
            statement.setString(5, guest.country());
            statement.setString(6, guest.roomNumber());
            statement.setString(7, guest.checkInTime());
            statement.setString(8, guest.deposit().toPlainString());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Expected to insert exactly one guest.");
            }
        }
    }
}
