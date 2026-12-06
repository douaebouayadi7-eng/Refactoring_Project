package Hotel.Management.System;

import Hotel.controller.staff.DepartmentListController;
import Hotel.domain.staff.DepartmentDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcDepartmentRepository;
import Hotel.ui.AppTheme;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.List;

public class Department extends JFrame implements DepartmentListController.View {
    private final DefaultTableModel tableModel = new DefaultTableModel(new String[]{"Department", "Budget (dhs)"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel status = new JLabel("Loading departments...");

    Department() {
        super("Departments");
        setIconImage(AppTheme.icon("favicon.png").getImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(AppTheme.CANVAS);
        setContentPane(page);

        JPanel header = new JPanel(new BorderLayout(AppTheme.GAP, 0));
        header.setBackground(AppTheme.TEAL);
        header.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        header.add(AppTheme.heading("Departments"), BorderLayout.WEST);
        Image coin = AppTheme.icon("Coin.png").getImage().getScaledInstance(48, 48, Image.SCALE_SMOOTH);
        header.add(new JLabel(new ImageIcon(coin)), BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);

        JTable table = new JTable(tableModel);
        table.getAccessibleContext().setAccessibleName("Department budgets");
        DefaultTableCellRenderer amount = new DefaultTableCellRenderer();
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(1).setCellRenderer(amount);
        JPanel body = new JPanel(new BorderLayout(0, AppTheme.GAP));
        body.setOpaque(false);
        body.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        body.add(AppTheme.tablePane(table), BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);

        JButton back = AppTheme.button("Back", false);
        back.setMnemonic(KeyEvent.VK_B);
        back.addActionListener(event -> dispose());
        JPanel footer = new JPanel(new BorderLayout(AppTheme.GAP, 0));
        footer.setOpaque(false);
        status.setFont(AppTheme.bodyFont());
        status.setForeground(AppTheme.MUTED);
        footer.add(status, BorderLayout.CENTER);
        footer.add(back, BorderLayout.LINE_END);
        body.add(footer, BorderLayout.SOUTH);

        Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(880, desktop.width), Math.min(540, desktop.height));
        setLocationRelativeTo(null);
        setVisible(true);

        var connections = new SqliteConnectionFactory(Path.of("hotel.db"));
        new DepartmentListController(new JdbcDepartmentRepository(connections), this).load();
    }

    @Override
    public void showDepartments(List<DepartmentDetails> departments) {
        tableModel.setRowCount(0);
        for (DepartmentDetails department : departments) {
            tableModel.addRow(new Object[]{department.name(), department.budget()});
        }
        status.setText(departments.isEmpty() ? "No departments found."
                : departments.size() + (departments.size() == 1 ? " department" : " departments"));
    }

    @Override
    public void showLoadFailure() {
        status.setForeground(AppTheme.ERROR);
        status.setText("Departments could not be loaded.");
        JOptionPane.showMessageDialog(this, "Could not load departments. Check the database setup.",
                getTitle(), JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Department::new);
    }
}
