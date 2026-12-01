package Hotel.repository.staff;

import Hotel.domain.staff.EmployeeDetails;

import java.sql.SQLException;

import java.util.List;

public interface EmployeeRepository {
    void add(EmployeeDetails employee) throws SQLException;
    List<EmployeeDetails> findAll() throws SQLException;
}
