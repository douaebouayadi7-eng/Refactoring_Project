package Hotel.Management.System;

import Hotel.ui.AppTheme;
import Hotel.ui.ScreenLayout;
import javax.swing.*;
import java.awt.*;

public class Reception extends JFrame {
    Reception() {
        super("Hotel Reception");
        ScreenLayout page = new ScreenLayout("Reception");
        JPanel routes = new JPanel(new GridLayout(1, 3, AppTheme.GAP, 0));
        routes.setOpaque(false);
        routes.add(group("Guests", ScreenLayout.action("New Customer Form", true, CheckIn::new),
                ScreenLayout.action("Customer Info", false, CustomerInfo::new),
                ScreenLayout.action("Update Check-In Details", false, UpdateCI::new),
                ScreenLayout.action("Check Out", false, CheckOut::new)));
        routes.add(group("Rooms", ScreenLayout.action("Room", false, Room::new),
                ScreenLayout.action("Search Room", false, RoomSearch::new),
                ScreenLayout.action("Update Room Status", false, UpdateRS::new)));
        routes.add(group("Staff and transport", ScreenLayout.action("Department", false, Department::new),
                ScreenLayout.action("All Employee Info", false, Employee::new),
                ScreenLayout.action("Manager Info", false, Manager::new),
                ScreenLayout.action("Pick Up Service", false, PickUP::new)));
        page.body.add(ScreenLayout.scrollForm(routes));
        page.footer.add(ScreenLayout.action("Log Out", false, () -> System.exit(201)), BorderLayout.LINE_START);
        page.footer.add(ScreenLayout.action("Back", false, () -> {
            new Dashboard();
            dispose();
        }), BorderLayout.LINE_END);
        page.open(this, 1000, 580);
    }

    private static JPanel group(String title, JButton... buttons) {
        JPanel group = new JPanel(new BorderLayout());
        group.setBackground(AppTheme.SURFACE);
        group.setBorder(AppTheme.padding(AppTheme.GAP, 8));
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 10));
        actions.setOpaque(false);
        JLabel label = ScreenLayout.label(title);
        label.setFont(AppTheme.bodyFont().deriveFont(Font.BOLD));
        actions.add(label);
        for (JButton button : buttons) {
            button.setMargin(new Insets(7, 4, 7, 4));
            actions.add(button);
        }
        group.add(actions, BorderLayout.NORTH);
        return group;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Reception::new);
    }
}
