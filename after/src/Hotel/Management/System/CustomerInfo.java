package Hotel.Management.System;

import Hotel.controller.guest.GuestListController;
import Hotel.domain.guest.GuestSummary;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import Hotel.ui.AppTheme;
import Hotel.ui.ScreenLayout;
import Hotel.view.guest.GuestTableModel;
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

public class CustomerInfo extends JFrame implements GuestListController.View {
    private final GuestTableModel model= new GuestTableModel();
    private final JLabel status= new JLabel("Loading guests...");
    private final JButton refresh= AppTheme.button("Refresh", true);

    public CustomerInfo() {
        this(new StayService(new SqliteConnectionFactory(Path.of("hotel.db")),
                new JdbcGuestRepository(), new JdbcRoomRepository()));
    }

    // dependency injection
    CustomerInfo(StayService stays) {
        super("Customer Information");
        ScreenLayout page= new ScreenLayout(getTitle());
        JTable table = new JTable(model);
        table.getAccessibleContext().setAccessibleName("Customer information");
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths= {140,150,210,110,160,120,250,140};
        for (int column= 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
        DefaultTableCellRenderer amount= new DefaultTableCellRenderer();
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(7).setCellRenderer(amount);
        page.body.add(AppTheme.tablePane(table));
        status.setFont(AppTheme.bodyFont());
        status.setForeground(AppTheme.MUTED);
        page.footer.add(status, BorderLayout.LINE_START);

        var controller= new GuestListController(stays, this);
        refresh.setMnemonic(KeyEvent.VK_R);
        // observer
        refresh.addActionListener(event -> controller.load());
        JButton back= ScreenLayout.action("Back", false, this::dispose);
        back.setMnemonic(KeyEvent.VK_B);
        JPanel actions= new JPanel(new FlowLayout(FlowLayout.TRAILING, AppTheme.GAP, 0));
        actions.setOpaque(false);
        actions.add(refresh);
        actions.add(back);
        page.footer.add(actions, BorderLayout.LINE_END);
        page.open(this, 1000, 600);
        controller.load();
    }

    @Override
    public void setLoading(boolean loading) {
        refresh.setEnabled(!loading);
        if (loading) {
            model.setGuests(List.of());
            status.setForeground(AppTheme.MUTED);
            status.setText("Loading guests...");
        }
    }

    @Override
    public void showGuests(List<GuestSummary> guests) {
        model.setGuests(guests);
        status.setForeground(AppTheme.MUTED);
        status.setText(guests.isEmpty() ? "No guests are currently checked in." : guests.size() + " guest(s) found.");
    }

    @Override
    public void showLoadFailure() {
        model.setGuests(List.of());
        status.setForeground(AppTheme.ERROR);
        status.setText("Could not load guests.");
        JOptionPane.showMessageDialog(this, "Could not load guests. Check the database setup and try Refresh.",
                "Customer information", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CustomerInfo::new);
    }
}
