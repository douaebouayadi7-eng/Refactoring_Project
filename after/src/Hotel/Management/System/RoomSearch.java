package Hotel.Management.System;

import Hotel.controller.room.RoomSearchController;
import Hotel.domain.room.RoomDetails;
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
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;

public class RoomSearch extends JFrame implements RoomSearchController.View {
    private final JCheckBox availableOnly= new JCheckBox("Only Display Available");
    private final JComboBox<String> bedType= new JComboBox<>();
    private final JButton search= AppTheme.button("Search", true);
    private final JLabel status= new JLabel("Loading rooms...");
    private final RoomTableModel model= new RoomTableModel();

    public RoomSearch() {
        this(new RoomService(new SqliteConnectionFactory(Path.of("hotel.db")), new JdbcRoomRepository()));
    }

    // dependency injection
    RoomSearch(RoomService roomService) {
        super("Search for Room");
        ScreenLayout page= new ScreenLayout(getTitle());
        JPanel filters= new JPanel(new FlowLayout(FlowLayout.LEADING, AppTheme.GAP, 0));
        filters.setOpaque(false);
        JLabel bedLabel= ScreenLayout.label("Room Bed Type:");
        bedLabel.setLabelFor(bedType);
        bedLabel.setDisplayedMnemonic(KeyEvent.VK_T);
        bedType.setFont(AppTheme.bodyFont());
        bedType.addItem("All");
        RoomDetails.BED_TYPES.forEach(bedType::addItem);
        availableOnly.setFont(AppTheme.bodyFont());
        availableOnly.setForeground(AppTheme.INK);
        availableOnly.setOpaque(false);
        availableOnly.setMnemonic(KeyEvent.VK_A);
        filters.add(bedLabel);
        filters.add(bedType);
        filters.add(availableOnly);
        page.body.add(filters, BorderLayout.NORTH);

        JTable table= new JTable(model);
        table.getAccessibleContext().setAccessibleName("Room search results");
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
        search.setMnemonic(KeyEvent.VK_S);
        // observer
        search.addActionListener(event -> controller.search(
                bedType.getSelectedIndex() == 0 ? null : (String) bedType.getSelectedItem(), availableOnly.isSelected()));
        JButton back= ScreenLayout.action("Back", false, this::dispose);
        back.setMnemonic(KeyEvent.VK_B);
        JPanel actions= new JPanel(new FlowLayout(FlowLayout.TRAILING, AppTheme.GAP, 0));
        actions.setOpaque(false);
        actions.add(search);
        actions.add(back);
        page.footer.add(actions, BorderLayout.LINE_END);
        getRootPane().setDefaultButton(search);
        page.open(this, 1000, 600);
        controller.search(null, false);
    }

    @Override
    public void setLoading(boolean loading) {
        search.setEnabled(!loading);
        bedType.setEnabled(!loading);
        availableOnly.setEnabled(!loading);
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
        JOptionPane.showMessageDialog(this, "Could not load rooms. Check the database setup and try again.",
                "Room search", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(RoomSearch::new);
    }
}
