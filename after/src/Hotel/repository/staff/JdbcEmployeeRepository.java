package Hotel.repository.staff;
import java.util.ArrayList;
import java.util.List;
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
    @Override
    public List<EmployeeDetails> findAll() throws SQLException {
        String sql = """
            SELECT name, age, gender, job, salary, phone, email, aadhar_card
            FROM employee
            ORDER BY name, aadhar_card
            """;

        List<EmployeeDetails> employees = new ArrayList<>();

        try (var connection = connections.open();
             var statement = connection.prepareStatement(sql);
             var result = statement.executeQuery()) {

            while (result.next()) {
                employees.add(new EmployeeDetails(
                        result.getString("name"),
                        result.getString("age"),
                        result.getString("gender"),
                        result.getString("job"),
                        result.getString("salary"),
                        result.getString("phone"),
                        result.getString("email"),
                        result.getString("aadhar_card")
                ));
            }

        }
        return List.copyOf(employees);
    }
}
