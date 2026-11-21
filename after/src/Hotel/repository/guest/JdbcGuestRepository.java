package Hotel.repository.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.StayDetails;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class JdbcGuestRepository implements GuestRepository {
    @Override
    public List<String> findActiveDocumentNumbers(Connection connection) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT DISTINCT number FROM customer
                WHERE number IS NOT NULL AND TRIM(number) <> ''
                ORDER BY number
                """);
             var result = statement.executeQuery()) {
            List<String> numbers = new ArrayList<>();
            while (result.next()) {
                numbers.add(result.getString("number"));
            }
            return List.copyOf(numbers);
        }
    }

    @Override
    public StayDetails findStay(Connection connection, String documentNumber) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT number, room, checkintime FROM customer WHERE number = ?")) {
            statement.setString(1, documentNumber);
            try (var result = statement.executeQuery()) {
                return readSingleStay(result);
            }
        }
    }

    @Override
    public StayDetails removeStay(Connection connection, String documentNumber) throws SQLException {
        // roll back if zero or multiple stays are returned.
        try (var statement = connection.prepareStatement(
                "DELETE FROM customer WHERE number = ? RETURNING number, room, checkintime")) {
            statement.setString(1, documentNumber);
            try (var result = statement.executeQuery()) {
                return readSingleStay(result);
            }
        }
    }

    private StayDetails readSingleStay(ResultSet result) throws SQLException {
        if (!result.next()) {
            throw new IllegalStateException("The selected guest no longer has an active stay.");
        }
        StayDetails stay = new StayDetails(result.getString("number"),
                result.getString("room"), result.getString("checkintime"));
        if (result.next()) {
            throw new IllegalStateException("This document number has multiple active stays. Review the guest records.");
        }
        return stay;
    }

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
