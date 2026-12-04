package Hotel.Management.System;

import Hotel.ui.AppTheme;
import Hotel.ui.ScreenLayout;
import javax.swing.*;
import java.awt.*;

public class Splash extends JFrame {
    Splash() {
        super("Vivek's Hotel Management System");
        ScreenLayout page = new ScreenLayout("Hotel Management System");
        Image loading = AppTheme.icon("Loading1.gif").getImage().getScaledInstance(480, 300, Image.SCALE_DEFAULT);
        page.body.add(new JLabel(new ImageIcon(loading)));
        page.footer.add(ScreenLayout.label("Loading..."));
        page.open(this, 700, 530);
        Timer timer = new Timer(5000, event -> {
            if (isShowing()) {
                new Login();
                dispose();
            }
        });
        timer.setRepeats(false);
        timer.start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Splash::new);
    }
}
