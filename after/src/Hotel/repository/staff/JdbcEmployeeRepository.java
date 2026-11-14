package Hotel.repository.staff;

import Hotel.domain.staff.EmployeeDetails;
import Hotel.infrastructure.db.ConnectionFactory;

import java.sql.SQLException;

public final class JdbcEmployeeRepository implements EmployeeRepository {
    private final ConnectionFactory connections;

    public JdbcEmployeeRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    @Override
    public void add(EmployeeDetails employee) throws SQLException {
        String sql = """
                INSERT INTO employee (name, age, gender, job, salary, phone, email, aadhar_card)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (var connection = connections.open();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, employee.name());
            statement.setString(2, employee.age());
            statement.setString(3, employee.gender());
            statement.setString(4, employee.job());
            statement.setString(5, employee.salary());
            statement.setString(6, employee.phone());
            statement.setString(7, employee.email());
            statement.setString(8, employee.aadhar());
            statement.executeUpdate();
        }
    }
}
