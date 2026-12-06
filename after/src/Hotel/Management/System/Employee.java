package Hotel.Management.System;

import Hotel.ui.AppTheme;
import Hotel.ui.ScreenLayout;
import Hotel.controller.staff.EmployeeListController;
import Hotel.domain.staff.EmployeeDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcEmployeeRepository;
import Hotel.service.staff.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;

public class Employee extends JFrame implements EmployeeListController.View {
    private final String itemLabel;

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{
                    "Name", "Age", "Gender", "Job",
                    "Salary (dhs)", "Phone", "Email", "CIN"
            }, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JLabel status = new JLabel("Loading employees...");

    Employee() {
        this(false);
    }

    Employee(boolean managersOnly) {
        super(managersOnly ? "Manager Information" : "Employee Details");
        this.itemLabel = managersOnly ? "manager" : "employee";
        status.setText(managersOnly ? "Loading managers..." : "Loading employees...");

        ScreenLayout page = new ScreenLayout(getTitle());
        JTable table = new JTable(tableModel);
        table.getAccessibleContext().setAccessibleName(getTitle());
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {160, 65, 100, 160, 145, 150, 240, 155};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        page.body.add(AppTheme.tablePane(table));
        status.setFont(AppTheme.bodyFont());
        status.setForeground(AppTheme.MUTED);
        page.footer.add(status, BorderLayout.LINE_START);
        page.footer.add(ScreenLayout.action("Back", false, this::dispose), BorderLayout.LINE_END);
        page.open(this, 1000, 580);

        EmployeeService employees = new EmployeeService(
                new JdbcEmployeeRepository(new SqliteConnectionFactory(Path.of("hotel.db")))
        );
        new EmployeeListController(employees, this).load(managersOnly);
    }

    @Override
    public void showEmployees(List<EmployeeDetails> results) {
        tableModel.setRowCount(0);
        for (EmployeeDetails employee : results) {
            tableModel.addRow(new Object[]{
                    employee.name(), employee.age(), employee.gender(), employee.job(),
                    employee.salary(), employee.phone(), employee.email(), employee.aadhar()
            });
        }
        status.setText(results.isEmpty()
                ? "No " + itemLabel + "s found."
                : results.size() + " " + itemLabel + "(s)");
    }

    @Override
    public void showLoadFailure() {
        status.setText("The " + itemLabel + " list could not be loaded.");
        JOptionPane.showMessageDialog(
                this,
                "Could not load the " + itemLabel + " list. Check the database setup.",
                getTitle(),
                JOptionPane.ERROR_MESSAGE
        );
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Employee::new);
    }
}
