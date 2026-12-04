package Hotel.Management.System;

import Hotel.controller.room.RoomSearchController;
import Hotel.domain.room.RoomSummary;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
import Hotel.ui.AppTheme;
import Hotel.ui.ScreenLayout;
import Hotel.view.room.RoomTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;

public class Room extends JFrame implements RoomSearchController.View {
    private final RoomTableModel model= new RoomTableModel();
    private final JLabel status= new JLabel("Loading rooms...");
    private final JButton refresh= AppTheme.button("Refresh", true);

    Room() {
        this(new RoomService(new SqliteConnectionFactory(Path.of("hotel.db")), new JdbcRoomRepository()));
    }

    // dependency injection
    Room(RoomService roomService) {
        super("Room Details");
        ScreenLayout page= new ScreenLayout(getTitle());
        JTable table= new JTable(model);
        table.getAccessibleContext().setAccessibleName("Room details");
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths= {180,160,140,160,200};
        for (int column= 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
        DefaultTableCellRenderer amount= new DefaultTableCellRenderer();
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(2).setCellRenderer(amount);
        page.body.add(AppTheme.tablePane(table));
        status.setFont(AppTheme.bodyFont());
        status.setForeground(AppTheme.MUTED);
        page.footer.add(status, BorderLayout.LINE_START);

        var controller= new RoomSearchController(roomService, this);
        refresh.setMnemonic(KeyEvent.VK_R);
        // observer
        refresh.addActionListener(event -> controller.search(null, false));
        JButton back= ScreenLayout.action("Back", false, this::dispose);
        back.setMnemonic(KeyEvent.VK_B);
        JPanel actions= new JPanel(new FlowLayout(FlowLayout.TRAILING, AppTheme.GAP, 0));
        actions.setOpaque(false);
        actions.add(refresh);
        actions.add(back);
        page.footer.add(actions, BorderLayout.LINE_END);
        page.open(this, 1000, 600);
        controller.search(null, false);
    }

    @Override
    public void setLoading(boolean loading) {
        refresh.setEnabled(!loading);
        if (loading) {
            model.setRooms(List.of());
            status.setForeground(AppTheme.MUTED);
            status.setText("Loading rooms...");
        }
    }

    @Override
    public void showRooms(List<RoomSummary> rooms) {
        model.setRooms(rooms);
        status.setForeground(AppTheme.MUTED);
        status.setText(rooms.isEmpty() ? "No rooms found." : rooms.size() + " room(s) found.");
    }

    @Override
    public void showLoadFailure() {
        model.setRooms(List.of());
        status.setForeground(AppTheme.ERROR);
        status.setText("Could not load rooms.");
        JOptionPane.showMessageDialog(this, "Could not load rooms. Check the database setup and try Refresh.",
                "Rooms", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Room::new);
    }
}
