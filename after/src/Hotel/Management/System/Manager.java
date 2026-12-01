package Hotel.Management.System;

import javax.swing.SwingUtilities;

public class Manager extends Employee {
    Manager() {
        super(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Manager::new);
    }
}