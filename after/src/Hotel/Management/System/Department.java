package Hotel.Management.System;

import Hotel.controller.staff.DepartmentListController;
import Hotel.domain.staff.DepartmentDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.staff.JdbcDepartmentRepository;

import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.nio.file.Path;
import java.util.List;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class Department extends JFrame implements DepartmentListController.View {
    private final DefaultTableModel tableModel = new DefaultTableModel(new String[]{"Department", "Budget"}, 0);

    Department(){
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel=new JPanel();
        panel.setBackground(new Color(3,45,48));
        panel.setBounds(5,5,1290,590);
        panel.setLayout(null);
        add(panel);

        JTable table=new JTable(tableModel);
        table.setBounds(15,80,850,400);
        table.setBackground(new Color(3,45,48));
        table.setRowHeight(25);
        table.setForeground(Color.WHITE);
        table.setFont(new Font("Serif",Font.BOLD,20));
        table.setEnabled(false);
        panel.add(table);

        ImageIcon i1=new ImageIcon(ClassLoader.getSystemResource("icon/Coin.png"));
        Image i2=i1.getImage().getScaledInstance(200, 200, Image.SCALE_DEFAULT);
        ImageIcon i3=new ImageIcon(i2);
        JLabel l1=new JLabel(i3);
        l1.setBounds(950,200,200,200);
        panel.add(l1);

        JButton back=new JButton("Back");
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        back.setFont(new Font("Tahoma",Font.BOLD,28));
        back.setBounds(200,500,180,50);
        panel.add(back);
        back.addActionListener(event -> dispose());

        JLabel dept=new JLabel("Department");
        dept.setBounds(125,55,105,20);
        dept.setForeground(Color.WHITE);
        dept.setFont(new Font("Tahoma",Font.BOLD,16));
        panel.add(dept);

        JLabel budget=new JLabel("Budget");
        budget.setBounds(525,55,105,20);
        budget.setForeground(Color.WHITE);
        budget.setFont(new Font("Tahoma",Font.BOLD,16));
        panel.add(budget);

        setUndecorated(true);
        setLayout(null);
        setLocation(475,85);
        setSize(1300,600);
        setVisible(true);

        var connections = new SqliteConnectionFactory(Path.of("hotel.db"));
        new DepartmentListController(new JdbcDepartmentRepository(connections), this).load();
    }

    @Override
    public void showDepartments(List<DepartmentDetails> departments) {
        tableModel.setRowCount(0);
        for (DepartmentDetails department : departments) {
            tableModel.addRow(new Object[]{department.name(), department.budget()});
        }
    }

    @Override
    public void showLoadFailure() {
        JOptionPane.showMessageDialog(this, "Could not load departments. Check the database setup.",
                "Departments", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Department::new);
    }
}
