package Hotel.Management.System;

import Hotel.domain.guest.StayEditDetails;
import Hotel.domain.guest.StayUpdate;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import Hotel.ui.AppTheme;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;
import java.awt.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class UpdateCI extends JFrame {
    private static final Logger LOGGER= Logger.getLogger(UpdateCI.class.getName());
    private final StayService stayService;
    private Choice c;
    private JTextField textFieldNumber,textFieldName,textFieldCI,textFieldDeposit,textFieldPending;
    private JButton update,back,check;
    private StayEditDetails loadedDetails;
    private boolean busy;

    public UpdateCI() {
        this(new StayService(new SqliteConnectionFactory(Path.of("hotel.db")),
                new JdbcGuestRepository(), new JdbcRoomRepository()));
    }

    // dependency injection
    UpdateCI(StayService stayService) {
        this.stayService = Objects.requireNonNull(stayService);
        setTitle("Update Check-In Details");
        ScreenLayout page= new ScreenLayout(getTitle());
        FormPanel form= new FormPanel();
        c=new Choice();
        form.field("ID :", c);
        textFieldNumber= new JTextField(18);
        form.field("Room Number :", textFieldNumber);
        textFieldName= new JTextField(18);
        form.field("Name :", textFieldName);
        textFieldCI= new JTextField(18);
        form.field("Checked-In :", textFieldCI);
        textFieldDeposit= new JTextField(18);
        form.field("Amount Paid (dhs):", textFieldDeposit);
        textFieldPending= new JTextField(18);
        textFieldPending.setEditable(false);
        textFieldPending.setToolTipText("Shown for the current room; cleared when changing rooms.");
        form.field("Pending Amount (dhs):", textFieldPending);
        page.body.add(ScreenLayout.scrollForm(form));

        update=AppTheme.button("Update", true);
        // observer
        update.addActionListener(event -> submitUpdate());
        back= AppTheme.button("Back", false);
        back.addActionListener(e -> dispose());
        check= AppTheme.button("Check", false);
        check.addActionListener(event -> loadSelectedGuestDetails());
        JPanel actions= new JPanel(new FlowLayout(FlowLayout.TRAILING, AppTheme.GAP, 0));
        actions.setOpaque(false);
        actions.add(check);
        actions.add(update);
        page.footer.add(back, BorderLayout.LINE_START);
        page.footer.add(actions, BorderLayout.LINE_END);

        // observer: clear the form when the guest changes
        c.addItemListener(event -> clearGuestDetails());
        DocumentListener pendingAmountListener= new DocumentListener() {
            public void insertUpdate(DocumentEvent event) { updatePendingAmount(); }
            public void removeUpdate(DocumentEvent event) { updatePendingAmount(); }
            public void changedUpdate(DocumentEvent event) { updatePendingAmount(); }
        };
        textFieldNumber.getDocument().addDocumentListener(pendingAmountListener);
        textFieldDeposit.getDocument().addDocumentListener(pendingAmountListener);
        page.open(this, 900, 650);
        loadActiveGuests();
    }

    private void loadActiveGuests() {
        clearGuestDetails();
        runInBackground(stayService::activeDocumentNumbers, numbers -> {
            c.removeAll();
            numbers.forEach(c::add);
            if (numbers.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No guests are currently checked in.");
            }
        });
    }

    private void loadSelectedGuestDetails() {
        if (!check.isEnabled()) {
            return;
        }
        String documentNumber = c.getSelectedItem();
        clearGuestDetails();
        runInBackground(() -> stayService.editDetails(documentNumber), details -> {
            loadedDetails= details;
            textFieldNumber.setText(details.stay().roomNumber());
            textFieldName.setText(details.stay().name());
            textFieldCI.setText(details.stay().checkInTime());
            textFieldDeposit.setText(details.stay().deposit());
            updatePendingAmount();
        });
    }

    private void submitUpdate() {
        if (!update.isEnabled()) {
            return;
        }
        final StayUpdate change;
        try {
            change = new StayUpdate(loadedDetails.stay(), textFieldNumber.getText(), textFieldName.getText(),
                    textFieldCI.getText(), new BigDecimal(textFieldDeposit.getText().strip()));
        } catch (NumberFormatException failure) {
            JOptionPane.showMessageDialog(this, "Deposit must be a valid non-negative number.",
                    "Update check-in", JOptionPane.WARNING_MESSAGE);
            textFieldDeposit.requestFocusInWindow();
            return;
        } catch (IllegalArgumentException failure) {
            showFailure(failure);
            return;
        }
        runInBackground(() -> {
            stayService.updateStay(change);
            return null;
        }, ignored -> {
            JOptionPane.showMessageDialog(this, "Check-In Details Updated Successfully");
            dispose();
        });
    }

    private void updatePendingAmount() {
        textFieldPending.setText("");
        if (loadedDetails == null || !Objects.equals(loadedDetails.stay().roomNumber(),
                textFieldNumber.getText().strip())) {
            return;
        }
        try {
            BigDecimal deposit=new BigDecimal(textFieldDeposit.getText().strip());
            textFieldPending.setText(loadedDetails.pendingAmount(deposit).toPlainString());
        } catch (IllegalArgumentException ignored) {
            // show the error when Update is clicked
        }
    }

    private void clearGuestDetails() {
        loadedDetails=null;
        textFieldNumber.setText("");
        textFieldName.setText("");
        textFieldCI.setText("");
        textFieldDeposit.setText("");
        textFieldPending.setText("");
        setFormEnabled(!busy);
    }

    private void setFormEnabled(boolean enabled) {
        boolean hasGuests= enabled&&c.getItemCount() > 0;
        boolean canEdit = hasGuests && loadedDetails!=null
                && Objects.equals(c.getSelectedItem(), loadedDetails.stay().documentNumber());
        c.setEnabled(hasGuests);
        check.setEnabled(hasGuests);
        update.setEnabled(canEdit);
        textFieldNumber.setEnabled(canEdit);
        textFieldName.setEnabled(canEdit);
        textFieldCI.setEnabled(canEdit);
        textFieldDeposit.setEnabled(canEdit);
        back.setEnabled(enabled);
        setDefaultCloseOperation(enabled ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
    }

    private <T> void runInBackground(DatabaseTask<T> task, Consumer<T> onSuccess) {
        if (busy) {
            return;
        }
        busy= true;
        setFormEnabled(false);
        // template method: SwingWorker handles the order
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
                    Throwable cause= failure.getCause();
                    if (cause instanceof IllegalStateException) {
                        clearGuestDetails();
                    }
                    showFailure(cause);
                } finally {
                    busy = false;
                    setFormEnabled(true);
                }
            }
        }.execute();
    }

    private void showFailure(Throwable failure) {
        if (failure instanceof IllegalArgumentException || failure instanceof IllegalStateException) {
            JOptionPane.showMessageDialog(this, failure.getMessage(), "Update check-in", JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, "Guest update database operation failed", failure);
            JOptionPane.showMessageDialog(this,
                    "The database operation could not be completed. Check the application log and database setup.",
                    "Update check-in", JOptionPane.ERROR_MESSAGE);
        }
    }

    // strategy: the task to run in the background
    @FunctionalInterface
    private interface DatabaseTask<T> {
        T execute() throws SQLException;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(UpdateCI::new);
    }
}
