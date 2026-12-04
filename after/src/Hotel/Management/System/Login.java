package Hotel.Management.System;

import Hotel.auth.AccountType;
import javax.swing.SwingUtilities;
import java.sql.SQLException;

public class Login extends LoginForm {
    Login() {
        super("Hotel Management System - Login", "Staff login");
    }

    @Override
    protected boolean signIn(String username, String password) throws SQLException {
        if (!auth.authenticate(AccountType.STAFF, username, password)) return false;
        new Dashboard();
        return true;
    }

    @Override
    protected void cancel() {
        System.exit(201);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Login::new);
    }
}
