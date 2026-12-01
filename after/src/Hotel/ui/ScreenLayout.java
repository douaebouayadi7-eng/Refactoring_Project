package Hotel.ui;

import javax.swing.*;
import java.awt.*;

// Common header, content and footer for hotel screens.
public final class ScreenLayout extends JPanel {
    public final JPanel body = new JPanel(new BorderLayout(AppTheme.GAP, AppTheme.GAP));
    public final JPanel footer = new JPanel(new BorderLayout(AppTheme.GAP, 0));

    public ScreenLayout(String title) {
        super(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.TEAL);
        header.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        header.add(AppTheme.heading(title), BorderLayout.LINE_START);
        add(header, BorderLayout.NORTH);
        body.setBackground(AppTheme.CANVAS);
        body.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        add(body, BorderLayout.CENTER);
        footer.setBackground(AppTheme.CANVAS);
        footer.setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
        add(footer, BorderLayout.SOUTH);
    }

    public void open(JFrame window, int width, int height) {
        window.setContentPane(this);
        window.setIconImage(AppTheme.icon("favicon.png").getImage());
        window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        window.setSize(Math.min(width, desktop.width), Math.min(height, desktop.height));
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    public static JButton action(String text, boolean primary, Runnable run) {
        JButton button = AppTheme.button(text, primary);
        button.addActionListener(event -> run.run());
        return button;
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(AppTheme.bodyFont());
        label.setForeground(AppTheme.INK);
        return label;
    }

    public static JScrollPane scrollForm(JPanel form) {
        JScrollPane scroll = new JScrollPane(form);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getViewport().setBackground(AppTheme.SURFACE);
        return scroll;
    }
}
