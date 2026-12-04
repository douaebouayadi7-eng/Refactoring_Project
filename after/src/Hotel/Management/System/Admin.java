package Hotel.Management.System;

import Hotel.auth.AuthService.AdminSession;
import Hotel.ui.AppTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class Admin extends JFrame {
    private final AdminSession session;

    Admin(AdminSession session) {
        super("Hotel Admin");
        this.session = AdminSession.requireActive(session);
        setIconImage(AppTheme.icon("favicon.png").getImage());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                session.end();
            }
        });

        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(AppTheme.CANVAS);
        setContentPane(page);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.TEAL);
        header.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        header.add(AppTheme.heading("Hotel Admin"), BorderLayout.LINE_START);
        page.add(header, BorderLayout.NORTH);

        JPanel actions = new JPanel(new GridLayout(1, 3, AppTheme.GAP, 0));
        actions.setOpaque(false);
        actions.add(actionCard("Add Employee", "employees.png", KeyEvent.VK_E, () -> new AddEmployee(session)));
        actions.add(actionCard("Add Room", "room1.png", KeyEvent.VK_R, () -> new AddRoom(session)));
        actions.add(actionCard("Add Drivers", "driver1.png", KeyEvent.VK_D, () -> new AddDriver(session)));

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        GridBagConstraints placement = new GridBagConstraints();
        placement.weightx = 1;
        placement.fill = GridBagConstraints.HORIZONTAL;
        center.add(actions, placement);
        page.add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        footer.add(button("Logout", false, KeyEvent.VK_L, () -> {
            session.end();
            System.out.println("Exiting with code 201");
            System.exit(201);
        }), BorderLayout.LINE_START);
        footer.add(button("Back", false, KeyEvent.VK_B, () -> {
            session.end();
            new Dashboard();
            dispose();
        }), BorderLayout.LINE_END);
        page.add(footer, BorderLayout.SOUTH);

        pack();
        setMinimumSize(getSize());
        Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(880, desktop.width), Math.min(540, desktop.height));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private JPanel actionCard(String text, String imageName, int mnemonic, Runnable action) {
        JPanel card = new JPanel(new BorderLayout(0, AppTheme.GAP));
        card.setBackground(AppTheme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(AppTheme.LINE),
                AppTheme.padding(AppTheme.MARGIN, AppTheme.GAP)));
        Image image = AppTheme.icon(imageName).getImage().getScaledInstance(88, 88, Image.SCALE_SMOOTH);
        card.add(new JLabel(new ImageIcon(image)), BorderLayout.CENTER);
        card.add(button(text, true, mnemonic, action), BorderLayout.SOUTH);
        return card;
    }

    private JButton button(String text, boolean primary, int mnemonic, Runnable action) {
        JButton button = AppTheme.button(text, primary);
        button.setMnemonic(mnemonic);
        button.addActionListener(event -> {
            if (AdminSession.isActive(session)) {
                action.run();
            } else {
                JOptionPane.showMessageDialog(this, "Sign in as an admin again.");
            }
        });
        return button;
    }
}
