package Hotel.Management.System;

import Hotel.domain.guest.StayDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import Hotel.ui.AppTheme;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;
import java.awt.Choice;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public class CheckOut extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(CheckOut.class.getName());
    private final StayService stayService;
    private final Choice customerNumbers;
    private final JLabel roomNumber;
    private final JLabel checkInTime;
    private final JButton CO;
    private final JButton back;
    private final JButton check;

    public CheckOut(){
        this(new StayService(new SqliteConnectionFactory(Path.of("hotel.db")),
                new JdbcGuestRepository(), new JdbcRoomRepository()));
    }

    CheckOut(StayService stayService) {
        this.stayService = Objects.requireNonNull(stayService);
        setTitle("Check-Out");
        ScreenLayout page= new ScreenLayout(getTitle());
        FormPanel form= new FormPanel();
        customerNumbers = new Choice();
        form.field("Customer ID:", customerNumbers);
        roomNumber = new JLabel();
        form.field("Room Number:", roomNumber);
        checkInTime= new JLabel();
        form.field("Check-In Time:", checkInTime);
        Date date=new Date();
        JLabel Time2=new JLabel(""+date);
        form.field("Check-Out Time:", Time2);
        page.body.add(ScreenLayout.scrollForm(form));

        CO=AppTheme.button("Check-Out", true);
        // observer
        CO.addActionListener(event -> checkOutSelectedGuest());
        back=AppTheme.button("Back", false);
        back.addActionListener(event -> dispose());
        check=AppTheme.button("Check", false);
        check.addActionListener(event -> loadSelectedGuestDetails());
        JPanel actions= new JPanel(new FlowLayout(FlowLayout.TRAILING, AppTheme.GAP, 0));
        actions.setOpaque(false);
        actions.add(check);
        actions.add(CO);
        page.footer.add(back, BorderLayout.LINE_START);
        page.footer.add(actions, BorderLayout.LINE_END);

        customerNumbers.addItemListener(event -> clearGuestDetails());
        page.open(this, 900, 600);
        loadActiveGuests();
    }

    private void loadActiveGuests() {
        String previouslySelected = customerNumbers.getSelectedItem();
        clearGuestDetails();
        setFormEnabled(false);
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws SQLException {
                return stayService.activeDocumentNumbers();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    List<String> numbers = get();
                    customerNumbers.removeAll();
                    numbers.forEach(customerNumbers::add);
                    if (previouslySelected != null && numbers.contains(previouslySelected)) {
                        customerNumbers.select(previouslySelected);
                    }
                    if (numbers.isEmpty()) {
                        JOptionPane.showMessageDialog(CheckOut.this, "No guests are currently checked in.");
                    }
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showFailure(failure);
                } catch (ExecutionException failure) {
                    showFailure(failure.getCause());
                } finally {
                    setFormEnabled(true);
                }
            }
        }.execute();
    }

    private void loadSelectedGuestDetails() {
        if (!check.isEnabled()) {
            return;
        }
        String documentNumber = customerNumbers.getSelectedItem();
        clearGuestDetails();
        setFormEnabled(false);
        new SwingWorker<StayDetails, Void>() {
            @Override
            protected StayDetails doInBackground() throws SQLException {
                return stayService.stayDetails(documentNumber);
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    StayDetails stay = get();
                    roomNumber.setText(stay.roomNumber());
                    checkInTime.setText(stay.checkInTime());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showFailure(failure);
                } catch (ExecutionException failure) {
                    showFailure(failure.getCause());
                } finally {
                    setFormEnabled(true);
                }
            }
        }.execute();
    }

    private void checkOutSelectedGuest() {
        if (!CO.isEnabled()) {
            return;
        }
        String documentNumber = customerNumbers.getSelectedItem();
        setFormEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws SQLException {
                stayService.checkOut(documentNumber);
                return null;
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    get();
                    JOptionPane.showMessageDialog(CheckOut.this, "Check-Out Successful");
                    dispose();
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showFailure(failure);
                    setFormEnabled(true);
                } catch (ExecutionException failure) {
                    Throwable cause = failure.getCause();
                    showFailure(cause);
                    setFormEnabled(true);
                    if (cause instanceof IllegalStateException) {
                        loadActiveGuests();
                    }
                }
            }
        }.execute();
    }

    private void clearGuestDetails() {
        roomNumber.setText("");
        checkInTime.setText("");
    }

    private void setFormEnabled(boolean enabled) {
        boolean hasGuests = enabled && customerNumbers.getItemCount() > 0;
        customerNumbers.setEnabled(hasGuests);
        CO.setEnabled(hasGuests);
        check.setEnabled(hasGuests);
        back.setEnabled(enabled);
        setDefaultCloseOperation(enabled ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
    }

    private void showFailure(Throwable failure) {
        if (failure instanceof IllegalArgumentException || failure instanceof IllegalStateException) {
            JOptionPane.showMessageDialog(this, failure.getMessage(), "Check-out", JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, "Check-out database operation failed", failure);
            JOptionPane.showMessageDialog(this,
                    "The database operation could not be completed. Check the application log and database setup.",
                    "Check-out", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CheckOut::new);
    }
    
}
