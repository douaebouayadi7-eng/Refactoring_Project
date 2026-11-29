package Hotel.repository.staff;

import Hotel.domain.staff.DriverDetails;

import java.sql.SQLException;
import java.util.List;

public interface DriverRepository {
    void add(DriverDetails driver) throws SQLException;

    // A null car name requests all available drivers.
    List<DriverDetails> findAvailable(String carName) throws SQLException;
}
