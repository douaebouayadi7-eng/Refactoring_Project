package Hotel.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.net.URL;

public final class AppTheme {
    public static final Color CANVAS = new Color(243, 247, 245);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TEAL = new Color(13, 73, 73);
    public static final Color INK = new Color(28, 48, 48);
    public static final Color MUTED = new Color(72, 96, 93);
    public static final Color LINE = new Color(204, 219, 215);
    public static final Color ERROR = new Color(147, 40, 38);
    public static final int GAP = 16;
    public static final int MARGIN = 24;

    private AppTheme() {}

    public static Font bodyFont() {
        return new Font(Font.DIALOG, Font.PLAIN, 20);
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(bodyFont().deriveFont(Font.BOLD, 34f));
        label.setForeground(SURFACE);
        return label;
    }

    public static JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        Color background = primary ? TEAL : SURFACE;
        button.setBackground(background);
        button.setForeground(primary ? SURFACE : TEAL);
        button.setFont(bodyFont().deriveFont(Font.BOLD));
        button.setMargin(new Insets(7, 18, 7, 18));
        button.setFocusPainted(true);
        button.setRolloverEnabled(true);
        button.getModel().addChangeListener(event -> button.setBackground(
                button.isEnabled() && button.getModel().isRollover()
                        ? (primary ? TEAL.brighter() : CANVAS) : background));
        return button;
    }

    public static JScrollPane tablePane(JTable table) {
        table.setFont(bodyFont());
        table.setBackground(SURFACE);
        table.setForeground(INK);
        table.setRowHeight(44);
        table.setIntercellSpacing(new Dimension(12, 1));
        table.setGridColor(LINE);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(new Color(206, 235, 226));
        table.setSelectionForeground(INK);
        table.setFillsViewportHeight(true);
        JTableHeader header = table.getTableHeader();
        header.setFont(bodyFont().deriveFont(Font.BOLD));
        header.setBackground(TEAL);
        header.setForeground(SURFACE);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 46));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(SURFACE);
        return scroll;
    }

    public static EmptyBorder padding(int vertical, int horizontal) {
        return new EmptyBorder(vertical, horizontal, vertical, horizontal);
    }

    public static ImageIcon icon(String name) {
        URL url = AppTheme.class.getResource("/icon/" + name);
        if (url == null) throw new IllegalArgumentException("Missing icon: " + name);
        return new ImageIcon(url);
    }
}
