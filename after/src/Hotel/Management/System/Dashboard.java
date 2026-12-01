package Hotel.Management.System;

import Hotel.ui.AppTheme;
import Hotel.ui.ScreenLayout;
import javax.swing.*;
import java.awt.*;

public class Dashboard extends JFrame {
    Dashboard() {
        super("Hotel Management System");
        ScreenLayout page = new ScreenLayout("Hotel Management System");
        Image hotel = AppTheme.icon("Dashboard.gif").getImage().getScaledInstance(640, 320, Image.SCALE_DEFAULT);
        page.body.add(new JLabel(new ImageIcon(hotel)), BorderLayout.CENTER);
        JPanel routes = new JPanel(new GridLayout(1, 2, AppTheme.GAP, 0));
        routes.setOpaque(false);
        routes.add(ScreenLayout.action("RECEPTION", true, () -> {
            new Reception();
            dispose();
        }));
        routes.add(ScreenLayout.action("ADMIN", true, () -> {
            new Login2();
            dispose();
        }));
        page.footer.add(routes);
        page.open(this, 880, 560);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Dashboard::new);
    }
}
