package Hotel.Management.System;

import java.awt.Choice;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import Hotel.domain.room.RoomStatusSnapshot;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
import Hotel.ui.AppTheme;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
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
        setTitle("Update Room Status");
        ScreenLayout page= new ScreenLayout(getTitle());
        FormPanel form= new FormPanel();
        rooms= new Choice();
        // observer
        rooms.addItemListener(event -> clearDetails());
        form.field("Room :", rooms);
        roomNumber= new JTextField(18);
        roomNumber.setEditable(false);
        form.field("Room Number :", roomNumber);
        availability= new JTextField(18);
        availability.setEditable(false);
        availability.setToolTipText("Availability is managed by check-in and checkout.");
        form.field("Availability :", availability);
        cleaningStatus= new JComboBox<>(RoomStatusUpdate.CLEANING_STATUSES.toArray(String[]::new));
        form.field("Clean Status :", cleaningStatus);
        page.body.add(ScreenLayout.scrollForm(form));

        update= AppTheme.button("Update", true);
        update.addActionListener(event -> submitUpdate());
        back= AppTheme.button("Back", false);
        back.addActionListener(event -> dispose());
        check= AppTheme.button("Check", false);
        check.addActionListener(event -> loadSelectedRoom());
        JPanel actions= new JPanel(new FlowLayout(FlowLayout.TRAILING, AppTheme.GAP, 0));
        actions.setOpaque(false);
        actions.add(check);
        actions.add(update);
        page.footer.add(back, BorderLayout.LINE_START);
        page.footer.add(actions, BorderLayout.LINE_END);

        clearDetails();
        page.open(this, 800, 540);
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
