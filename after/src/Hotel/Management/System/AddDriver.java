package Hotel.Management.System;
import Hotel.domain.staff.DriverDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcDriverRepository;
import java.nio.file.Path;
import java.sql.SQLException;
import Hotel.auth.AuthService.AdminSession;
import Hotel.ui.AppTheme;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;
import java.awt.BorderLayout;

import java.awt.event.ActionListener;
import javax.swing.*;
public class AddDriver extends JFrame implements ActionListener{
    JTextField nametext,agetext,phonetext,cartext,carntext,loctext;
    JComboBox<String> genderBox,availablebox;
    JButton add,back;

    private final JdbcDriverRepository drivers = new JdbcDriverRepository(
            new SqliteConnectionFactory(Path.of("hotel.db")));
    private final AdminSession session;

    AddDriver(AdminSession session){
        this.session = AdminSession.requireActive(session);
        setTitle("Add Driver");
        ScreenLayout page = new ScreenLayout(getTitle());
        FormPanel form = new FormPanel();
        nametext = new JTextField(18);
        form.field("Name", nametext);
        agetext = new JTextField(18);
        form.field("Age", agetext);
        phonetext = new JTextField(18);
        form.field("Phone", phonetext);
        genderBox = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        form.field("Gender", genderBox);
        cartext = new JTextField(18);
        form.field("Car company", cartext);
        carntext = new JTextField(18);
        form.field("Car name", carntext);
        availablebox = new JComboBox<>(new String[]{"Yes", "No"});
        form.field("Available", availablebox);
        loctext = new JTextField(18);
        form.field("Location", loctext);
        page.body.add(ScreenLayout.scrollForm(form));
        add = AppTheme.button("Add", true);
        add.addActionListener(this);
        back = AppTheme.button("Back", false);
        back.addActionListener(this);
        page.footer.add(back, BorderLayout.LINE_START);
        page.footer.add(add, BorderLayout.LINE_END);
        page.open(this, 700, 620);
    }

    @Override
    public void actionPerformed(java.awt.event.ActionEvent e) {
        if (e.getSource() == add) {
            if (!AdminSession.isActive(session)) {
                JOptionPane.showMessageDialog(this, "Sign in as an admin again before saving.");
                dispose();
                return;
            }
            String gender = (String) genderBox.getSelectedItem();
            String carCompany = cartext.getText();
            String carName = carntext.getText();
            String available = (String) availablebox.getSelectedItem();
            String location = loctext.getText();
            String name = nametext.getText();
            String age = agetext.getText();
            String phone = phonetext.getText();
            try {
                drivers.add(new DriverDetails(name, age, gender, phone, carCompany, carName, available, location));
                JOptionPane.showMessageDialog(this, "Driver Added Successfully");
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Could not save the driver. Check the database setup.",
                        "Add Driver", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            dispose();
        }
    }
}
