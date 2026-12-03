package Hotel.repository.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.GuestSummary;
import Hotel.domain.guest.StayDetails;
import Hotel.domain.guest.StaySnapshot;
import Hotel.domain.guest.StayUpdate;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// repository
public final class JdbcGuestRepository implements GuestRepository {
    @Override
    public List<GuestSummary> findAll(Connection connection) throws SQLException {
        try (var statement= connection.prepareStatement("""
                SELECT document, number, name, gender, country, room, checkintime, deposit
                FROM customer
                ORDER BY name, number, room
                """);
             var result= statement.executeQuery()) {
            List<GuestSummary> guests= new ArrayList<>();
            while (result.next()) {
                guests.add(new GuestSummary(result.getString("document"), result.getString("number"),
                        result.getString("name"), result.getString("gender"), result.getString("country"),
                        result.getString("room"), result.getString("checkintime"), result.getString("deposit")));
            }
            return List.copyOf(guests);
        }
    }

    @Override
    public StaySnapshot findSnapshot(Connection connection, String documentNumber) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT number, room, name, checkintime, deposit FROM customer WHERE number = ?")) {
            statement.setString(1, documentNumber);
            try (var result= statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException("The selected guest no longer has an active stay.");
                }
                StaySnapshot stay = new StaySnapshot(result.getString("number"), result.getString("room"),
                        result.getString("name"), result.getString("checkintime"), result.getString("deposit"));
                if (result.next()) {
                    throw new IllegalStateException("This document number has multiple active stays. Review the guest records.");
                }
                return stay;
            }
        }
    }

    @Override
    public boolean updateIfUnchanged(Connection connection, StayUpdate update) throws SQLException {
        // optimistic locking: check that the loaded values still match
        try (var statement= connection.prepareStatement("""
                UPDATE customer SET room = ?, name = ?, checkintime = ?, deposit = ?
                WHERE number = ? AND room IS ? AND name IS ? AND checkintime IS ? AND deposit IS ?
                  AND (SELECT COUNT(*) FROM customer WHERE number = ?) = 1
                """)) {
            StaySnapshot expected= update.expected();
            statement.setString(1, update.roomNumber());
            statement.setString(2, update.name());
            statement.setString(3, update.checkInTime());
            statement.setString(4, update.deposit().toPlainString());
            statement.setString(5, expected.documentNumber());
            statement.setString(6, expected.roomNumber());
            statement.setString(7, expected.name());
            statement.setString(8, expected.checkInTime());
            statement.setString(9, expected.deposit());
            statement.setString(10, expected.documentNumber());
            int changed= statement.executeUpdate();
            if (changed > 1) {
                throw new SQLException("Expected to update at most one guest.");
            }
            return changed == 1;
        }
    }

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
