package Hotel.repository.staff;

import Hotel.domain.staff.EmployeeDetails;

import java.sql.SQLException;

public interface EmployeeRepository {
    void add(EmployeeDetails employee) throws SQLException;
}
