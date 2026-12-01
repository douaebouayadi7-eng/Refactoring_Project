package Hotel.service.staff;
import java.util.List;
import Hotel.auth.AuthService.AdminSession;
import Hotel.domain.staff.EmployeeDetails;
import Hotel.repository.staff.EmployeeRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.regex.Pattern;

public final class EmployeeService {
    private static final Pattern SALARY = Pattern.compile("[0-9]+(?:\\.[0-9]+)?");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9 ()-]+");
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@.]+");

    private final EmployeeRepository employees;

    public EmployeeService(EmployeeRepository employees) {
        this.employees = employees;
    }

    public void add(AdminSession session, EmployeeDetails employee) throws SQLException {
        AdminSession.requireActive(session);
        String name = required(employee.name(), "Name");
        String age = required(employee.age(), "Age");
        if (!isPositiveWholeNumber(age)) {
            throw new IllegalArgumentException("Age must be a positive whole number.");
        }
        String job = required(employee.job(), "Job");
        String salary = required(employee.salary(), "Salary");
        if (!SALARY.matcher(salary).matches() || new BigDecimal(salary).signum() <= 0) {
            throw new IllegalArgumentException("Salary must be a positive number, such as 3500 or 3500.50.");
        }
        String phone = required(employee.phone(), "Phone");
        if (!PHONE.matcher(phone).matches() || phone.chars().noneMatch(Character::isDigit)) {
            throw new IllegalArgumentException("Phone must contain digits. You may use +, spaces, parentheses or hyphens.");
        }
        String email = employee.email() == null ? "" : employee.email().strip();
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Enter an email in the form name@example.com or leave it blank.");
        }
        String aadhar = required(employee.aadhar(), "Aadhar");
        employees.add(new EmployeeDetails(name, age, employee.gender(), job, salary, phone, email, aadhar));
    }

    private static boolean isPositiveWholeNumber(String value) {
        try {
            return value.matches("[0-9]+") && Integer.parseInt(value) > 0;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.strip();
    }

    public List<EmployeeDetails> listEmployees() throws SQLException {
        return employees.findAll();
    }
    public List<EmployeeDetails> listManagers() throws SQLException {
        return employees.findAll().stream()
                .filter(employee -> "Manager".equals(employee.job()))
                .toList();
    }
}
