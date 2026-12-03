package Hotel.Management.System;

import Hotel.controller.guest.GuestListController;
import Hotel.domain.guest.GuestSummary;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import Hotel.view.guest.GuestTableModel;
import java.awt.Color;
import java.awt.Font;
import java.nio.file.Path;
import java.util.List;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

public class CustomerInfo extends JFrame implements GuestListController.View {
    private final GuestTableModel model= new GuestTableModel();
    private final JLabel status= new JLabel("Loading guests...");
    private final JButton refresh= new JButton("Refresh");

    public CustomerInfo() {
        this(new StayService(new SqliteConnectionFactory(Path.of("hotel.db")),
                new JdbcGuestRepository(), new JdbcRoomRepository()));
    }

    // dependency injection
    CustomerInfo(StayService stays) {
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel = new JPanel();
        panel.setBackground(new Color(3,45,48));
        panel.setBounds(5, 5, 1290, 590);
        panel.setLayout(null);
        add(panel);

        JLabel  title = new JLabel("Customer Information");
        title.setBounds(400, 11, 460, 90);
        title.setFont(new Font("Tahoma", Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        panel.add(title);

        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setFont(new Font("Serif",Font.PLAIN,17));
        table.setForeground(Color.WHITE);
        table.setBackground(new Color(3,45,48));
        table.getTableHeader().setBackground(new Color(3,45,48));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int column= 0; column < model.getColumnCount(); column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(150);
        }
        table.getColumnModel().getColumn(6).setPreferredWidth(200);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBounds(50, 130, 1190, 300);
        scrollPane.getViewport().setBackground(new Color(3,45,48));
        panel.add(scrollPane);

        status.setBounds(50,445,1190,25);
        status.setForeground(Color.WHITE);
        panel.add(status);

        var controller= new GuestListController(stays, this);
        refresh.setFont(new Font("Tahoma",Font.BOLD,25));
        refresh.setBounds(620,480,180,50);
        refresh.setBackground(Color.BLACK);
        refresh.setForeground(Color.WHITE);
        // observer
        refresh.addActionListener(event -> controller.load());
        panel.add(refresh);

        JButton back= new JButton("Back");
        back.setFont(new Font("Tahoma",Font.BOLD,25));
        back.setBounds(400,480,180,50);
        back.addActionListener(event -> dispose());
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        panel.add(back);

        setUndecorated(true);
        setLayout(null);
        setSize(1300, 600);
        setLocation(475, 85);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setVisible(true);
        controller.load();
    }

    @Override
    public void setLoading(boolean loading) {
        refresh.setEnabled(!loading);
        if (loading) {
            model.setGuests(List.of());
            status.setText("Loading guests...");
        }
    }

    @Override
    public void showGuests(List<GuestSummary> guests) {
        model.setGuests(guests);
        status.setText(guests.isEmpty() ? "No guests are currently checked in." : guests.size() + " guest(s) found.");
    }

    @Override
    public void showLoadFailure() {
        model.setGuests(List.of());
        status.setText("Could not load guests.");
        JOptionPane.showMessageDialog(this, "Could not load guests. Check the database setup and try Refresh.",
                "Customer information", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CustomerInfo::new);
    }
}
