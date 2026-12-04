package Hotel.ui;

import javax.swing.*;
import java.awt.*;

public final class FormPanel extends JPanel {
    private int row;

    public FormPanel() {
        super(new GridBagLayout());
        setBackground(AppTheme.SURFACE);
        setBorder(AppTheme.padding(AppTheme.GAP, AppTheme.MARGIN));
    }

    public void field(String name, JComponent input) {
        JLabel label = ScreenLayout.label(name);
        label.setLabelFor(input);
        input.setFont(AppTheme.bodyFont());
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = row++;
        cell.gridx = 0;
        cell.anchor = GridBagConstraints.LINE_START;
        cell.insets = new Insets(5, 0, 5, AppTheme.GAP);
        add(label, cell);
        cell.gridx = 1;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.weightx = 1;
        cell.insets = new Insets(5, 0, 5, 0);
        add(input, cell);
    }
}
