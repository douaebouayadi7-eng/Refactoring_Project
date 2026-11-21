package Hotel.Management.System;

import Hotel.domain.guest.StayDetails;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import java.awt.Choice;
import java.awt.Color;
import java.awt.Font;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.ImageIcon;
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
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
        JPanel panel = new JPanel();
        panel.setBounds(5, 5, 1290, 590);
        panel.setBackground(new Color(3,45,48));
        panel.setLayout(null);
        add(panel);

        JLabel label = new JLabel("Check-Out");
        label.setBounds(350, 30, 490, 30);
        label.setFont(new Font("Tahoma", Font.BOLD, 40));
        label.setForeground(Color.white);
        panel.add(label);

        JLabel id=new JLabel("Customer ID:");
        id.setBounds(50, 100, 200, 30);
        id.setFont(new Font("Tahoma", Font.PLAIN, 20));
        id.setForeground(Color.white);
        panel.add(id);

        customerNumbers = new Choice();
        customerNumbers.setBounds(250, 95, 320, 30);
        customerNumbers.setFont(new Font("Tahoma", Font.BOLD, 24));
        customerNumbers.setBackground(new Color(3,45,48));
        customerNumbers.setForeground(Color.white);
        panel.add(customerNumbers);

        JLabel RoomNumber=new JLabel("Room Number:");
        RoomNumber.setBounds(50, 160, 200, 30);
        RoomNumber.setFont(new Font("Tahoma", Font.PLAIN, 20));
        RoomNumber.setForeground(Color.white);
        panel.add(RoomNumber);

        roomNumber = new JLabel();
        roomNumber.setBounds(250, 160, 200, 30);
        roomNumber.setFont(new Font("Tahoma", Font.BOLD, 24));
        roomNumber.setForeground(Color.white);
        panel.add(roomNumber);
        

        JLabel CheckInTime=new JLabel("Check-In Time:");
        CheckInTime.setBounds(50, 220, 200, 30);
        CheckInTime.setFont(new Font("Tahoma", Font.PLAIN, 20));
        CheckInTime.setForeground(Color.white);
        panel.add(CheckInTime);

        checkInTime= new JLabel();
        checkInTime.setBounds(250, 220, 400, 30);
        checkInTime.setFont(new Font("Tahoma", Font.BOLD, 24));
        checkInTime.setForeground(Color.white);
        panel.add(checkInTime);

        JLabel CheckOutTime=new JLabel("Check-Out Time:");
        CheckOutTime.setBounds(50, 280, 200, 30);
        CheckOutTime.setFont(new Font("Tahoma", Font.PLAIN, 20));
        CheckOutTime.setForeground(Color.white);
        panel.add(CheckOutTime);

        Date date=new Date();
        

        JLabel Time2=new JLabel(""+date);
        Time2.setBounds(250, 280, 400, 30);
        Time2.setFont(new Font("Tahoma", Font.BOLD, 24));
        Time2.setForeground(Color.white);
        panel.add(Time2);

        CO=new JButton("Check-Out");
        CO.setBackground(Color.BLACK);
        CO.setForeground(Color.WHITE);
        CO.setFont(new Font("Tahoma", Font.BOLD, 28));
        CO.setBounds(80,445,200,50);
        // Observer
        CO.addActionListener(event -> checkOutSelectedGuest());
        panel.add(CO);

        back=new JButton("Back");
        back.setFont(new Font("Tahoma", Font.BOLD, 28));
        back.setBackground(Color.BLACK);
        back.setForeground(Color.WHITE);
        back.addActionListener(event -> dispose());
        back.setBounds(320, 445, 200, 50);
        panel.add(back);

        check=new JButton("Check");
        check.setBackground(Color.BLACK);
        check.setForeground(Color.WHITE);
        check.setFont(new Font("Tahoma", Font.BOLD, 28));
        check.setBounds(560, 445, 200, 50);
        check.addActionListener(event -> loadSelectedGuestDetails());
        panel.add(check);

        customerNumbers.addItemListener(event -> clearGuestDetails());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setLayout(null);
        setSize( 1300, 600);
        setLocation(475,85);
        loadActiveGuests();
        setVisible(true);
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
