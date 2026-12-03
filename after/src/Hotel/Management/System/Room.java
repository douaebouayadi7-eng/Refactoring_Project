package Hotel.Management.System;

import Hotel.controller.room.RoomSearchController;
import Hotel.domain.room.RoomSummary;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
import Hotel.view.room.RoomTableModel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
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

public class Room extends JFrame implements RoomSearchController.View {
    private final RoomTableModel model= new RoomTableModel();
    private final JLabel status= new JLabel("Loading rooms...");
    private final JButton refresh= new JButton("Refresh");

    Room() {
        this(new RoomService(new SqliteConnectionFactory(Path.of("hotel.db")), new JdbcRoomRepository()));
    }

    // dependency injection
    Room(RoomService roomService) {
        ImageIcon logo= new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel= new JPanel();
        panel.setLayout(null);
        panel.setBounds(5,5,1290,590);
        panel.setBackground(new Color(3,45,48));
        add(panel);

        JLabel title= new JLabel("Room Details");
        title.setBounds(25,15,800,45);
        title.setFont(new Font("Tahoma",Font.BOLD,30));
        title.setForeground(Color.WHITE);
        panel.add(title);

        ImageIcon image= new ImageIcon(ClassLoader.getSystemResource("icon/roomm.png"));
        Image scaledImage= image.getImage().getScaledInstance(200,200,Image.SCALE_DEFAULT);
        JLabel illustration= new JLabel(new ImageIcon(scaledImage));
        illustration.setBounds(950,200,200,200);
        panel.add(illustration);

        JTable table= new JTable(model);
        table.setRowHeight(25);
        table.setBackground(new Color(3,45,48));
        table.setForeground(Color.WHITE);
        table.setFont(new Font("Serif",Font.BOLD,20));
        table.getTableHeader().setBackground(new Color(3,45,48));
        table.getTableHeader().setForeground(Color.WHITE);
        JScrollPane scrollPane= new JScrollPane(table);
        scrollPane.setBounds(25,80,850,390);
        scrollPane.getViewport().setBackground(new Color(3,45,48));
        panel.add(scrollPane);

        status.setBounds(25,475,850,25);
        status.setForeground(Color.WHITE);
        panel.add(status);

        var controller= new RoomSearchController(roomService, this);
        refresh.setFont(new Font("Tahoma",Font.BOLD,28));
        refresh.setBackground(Color.BLACK);
        refresh.setForeground(Color.WHITE);
        refresh.setBounds(420,515,180,50);
        // observer
        refresh.addActionListener(event -> controller.search(null, false));
        panel.add(refresh);

        JButton back= new JButton("Back");
        back.setFont(new Font("Tahoma",Font.BOLD,28));
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        back.setBounds(200,515,180,50);
        back.addActionListener(event -> dispose());
        panel.add(back);

        setUndecorated(true);
        setLayout(null);
        setLocation(475,85);
        setSize(1300,600);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setVisible(true);
        controller.search(null, false);
    }

    @Override
    public void setLoading(boolean loading) {
        refresh.setEnabled(!loading);
        if (loading) {
            model.setRooms(List.of());
            status.setText("Loading rooms...");
        }
    }

    @Override
    public void showRooms(List<RoomSummary> rooms) {
        model.setRooms(rooms);
        status.setText(rooms.isEmpty() ? "No rooms found." : rooms.size() + " room(s) found.");
    }

    @Override
    public void showLoadFailure() {
        model.setRooms(List.of());
        status.setText("Could not load rooms.");
        JOptionPane.showMessageDialog(this, "Could not load rooms. Check the database setup and try Refresh.",
                "Rooms", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Room::new);
    }
}
