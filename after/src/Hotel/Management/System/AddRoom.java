package Hotel.Management.System;

import Hotel.auth.AuthService.AdminSession;
import Hotel.domain.room.RoomDetails;
import Hotel.domain.room.RoomStatusUpdate;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.room.RoomService;
import Hotel.ui.AppTheme;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;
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
    private final JButton add= AppTheme.button("Add", true);
    private final JButton back= AppTheme.button("Back", false);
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
        setTitle("Add Room Details");
        ScreenLayout page= new ScreenLayout(getTitle());
        FormPanel form= new FormPanel();
        form.field("ROOM NUMBER", roomNumber);
        JTextField availability= new JTextField("Available");
        availability.setEditable(false);
        availability.setToolTipText("New rooms are available until a guest checks in.");
        form.field("AVAILABILITY", availability);
        form.field("PRICE (dhs)", price);
        form.field("CLEANING STATUS", cleaningStatus);
        form.field("BED TYPE", bedType);
        page.body.add(ScreenLayout.scrollForm(form));

        // observer
        add.addActionListener(event -> submitRoom());
        back.addActionListener(event -> dispose());
        page.footer.add(back, BorderLayout.LINE_START);
        page.footer.add(add, BorderLayout.LINE_END);
        page.open(this, 800, 620);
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
