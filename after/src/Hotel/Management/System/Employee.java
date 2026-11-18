package Hotel.Management.System;

import Hotel.domain.staff.EmployeeDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcEmployeeRepository;
import Hotel.service.staff.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class Employee extends JFrame {
    private final boolean managersOnly;
    private final String itemLabel;

    private final EmployeeService employees = new EmployeeService(
            new JdbcEmployeeRepository(
                    new SqliteConnectionFactory(Path.of("hotel.db"))
            )
    );

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{
                    "Name", "Age", "Gender", "Job",
                    "Salary", "Phone", "Email", "Aadhar"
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
        this.managersOnly = managersOnly;
        this.itemLabel = managersOnly ? "manager" : "employee";
        status.setText(managersOnly ? "Loading managers..." : "Loading employees...");

        ImageIcon logo = new ImageIcon(
                getClass().getResource("/icon/favicon.png")
        );
        setIconImage(logo.getImage());

        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(new Color(3, 45, 48));
        setContentPane(panel);

        JLabel title = new JLabel(getTitle());
        title.setFont(new Font("Tahoma", Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        panel.add(title, BorderLayout.NORTH);

        JTable table = new JTable(tableModel);
        table.setRowHeight(25);
        table.setFont(new Font("Serif", Font.PLAIN, 14));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton back = new JButton("Back");
        back.addActionListener(event -> dispose());

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        status.setForeground(Color.WHITE);
        footer.add(status, BorderLayout.CENTER);
        footer.add(back, BorderLayout.EAST);
        panel.add(footer, BorderLayout.SOUTH);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1300, 600);
        setLocationRelativeTo(null);
        setVisible(true);

        loadEmployees();
    }

    private void loadEmployees() {
        new SwingWorker<List<EmployeeDetails>, Void>() {
            @Override
            protected List<EmployeeDetails> doInBackground() throws Exception {
                return managersOnly
                        ? employees.listManagers()
                        : employees.listEmployees();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }

                try {
                    List<EmployeeDetails> results = get();

                    for (EmployeeDetails employee : results) {
                        tableModel.addRow(new Object[]{
                                employee.name(),
                                employee.age(),
                                employee.gender(),
                                employee.job(),
                                employee.salary(),
                                employee.phone(),
                                employee.email(),
                                employee.aadhar()
                        });
                    }

                    status.setText(results.isEmpty()
                            ? "No " + itemLabel + "s found."
                            : results.size() + " " + itemLabel + "(s)");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showLoadFailure();
                } catch (ExecutionException exception) {
                    showLoadFailure();
                }
            }
        }.execute();
    }

    private void showLoadFailure() {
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
