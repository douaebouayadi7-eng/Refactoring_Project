package Hotel.Management.System;

import Hotel.controller.staff.PickupController;
import Hotel.domain.staff.DriverDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcDriverRepository;

import Hotel.ui.AppTheme;
import Hotel.ui.ScreenLayout;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class PickUP extends JFrame implements PickupController.View {
    private final JComboBox<String> cars = new JComboBox<>(new String[]{"All"});
    private final JButton search = AppTheme.button("Search", true);
    private final JLabel status = ScreenLayout.label("Loading available drivers...");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Driver name", "Age", "Gender", "Contact no.", "Car company", "Car name", "Available", "Location"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public PickUP() {
        super("Pick Up Service");
        ScreenLayout page = new ScreenLayout(getTitle());
        var drivers = new JdbcDriverRepository(new SqliteConnectionFactory(Path.of("hotel.db")));
        var controller = new PickupController(drivers, this);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        filters.setOpaque(false);
        JLabel label = ScreenLayout.label("Type of car");
        label.setLabelFor(cars);
        cars.setFont(AppTheme.bodyFont());
        cars.setPrototypeDisplayValue("Mercedes-Benz");
        filters.add(label);
        filters.add(cars);
        filters.add(search);
        search.addActionListener(event -> controller.search(
                cars.getSelectedIndex() == 0 ? null : (String) cars.getSelectedItem()));
        page.body.add(filters, BorderLayout.NORTH);
        JTable table = new JTable(model);
        table.getAccessibleContext().setAccessibleName("Available drivers");
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {165, 60, 95, 160, 155, 145, 110, 160};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        page.body.add(AppTheme.tablePane(table));
        page.footer.add(status, BorderLayout.LINE_START);
        page.footer.add(ScreenLayout.action("Back", false, this::dispose), BorderLayout.LINE_END);
        page.open(this, 1000, 580);
        controller.open();
    }

    @Override
    public void setLoading(boolean loading) {
        search.setEnabled(!loading);
        cars.setEnabled(!loading);
        if (loading) status.setText("Loading available drivers...");
    }

    @Override
    public void showDrivers(List<DriverDetails> drivers, boolean populateCarChoices) {
        model.setRowCount(0);
        status.setText(drivers.isEmpty() ? "No available drivers found."
                : drivers.size() + (drivers.size() == 1 ? " available driver" : " available drivers"));
        for (var driver : drivers) {
            model.addRow(new Object[]{driver.name(), driver.age(), driver.gender(), driver.phone(),
                    driver.carCompany(), driver.carName(), driver.available(), driver.location()});
            if (populateCarChoices && driver.carName() != null) {
                cars.addItem(driver.carName());
            }
        }
    }

    @Override
    public void showLoadFailure() {
        status.setText("Available drivers could not be loaded.");
        JOptionPane.showMessageDialog(this, "Could not load available drivers. Check the database setup.",
                "Pick Up Service", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(PickUP::new);
    }
}
