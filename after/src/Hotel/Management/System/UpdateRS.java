package Hotel.Management.System;

import java.awt.Choice;
import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public class UpdateRS extends JFrame {
    private static final Logger LOGGER= Logger.getLogger(UpdateRS.class.getName());
    private final RoomService roomService;
    private Choice rooms;
    private JTextField roomNumber,availability;
    private JComboBox<String> cleaningStatus;
    private JButton update,check,back;
    private RoomStatusSnapshot loadedStatus;
    private boolean busy;

    public UpdateRS() {
        this(new RoomService(new SqliteConnectionFactory(Path.of("hotel.db")), new JdbcRoomRepository()));
    }

    // dependency injection
    UpdateRS(RoomService roomService) {
        this.roomService= Objects.requireNonNull(roomService);
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel = new JPanel();
        panel.setBounds(5, 5, 1290, 590);
        panel.setBackground(new Color(3, 45, 48));
        panel.setLayout(null);
        add(panel);

        ImageIcon img = new ImageIcon(ClassLoader.getSystemResource("icon/update.png"));
        Image img1 = img.getImage().getScaledInstance(300, 300, Image.SCALE_DEFAULT);
        ImageIcon cimg = new ImageIcon(img1);
        JLabel image = new JLabel(cimg);
        image.setBounds(900, 100, 300, 300);
        panel.add(image);

        JLabel title = new JLabel("Update Room Status");
        title.setFont(new Font("Tahoma", Font.BOLD, 35));
        title.setForeground(Color.WHITE);
        title.setBounds(190, 5, 500, 90);
        panel.add(title);

        JLabel id = new JLabel("Room :");
        id.setBounds(50, 110, 100, 30);
        id.setFont(new Font("Tahoma", Font.PLAIN, 20));
        id.setForeground(Color.WHITE);
        panel.add(id);

        rooms= new Choice();
        rooms.setBackground(new Color(3, 45, 48));
        rooms.setForeground(Color.WHITE);
        rooms.setFont(new Font("Tahoma", Font.BOLD, 22));
        rooms.setBounds(350, 115, 350, 30);
        // observer
        rooms.addItemListener(event -> clearDetails());
        panel.add(rooms);

        JLabel number = new JLabel("Room Number :");
        number.setBounds(50, 160, 180, 30);
        number.setFont(new Font("Tahoma", Font.PLAIN, 20));
        number.setForeground(Color.WHITE);
        panel.add(number);

        roomNumber= new JTextField();
        roomNumber.setBounds(350, 160, 350, 30);
        roomNumber.setFont(new Font("Tahoma", Font.BOLD, 22));
        roomNumber.setForeground(Color.WHITE);
        roomNumber.setEditable(false);
        roomNumber.setBackground(new Color(16, 108, 115));
        panel.add(roomNumber);

        JLabel avl = new JLabel("Availability :");
        avl.setBounds(50, 210, 180, 30);
        avl.setFont(new Font("Tahoma", Font.PLAIN, 20));
        avl.setForeground(Color.WHITE);
        panel.add(avl);

        availability= new JTextField();
        availability.setBounds(350, 210, 350, 30);
        availability.setFont(new Font("Tahoma", Font.BOLD, 22));
        availability.setForeground(Color.WHITE);
        availability.setBackground(new Color(16, 108, 115));
        availability.setEditable(false);
        availability.setToolTipText("Availability is managed by check-in and checkout.");
        panel.add(availability);

        JLabel cs = new JLabel("Clean Status :");
        cs.setBounds(50, 260, 180, 30);
        cs.setFont(new Font("Tahoma", Font.PLAIN, 20));
        cs.setForeground(Color.WHITE);
        panel.add(cs);

        cleaningStatus= new JComboBox<>(RoomStatusUpdate.CLEANING_STATUSES.toArray(String[]::new));
        cleaningStatus.setBounds(350, 260, 350, 30);
        cleaningStatus.setFont(new Font("Tahoma", Font.BOLD, 22));
        cleaningStatus.setForeground(Color.WHITE);
        cleaningStatus.setBackground(new Color(16, 108, 115));
        panel.add(cleaningStatus);

        update= new JButton("Update");
        update.setBackground(Color.BLACK);
        update.setForeground(Color.WHITE);
        update.setFont(new Font("Tahoma", Font.BOLD, 28));
        update.setBounds(80, 445, 200, 50);
        update.addActionListener(event -> submitUpdate());
        panel.add(update);

        back= new JButton("Back");
        back.setFont(new Font("Tahoma", Font.BOLD, 28));
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        back.addActionListener(event -> dispose());
        back.setBounds(320, 445, 200, 50);
        panel.add(back);

        check= new JButton("Check");
        check.setBackground(Color.BLACK);
        check.setForeground(Color.WHITE);
        check.setFont(new Font("Tahoma", Font.BOLD, 28));
        check.setBounds(560, 445, 200, 50);
        check.addActionListener(event -> loadSelectedRoom());
        panel.add(check);

        setUndecorated(true);
        setLayout(null);
        setSize(1300, 600);
        setLocation(475, 85);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        clearDetails();
        setVisible(true);
        loadRooms();
    }

    private void loadRooms() {
        runInBackground(roomService::roomNumbers, numbers -> {
            rooms.removeAll();
            numbers.forEach(rooms::add);
            if (numbers.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No rooms with a unique room number are available to edit.");
            }
        });
    }

    private void loadSelectedRoom() {
        if (!check.isEnabled()) {
            return;
        }
        String selected= rooms.getSelectedItem();
        clearDetails();
        runInBackground(() -> roomService.status(selected), status -> {
            loadedStatus= status;
            roomNumber.setText(status.roomNumber());
            availability.setText(status.availability());
            cleaningStatus.setSelectedItem(RoomStatusUpdate.CLEANING_STATUSES.contains(
                    status.cleaningStatus() == null ? "" : status.cleaningStatus())
                    ? status.cleaningStatus() : null);
        });
    }

    private void submitUpdate() {
        if (!update.isEnabled()) {
            return;
        }
        final RoomStatusUpdate change;
        try {
            change= new RoomStatusUpdate(loadedStatus, loadedStatus.availability(),
                    (String) cleaningStatus.getSelectedItem());
        } catch (IllegalArgumentException failure) {
            showFailure(failure);
            return;
        }
        runInBackground(() -> {
            roomService.updateStatus(change);
            return null;
        }, ignored -> {
            JOptionPane.showMessageDialog(this, "Room Status Updated Successfully");
            dispose();
        });
    }

    private void clearDetails() {
        loadedStatus=null;
        roomNumber.setText("");
        availability.setText("");
        cleaningStatus.setSelectedItem(null);
        setFormEnabled(!busy);
    }

    private void setFormEnabled(boolean enabled) {
        boolean hasRooms= enabled && rooms.getItemCount() > 0;
        boolean canEdit= hasRooms && loadedStatus != null
                && Objects.equals(rooms.getSelectedItem(), loadedStatus.roomNumber());
        rooms.setEnabled(hasRooms);
        check.setEnabled(hasRooms);
        update.setEnabled(canEdit);
        cleaningStatus.setEnabled(canEdit);
        back.setEnabled(enabled);
        setDefaultCloseOperation(enabled ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
    }

    private <T> void runInBackground(DatabaseTask<T> task, Consumer<T> onSuccess) {
        if (busy) {
            return;
        }
        busy=true;
        setFormEnabled(false);
        // template method
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws SQLException {
                return task.execute();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showFailure(failure);
                } catch (ExecutionException failure) {
                    clearDetails();
                    showFailure(failure.getCause());
                } finally {
                    busy=false;
                    setFormEnabled(true);
                }
            }
        }.execute();
    }

    private void showFailure(Throwable failure) {
        if (failure instanceof IllegalArgumentException || failure instanceof IllegalStateException) {
            JOptionPane.showMessageDialog(this, failure.getMessage(), "Update room status", JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, "Room status database operation failed", failure);
            JOptionPane.showMessageDialog(this, "Could not update room status. Check the application log and database setup.",
                    "Update room status", JOptionPane.ERROR_MESSAGE);
        }
    }

    @FunctionalInterface
    private interface DatabaseTask<T> {
        T execute() throws SQLException;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(UpdateRS::new);
    }
}
