package Hotel.repository.staff;

import Hotel.domain.staff.DepartmentDetails;

import java.sql.SQLException;
import java.util.List;

public interface DepartmentRepository {
    List<DepartmentDetails> findAll() throws SQLException;
}
