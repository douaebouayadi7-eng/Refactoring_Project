package Hotel.Management.System;

import Hotel.auth.AuthService.AdminSession;
import Hotel.domain.room.RoomDetails;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
import java.awt.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;

public class AddRoom extends JFrame {
    private static final Logger LOGGER= Logger.getLogger(AddRoom.class.getName());
    private final JTextField roomNumber= new JTextField();
    private final JTextField price= new JTextField();
    private final JComboBox<String> cleaningStatus= new JComboBox<>(
            RoomStatusUpdate.CLEANING_STATUSES.toArray(String[]::new));
    private final JComboBox<String> bedType= new JComboBox<>(RoomDetails.BED_TYPES.toArray(String[]::new));
    private final JButton add= new JButton("Add");
    private final JButton back= new JButton("Back");
    private final AdminSession session;
    private final RoomService roomService;
    private boolean busy;

    public AddRoom(AdminSession session) {
        this(session, new RoomService(new SqliteConnectionFactory(Path.of("hotel.db")), new JdbcRoomRepository()));
    }

    // dependency injection
    AddRoom(AdminSession session, RoomService roomService) {
        this.session= AdminSession.requireActive(session);
        this.roomService= Objects.requireNonNull(roomService);
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel=new JPanel();
        panel.setBounds(5,5,890,590);
        panel.setBackground(new Color(3,45,48));
        panel.setLayout(null);
        add(panel);

        JLabel l1=new JLabel("Add Room Details");
        l1.setBounds(500, 28, 450, 40);
        l1.setForeground(Color.WHITE);
        l1.setFont(new Font("Tahoma", Font.BOLD, 30));
        panel.add(l1);

        JLabel l2=new JLabel("ROOM NUMBER");
        l2.setBounds(55, 30, 152, 35);
        l2.setForeground(Color.WHITE);
        l2.setFont(new Font("serif", Font.BOLD, 18));
        panel.add(l2);
        roomNumber.setBounds(220, 30, 156, 35);
        roomNumber.setFont(new Font("Tahoma", Font.BOLD, 15));
        roomNumber.setForeground(Color.WHITE);
        roomNumber.setBackground(new Color(16,108,115));
        panel.add(roomNumber);

        JLabel l3=new JLabel("AVAILABILITY");
        l3.setBounds(55, 110, 152, 35);
        l3.setForeground(Color.WHITE);
        l3.setFont(new Font("serif", Font.BOLD, 20));
        panel.add(l3);

        JTextField availability= new JTextField("Available");
        availability.setEditable(false);
        availability.setToolTipText("New rooms are available until a guest checks in.");
        availability.setBounds(220, 110, 156, 35);
        availability.setFont(new Font("Tahoma", Font.BOLD, 15));
        availability.setForeground(Color.WHITE);
        availability.setBackground(new Color(16,108,115));
        panel.add(availability);

        JLabel l4=new JLabel("PRICE");
        l4.setBounds(55, 200, 152, 35);
        l4.setForeground(Color.WHITE);
        l4.setFont(new Font("serif", Font.BOLD, 20));
        panel.add(l4);

        price.setBounds(220, 200, 156, 35);
        price.setFont(new Font("Tahoma", Font.BOLD, 15));
        price.setForeground(Color.WHITE);
        price.setBackground(new Color(16,108,115));
        panel.add(price);

        JLabel l5=new JLabel("CLEANING STATUS");
        l5.setBounds(55, 290, 152, 35);
        l5.setForeground(Color.WHITE);
        l5.setFont(new Font("serif", Font.BOLD, 16));
        panel.add(l5);

        cleaningStatus.setBounds(220, 290, 156, 35);
        cleaningStatus.setFont(new Font("Tahoma", Font.BOLD, 15));
        cleaningStatus.setForeground(Color.WHITE);
        cleaningStatus.setBackground(new Color(16,108,115));
        panel.add(cleaningStatus);

        JLabel l6=new JLabel("BED TYPE");
        l6.setBounds(55, 380, 152, 35);
        l6.setForeground(Color.WHITE);
        l6.setFont(new Font("serif", Font.BOLD, 20));
        panel.add(l6);

        bedType.setBounds(220, 380, 156, 35);
        bedType.setFont(new Font("Tahoma", Font.BOLD, 15));
        bedType.setForeground(Color.WHITE);
        bedType.setBackground(new Color(16,108,115));
        panel.add(bedType);

        add.setBounds(100, 480, 150, 50);
        add.setFont(new Font("Tahoma", Font.BOLD, 20));
        add.setBackground(Color.BLACK);
        add.setForeground(Color.WHITE);
        // observer
        add.addActionListener(event -> submitRoom());
        panel.add(add);
        back.setBounds(270, 480, 150, 50);
        back.setFont(new Font("Tahoma", Font.BOLD, 20));
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        back.addActionListener(event -> dispose());
        panel.add(back);

        ImageIcon i1=new ImageIcon(ClassLoader.getSystemResource("icon/roomser.png"));
        Image i2=i1.getImage().getScaledInstance(300, 300, Image.SCALE_DEFAULT);
        ImageIcon i3=new ImageIcon(i2);
        JLabel label=new JLabel(i3);
        label.setBounds(480, 120, 300, 300);
        panel.add(label);

        setUndecorated(true);
        setLayout(null);
        setLocation(35,135);
        setSize(900, 600);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setVisible(true);
    }

    private void submitRoom() {
        if (busy) {
            return;
        }
        if (!AdminSession.isActive(session)) {
            showFailure(new SecurityException("Sign in as an admin again before saving."));
            return;
        }
        final RoomDetails details;
        try {
            details= new RoomDetails(roomNumber.getText(), new BigDecimal(price.getText().strip()),
                    (String) cleaningStatus.getSelectedItem(), (String) bedType.getSelectedItem());
        } catch (NumberFormatException failure) {
            JOptionPane.showMessageDialog(this, "Price must be a positive number, such as 100 or 100.50.",
                    "Add room", JOptionPane.WARNING_MESSAGE);
            price.requestFocusInWindow();
            return;
        } catch (IllegalArgumentException failure) {
            showFailure(failure);
            return;
        }
        setBusy(true);
        // template method
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws SQLException {
                roomService.add(session, details);
                return null;
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    get();
                    JOptionPane.showMessageDialog(AddRoom.this, "Room Added Successfully");
                    dispose();
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showFailure(failure);
                } catch (ExecutionException failure) {
                    showFailure(failure.getCause());
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void setBusy(boolean saving) {
        busy= saving;
        roomNumber.setEnabled(!saving);
        price.setEnabled(!saving);
        cleaningStatus.setEnabled(!saving);
        bedType.setEnabled(!saving);
        add.setEnabled(!saving);
        back.setEnabled(!saving);
        setDefaultCloseOperation(saving ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
    }

    private void showFailure(Throwable failure) {
        if (failure instanceof SecurityException) {
            JOptionPane.showMessageDialog(this, "Sign in as an admin again before saving.",
                    "Add room", JOptionPane.WARNING_MESSAGE);
            dispose();
        } else if (failure instanceof IllegalArgumentException || failure instanceof IllegalStateException) {
            JOptionPane.showMessageDialog(this, failure.getMessage(), "Add room", JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, "Room could not be saved", failure);
            JOptionPane.showMessageDialog(this, "Could not save the room. Check the application log and database setup.",
                    "Add room", JOptionPane.ERROR_MESSAGE);
        }
    }
}
