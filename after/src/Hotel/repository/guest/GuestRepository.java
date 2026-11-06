package Hotel.repository.guest;

import Hotel.domain.guest.Guest;
import java.sql.Connection;
import java.sql.SQLException;

/** Callers own the connection and its transaction; implementations must not close it. */
public interface GuestRepository {
    boolean existsByDocumentNumber(Connection connection, String documentNumber) throws SQLException;

    void add(Connection connection, Guest guest) throws SQLException;
}
