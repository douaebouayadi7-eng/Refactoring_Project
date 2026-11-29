package Hotel.repository.staff;

import Hotel.domain.staff.DriverDetails;
import Hotel.infrastructure.db.ConnectionFactory;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class JdbcDriverRepository implements DriverRepository {
    private final ConnectionFactory connections;

    public JdbcDriverRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    @Override
    public void add(DriverDetails driver) throws SQLException {
        String sql = """
                INSERT INTO driver (name, age, gender, phone, carc, carn, avl, loc)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql)) {
            statement.setString(1, driver.name());
            statement.setString(2, driver.age());
            statement.setString(3, driver.gender());
            statement.setString(4, driver.phone());
            statement.setString(5, driver.carCompany());
            statement.setString(6, driver.carName());
            statement.setString(7, driver.available());
            statement.setString(8, driver.location());
            statement.executeUpdate();
        }
    }

    @Override
    public List<DriverDetails> findAvailable(String carName) throws SQLException {
        String sql = "SELECT name, age, gender, phone, carc, carn, avl, loc FROM driver WHERE avl = 'Yes'";
        if (carName != null) {
            sql += " AND carn = ?";
        }
        var drivers = new ArrayList<DriverDetails>();
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql)) {
            if (carName != null) {
                statement.setString(1, carName);
            }
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    drivers.add(new DriverDetails(rows.getString("name"), rows.getString("age"),
                            rows.getString("gender"), rows.getString("phone"), rows.getString("carc"),
                            rows.getString("carn"), rows.getString("avl"), rows.getString("loc")));
                }
            }
        }
        return drivers;
    }
}
