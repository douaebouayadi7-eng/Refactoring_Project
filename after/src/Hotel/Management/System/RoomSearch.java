package Hotel.Management.System;

import Hotel.controller.room.RoomSearchController;
import Hotel.domain.room.RoomDetails;
import Hotel.domain.room.RoomSummary;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
import java.awt.Color;
import java.awt.Font;
import java.nio.file.Path;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class RoomSearch extends JFrame implements RoomSearchController.View {
    private final JCheckBox availableOnly= new JCheckBox("Only Display Available");
    private final JComboBox<String> bedType= new JComboBox<>();
    private final JButton search= new JButton("Search");
    private final JLabel status= new JLabel("Loading rooms...");
    private final DefaultTableModel model= new DefaultTableModel(
            new String[]{"Room Number", "Availability", "Price", "Clean Status", "Bed Type"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public RoomSearch() {
        this(new RoomService(new SqliteConnectionFactory(Path.of("hotel.db")), new JdbcRoomRepository()));
    }

    // dependency injection
    RoomSearch(RoomService roomService) {
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel = new JPanel();
        panel.setBounds(5, 5, 1290, 590);
        panel.setBackground(new Color(3,45,48));
        panel.setLayout(null);
        add(panel);

        JLabel searchRoom = new JLabel("Search for Room");
        searchRoom.setBounds(320, 11, 460, 90);
        searchRoom.setForeground(Color.WHITE);
        searchRoom.setFont(new Font("Tahoma", Font.BOLD, 40));
        panel.add(searchRoom);

        JLabel bedLabel= new JLabel("Room Bed Type:");
        bedLabel.setFont(new Font("Tahoma", Font.PLAIN, 16));
        bedLabel.setForeground(Color.WHITE);
        bedLabel.setBounds(100, 115, 120, 30);
        bedLabel.setLabelFor(bedType);
        panel.add(bedLabel);

        availableOnly.setFont(new Font("Tahoma", Font.PLAIN, 16));
        availableOnly.setBounds(550, 115, 240, 30);
        availableOnly.setForeground(Color.WHITE);
        availableOnly.setBackground(new Color(3,45,48));
        panel.add(availableOnly);

        bedType.addItem("All");
        RoomDetails.BED_TYPES.forEach(bedType::addItem);
        bedType.setBounds(230, 118, 200, 30);
        panel.add(bedType);

        JTable table= new JTable(model);
        table.setBackground(new Color(3,45,48));
        table.setRowHeight(28);
        table.setFont(new Font("Serif",Font.PLAIN,24));
        table.setForeground(Color.WHITE);
        table.getTableHeader().setBackground(new Color(3,45,48));
        table.getTableHeader().setForeground(Color.WHITE);

        JScrollPane scrollPane= new JScrollPane(table);
        scrollPane.getViewport().setBackground(new Color(3,45,48));
        scrollPane.setBounds(65, 175, 1100, 270);
        panel.add(scrollPane);

        status.setForeground(Color.WHITE);
        status.setBounds(65, 520, 1100, 30);
        panel.add(status);

        var controller= new RoomSearchController(roomService, this);
        search.setFont(new Font("Tahoma",Font.BOLD,25));
        search.setBounds(80, 454, 200, 50);
        search.setBackground(Color.BLACK);
        // observer
        search.addActionListener(event -> controller.search(
                bedType.getSelectedIndex() == 0 ? null : (String) bedType.getSelectedItem(), availableOnly.isSelected()));
        search.setForeground(Color.WHITE);
        panel.add(search);

        JButton back= new JButton("Back");
        back.setFont(new Font("Tahoma",Font.BOLD,25));
        back.setBounds(325, 454, 200, 50);
        back.addActionListener(event -> dispose());
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        panel.add(back);

        setUndecorated(true);
        setLayout(null);
        setSize( 1300, 600);
        setLocation(475,85);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setVisible(true);
        controller.search(null, false);
    }

    @Override
    public void setLoading(boolean loading) {
        search.setEnabled(!loading);
        bedType.setEnabled(!loading);
        availableOnly.setEnabled(!loading);
        if (loading) {
            model.setRowCount(0);
            status.setText("Loading rooms...");
        }
    }

    @Override
    public void showRooms(List<RoomSummary> rooms) {
        model.setRowCount(0);
        for (RoomSummary room : rooms) {
            model.addRow(new Object[]{room.roomNumber(), room.availability(), room.price(),
                    room.cleaningStatus(), room.bedType()});
        }
        status.setText(rooms.isEmpty() ? "No rooms found." : rooms.size() + " room(s) found.");
    }

    @Override
    public void showLoadFailure() {
        model.setRowCount(0);
        status.setText("Could not load rooms.");
        JOptionPane.showMessageDialog(this, "Could not load rooms. Check the database setup and try again.",
                "Room search", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(RoomSearch::new);
    }
}
