package Hotel.repository.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.StayDetails;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Callers own the connection and its transaction; implementations must not close it. */
public interface GuestRepository {
    boolean existsByDocumentNumber(Connection connection, String documentNumber) throws SQLException;
    void add(Connection connection, Guest guest) throws SQLException;
    List<String> findActiveDocumentNumbers(Connection connection) throws SQLException;
    StayDetails findStay(Connection connection, String documentNumber) throws SQLException;
    StayDetails removeStay(Connection connection, String documentNumber) throws SQLException;
}
