package Hotel.Management.System;

import Hotel.auth.AuthService;
import Hotel.auth.JdbcAuthRepository;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Arrays;

abstract class LoginForm extends JFrame {
    protected final AuthService auth = new AuthService(new JdbcAuthRepository(
            new SqliteConnectionFactory(Path.of("hotel.db"))));
    private final JTextField username = new JTextField(16);
    private final JPasswordField password = new JPasswordField(16);

    LoginForm(String title, String heading) {
        super(title);
        ScreenLayout page = new ScreenLayout(heading);
        FormPanel fields = new FormPanel();
        fields.field("Username", username);
        fields.field("Password", password);
        page.body.add(ScreenLayout.scrollForm(fields));
        JButton login = ScreenLayout.action("Login", true, this::submit);
        page.footer.add(ScreenLayout.action("Cancel", false, this::cancel), BorderLayout.LINE_START);
        page.footer.add(login, BorderLayout.LINE_END);
        getRootPane().setDefaultButton(login);
        page.open(this, 580, 360);
    }

    private void submit() {
        char[] value = password.getPassword();
        try {
            if (signIn(username.getText(), new String(value))) {
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password");
            }
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "Could not check your login. Check the database setup.");
        } finally {
            Arrays.fill(value, '\0');
        }
    }

    protected abstract boolean signIn(String username, String password) throws SQLException;
    protected abstract void cancel();
}
