package Hotel.Management.System;

import javax.swing.SwingUtilities;
import java.sql.SQLException;

public class Login2 extends LoginForm {
    Login2() {
        super("Hotel Management System - Admin Login", "Admin login");
    }

    @Override
    protected boolean signIn(String username, String password) throws SQLException {
        var session = auth.signInAdmin(username, password);
        if (session.isEmpty()) return false;
        new Admin(session.get());
        return true;
    }

    @Override
    protected void cancel() {
        new Dashboard();
        dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Login2::new);
    }
}
