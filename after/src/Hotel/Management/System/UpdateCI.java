package Hotel.Management.System;

import Hotel.domain.guest.StayEditDetails;
import Hotel.domain.guest.StayUpdate;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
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
        JPanel panel = new JPanel();
        panel.setBounds(5, 5, 1290, 590);
        panel.setBackground(new Color(3, 45, 48));
        panel.setLayout(null);
        add(panel);
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());

        ImageIcon img = new ImageIcon(ClassLoader.getSystemResource("icon/uci.png"));
        Image img1 = img.getImage().getScaledInstance(300, 300, Image.SCALE_DEFAULT);
        ImageIcon cimg = new ImageIcon(img1);
        JLabel image = new JLabel(cimg);
        image.setBounds(900, 100, 300, 300);
        panel.add(image);

        JLabel title = new JLabel("Update Check-In Details");
        title.setFont(new Font("Tahoma", Font.BOLD, 35));
        title.setForeground(Color.WHITE);
        title.setBounds(190, 5, 500, 90);
        panel.add(title);

        JLabel id = new JLabel("ID :");
        id.setBounds(50, 110, 40, 30);
        id.setFont(new Font("Tahoma", Font.PLAIN, 20));
        id.setForeground(Color.WHITE);
        panel.add(id);

        c=new Choice();
        c.setBackground(new Color(3, 45, 48));
        c.setForeground(Color.WHITE);
        c.setFont(new Font("Tahoma", Font.BOLD, 22));
        c.setBounds(350, 115, 350, 30);
        panel.add(c);

        JLabel number = new JLabel("Room Number :");
        number.setBounds(50, 160, 150, 30);
        number.setFont(new Font("Tahoma", Font.PLAIN, 20));
        number.setForeground(Color.WHITE);
        panel.add(number);

        textFieldNumber= new JTextField();
        textFieldNumber.setBounds(350, 160, 350, 30);
        textFieldNumber.setFont(new Font("Tahoma", Font.BOLD, 22));
        textFieldNumber.setForeground(Color.WHITE);
        textFieldNumber.setBackground(new Color(16, 108, 115));
        panel.add(textFieldNumber);

        JLabel name = new JLabel("Name :");
        name.setBounds(50, 210, 150, 30);
        name.setFont(new Font("Tahoma", Font.PLAIN, 20));
        name.setForeground(Color.WHITE);
        panel.add(name);

        textFieldName= new JTextField();
        textFieldName.setBounds(350, 210, 350, 30);
        textFieldName.setFont(new Font("Tahoma", Font.BOLD, 22));
        textFieldName.setForeground(Color.WHITE);
        textFieldName.setBackground(new Color(16, 108, 115));
        panel.add(textFieldName);

        JLabel ci = new JLabel("Checked-In :");
        ci.setBounds(50, 260, 150, 30);
        ci.setFont(new Font("Tahoma", Font.PLAIN, 20));
        ci.setForeground(Color.WHITE);
        panel.add(ci);

        textFieldCI= new JTextField();
        textFieldCI.setBounds(350, 260, 350, 30);
        textFieldCI.setFont(new Font("Tahoma", Font.BOLD, 22));
        textFieldCI.setForeground(Color.WHITE);
        textFieldCI.setBackground(new Color(16, 108, 115));
        panel.add(textFieldCI);

        JLabel deposit = new JLabel("Amount Paid (₹):");
        deposit.setBounds(50, 310, 175, 30);
        deposit.setFont(new Font("Tahoma", Font.PLAIN, 20));
        deposit.setForeground(Color.WHITE);
        panel.add(deposit);

        textFieldDeposit= new JTextField();
        textFieldDeposit.setBounds(350, 310, 350, 30);
        textFieldDeposit.setFont(new Font("Tahoma", Font.BOLD, 22));
        textFieldDeposit.setForeground(Color.WHITE);
        textFieldDeposit.setBackground(new Color(16, 108, 115));
        panel.add(textFieldDeposit);

        JLabel pending = new JLabel("Pending Amount (₹):");
        pending.setBounds(50, 360, 200, 30);
        pending.setFont(new Font("Tahoma", Font.PLAIN, 18));
        pending.setForeground(Color.WHITE);
        panel.add(pending);

        textFieldPending= new JTextField();
        textFieldPending.setBounds(350, 360, 350, 30);
        textFieldPending.setFont(new Font("Tahoma", Font.BOLD, 22));
        textFieldPending.setForeground(Color.WHITE);
        textFieldPending.setBackground(new Color(16, 108, 115));
        textFieldPending.setEditable(false);
        textFieldPending.setToolTipText("Shown for the current room; cleared when changing rooms.");
        panel.add(textFieldPending);

        update=new JButton("Update");
        update.setBackground(Color.BLACK);
        update.setForeground(Color.WHITE);
        update.setFont(new Font("Tahoma", Font.BOLD, 28));
        update.setBounds(80, 445, 200, 50);
        // observer
        update.addActionListener(event -> submitUpdate());
        panel.add(update);

        back= new JButton("Back");
        back.setFont(new Font("Tahoma", Font.BOLD, 28));
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        back.setBounds(320, 445, 200, 50);
        back.addActionListener(e -> dispose());
        panel.add(back);

        check= new JButton("Check");
        check.setBackground(Color.BLACK);
        check.setForeground(Color.WHITE);
        check.setFont(new Font("Tahoma", Font.BOLD, 28));
        check.setBounds(560, 445, 200, 50);

        check.addActionListener(event -> loadSelectedGuestDetails());
        panel.add(check);

        // observer: clear the form when the guest changes
        c.addItemListener(event -> clearGuestDetails());
        DocumentListener pendingAmountListener= new DocumentListener() {
            public void insertUpdate(DocumentEvent event) { updatePendingAmount(); }
            public void removeUpdate(DocumentEvent event) { updatePendingAmount(); }
            public void changedUpdate(DocumentEvent event) { updatePendingAmount(); }
        };
        textFieldNumber.getDocument().addDocumentListener(pendingAmountListener);
        textFieldDeposit.getDocument().addDocumentListener(pendingAmountListener);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setLayout(null);
        setSize(1300, 600);
        setLocation(475, 85);
        loadActiveGuests();
        setVisible(true);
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
