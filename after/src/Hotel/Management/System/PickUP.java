package Hotel.Management.System;

import Hotel.controller.staff.PickupController;
import Hotel.domain.staff.DriverDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcDriverRepository;

import java.awt.Choice;
import java.awt.Color;
import java.awt.Font;
import java.nio.file.Path;
import java.util.List;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class PickUP extends JFrame implements PickupController.View {
    private final Choice cars = new Choice();
    private final JButton search = new JButton("Search");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"name", "age", "gender", "phone", "carc", "carn", "avl", "loc"}, 0);

    public PickUP() {
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel = new JPanel();
        panel.setBounds(5, 5, 1290, 590);
        panel.setBackground(new Color(3,45,48));
        panel.setLayout(null);
        add(panel);

        JLabel title = new JLabel("Pick Up Service");
        title.setBounds(450, 11, 400, 90);
        title.setFont(new Font("Tahoma", Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        panel.add(title);

        JLabel toc=new JLabel("Type of Car:");
        toc.setFont(new Font("Tahoma", Font.BOLD, 20));
        toc.setForeground(Color.WHITE);
        toc.setBounds(75, 100, 125, 30);
        panel.add(toc);

        cars.setBounds(228, 105, 200, 30);
        cars.setFont(new Font("Tahoma", Font.BOLD, 18));
        cars.setBackground(new Color(3,45,48));
        cars.setForeground(Color.WHITE);
        cars.add("All");
        panel.add(cars);

        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setFont(new Font("Tahoma",Font.PLAIN,18));
        table.setBounds(50, 180, 1180, 250);
        table.setRowHeight(35);
        table.setForeground(Color.WHITE);
        table.setBackground(new Color(3,45,48));
        table.getTableHeader().setBackground(new Color(3,45,48));
        table.getTableHeader().setForeground(new Color(3,45,48));
        panel.add(table);

        JScrollPane scrollPane = new JScrollPane();
        scrollPane.setViewportView(table);  
        scrollPane.setBackground(new Color(3,45,48)); 
        scrollPane.setBounds(45, 180, 1180, 250);
        panel.add(scrollPane);

        JLabel driverName=new JLabel("Driver Name");
        driverName.setFont(new Font("Tahoma", Font.BOLD, 20));
        driverName.setForeground(Color.WHITE);
        driverName.setBounds(50, 140, 200, 30);
        panel.add(driverName);

        JLabel driverAge=new JLabel("Age");
        driverAge.setFont(new Font("Tahoma", Font.BOLD, 20));
        driverAge.setForeground(Color.WHITE);
        driverAge.setBounds(220, 140, 100, 30);
        panel.add(driverAge);

        JLabel driverGender=new JLabel("Gender");
        driverGender.setFont(new Font("Tahoma", Font.BOLD, 20));
        driverGender.setForeground(Color.WHITE);
        driverGender.setBounds(350, 140, 150, 30);
        panel.add(driverGender);

        JLabel contact=new JLabel("Contact No");;
        contact.setFont(new Font("Tahoma", Font.BOLD, 20));
        contact.setForeground(Color.WHITE);
        contact.setBounds(498, 140, 200, 30);
        panel.add(contact);

        JLabel driverCar=new JLabel("Car Company");
        driverCar.setFont(new Font("Tahoma", Font.BOLD, 20));
        driverCar.setForeground(Color.WHITE);
        driverCar.setBounds(645, 140, 200, 30);
        panel.add(driverCar);

        JLabel carName=new JLabel("Car Name");
        carName.setFont(new Font("Tahoma", Font.BOLD, 20));
        carName.setForeground(Color.WHITE);
        carName.setBounds(800, 140, 200, 30);
        panel.add(carName);

        JLabel available=new JLabel("Available");
        available.setFont(new Font("Tahoma", Font.BOLD, 20));
        available.setForeground(Color.WHITE);
        available.setBounds(950, 140, 200, 30);
        panel.add(available);

        JLabel location=new JLabel("Location");
        location.setFont(new Font("Tahoma", Font.BOLD, 20));
        location.setForeground(Color.WHITE);
        location.setBounds(1090, 140, 200, 30);
        panel.add(location);

        JLabel note=new JLabel("Note: Only Available Drivers are shown in the above table");
        note.setFont(new Font("Tahoma", Font.ITALIC, 16));
        note.setForeground(Color.RED);       
        note.setBounds(50, 520, 450, 30);
        panel.add(note);

        var drivers = new JdbcDriverRepository(new SqliteConnectionFactory(Path.of("hotel.db")));
        var controller = new PickupController(drivers, this);
        search.setFont(new Font("Tahoma", Font.BOLD, 28));
        search.setBackground(Color.BLACK);
        search.setForeground(Color.WHITE);
        search.setBounds(90, 445, 200, 50);
        search.addActionListener(event -> controller.search(
                cars.getSelectedIndex() == 0 ? null : cars.getSelectedItem()));
        panel.add(search);

        JButton back=new JButton("Back");
        back.setFont(new Font("Tahoma", Font.BOLD, 28));
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        back.addActionListener(event -> dispose());
        back.setBounds(320, 445, 200, 50);
        panel.add(back);

        setUndecorated(true);
        setLayout(null);
        setSize( 1300, 600);
        setLocation(475,85);
        setVisible(true);
        controller.open();
    }

    @Override
    public void setLoading(boolean loading) {
        search.setEnabled(!loading);
    }

    @Override
    public void showDrivers(List<DriverDetails> drivers, boolean populateCarChoices) {
        model.setRowCount(0);
        for (var driver : drivers) {
            model.addRow(new Object[]{driver.name(), driver.age(), driver.gender(), driver.phone(),
                    driver.carCompany(), driver.carName(), driver.available(), driver.location()});
            if (populateCarChoices && driver.carName() != null) {
                cars.add(driver.carName());
            }
        }
    }

    @Override
    public void showLoadFailure() {
        JOptionPane.showMessageDialog(this, "Could not load available drivers. Check the database setup.",
                "Pick Up Service", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(PickUP::new);
    }
}
