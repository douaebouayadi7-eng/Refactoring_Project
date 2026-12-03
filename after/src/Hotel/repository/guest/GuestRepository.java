package Hotel.repository.guest;

import Hotel.domain.guest.Guest;
import Hotel.domain.guest.GuestSummary;
import Hotel.domain.guest.StayDetails;
import Hotel.domain.guest.StaySnapshot;
import Hotel.domain.guest.StayUpdate;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// repository: the service handles the connection
public interface GuestRepository {
    List<GuestSummary> findAll(Connection connection) throws SQLException;

    boolean existsByDocumentNumber(Connection connection, String documentNumber) throws SQLException;
    void add(Connection connection, Guest guest) throws SQLException;
    List<String> findActiveDocumentNumbers(Connection connection) throws SQLException;
    StayDetails findStay(Connection connection, String documentNumber) throws SQLException;
    StayDetails removeStay(Connection connection, String documentNumber) throws SQLException;
    StaySnapshot findSnapshot(Connection connection, String documentNumber) throws SQLException;
    boolean updateIfUnchanged(Connection connection, StayUpdate update) throws SQLException;
}
