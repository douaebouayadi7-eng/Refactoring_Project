package Hotel.Management.System;

import Hotel.auth.AuthService.AdminSession;
import Hotel.domain.staff.EmployeeDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcEmployeeRepository;
import Hotel.service.staff.EmployeeService;
import Hotel.ui.AppTheme;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;
import java.awt.BorderLayout;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.nio.file.Path;
import java.sql.SQLException;
import javax.swing.*;

public class AddEmployee extends JFrame implements ActionListener{ 
    JTextField nametext,agetext,salarytext,phonetext,aadhartext,emailtext;
    JRadioButton rb1,rb2;
    JComboBox<String> jobcombo;
    JButton add,back;

    private final AdminSession session;
    private final EmployeeService employees = new EmployeeService(
            new JdbcEmployeeRepository(new SqliteConnectionFactory(Path.of("hotel.db"))));

    AddEmployee(AdminSession session) {
        this.session = AdminSession.requireActive(session);
        setTitle("Add Employee");
        ScreenLayout page = new ScreenLayout(getTitle());
        FormPanel form = new FormPanel();
        nametext = new JTextField(18);
        form.field("Name", nametext);
        agetext = new JTextField(18);
        form.field("Age", agetext);
        rb1 = new JRadioButton("Male");
        rb2 = new JRadioButton("Female");
        ButtonGroup options = new ButtonGroup();
        JPanel gender = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEADING, 0, 0));
        gender.setOpaque(false);
        for (JRadioButton option : new JRadioButton[]{rb1, rb2}) {
            option.setFont(AppTheme.bodyFont());
            option.setOpaque(false);
            options.add(option);
            gender.add(option);
        }
        form.field("Gender", gender);
        jobcombo = new JComboBox<>(new String[]{"Front Desk", "Housekeeping", "Kitchen Staff", "Room Service", "Manager", "Accountant", "Chef"});
        form.field("Job", jobcombo);
        salarytext = new JTextField(18);
        form.field("Salary (dhs)", salarytext);
        phonetext = new JTextField(18);
        form.field("Phone", phonetext);
        aadhartext = new JTextField(18);
        form.field("CIN", aadhartext);
        emailtext = new JTextField(18);
        form.field("Email", emailtext);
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
    public void actionPerformed(ActionEvent event) {
        if (event.getSource() != add) {
            dispose();
            return;
        }

        String gender = rb1.isSelected() ? rb1.getText() : rb2.isSelected() ? rb2.getText() : null;
        var employee = new EmployeeDetails(nametext.getText(), agetext.getText(), gender,
                (String) jobcombo.getSelectedItem(), salarytext.getText(), phonetext.getText(),
                emailtext.getText(), aadhartext.getText());
        try {
            employees.add(session, employee);
            JOptionPane.showMessageDialog(this, "Employee Added Successfully");
            dispose();
        } catch (SecurityException exception) {
            JOptionPane.showMessageDialog(this, "Sign in as an admin again before saving.");
            dispose();
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage());
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "Could not save the employee. Check the database setup.");
        }
    }
}
