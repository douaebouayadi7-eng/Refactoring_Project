package Hotel.repository.staff;

import Hotel.domain.staff.DepartmentDetails;
import Hotel.infrastructure.db.ConnectionFactory;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class JdbcDepartmentRepository implements DepartmentRepository {
    private final ConnectionFactory connections;

    public JdbcDepartmentRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    @Override
    public List<DepartmentDetails> findAll() throws SQLException {
        var departments = new ArrayList<DepartmentDetails>();
        try (var connection = connections.open();
             var statement = connection.prepareStatement("SELECT department, budget FROM department");
             var rows = statement.executeQuery()) {
            while (rows.next()) {
                departments.add(new DepartmentDetails(rows.getString("department"), rows.getString("budget")));
            }
        }
        return departments;
    }
}
