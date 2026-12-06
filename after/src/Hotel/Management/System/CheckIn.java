package Hotel.Management.System;

import Hotel.domain.guest.Guest;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import Hotel.ui.AppTheme;
import Hotel.ui.FormPanel;
import Hotel.ui.ScreenLayout;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;

public class CheckIn extends JFrame implements ActionListener{

    private static final Logger LOGGER = Logger.getLogger(CheckIn.class.getName());
    private final StayService stayService;
    private JComboBox<String> documentTypes;
    private JRadioButton r1,r2;
    private JTextField textFieldNumber,textFieldName,textFieldCountry,textFieldDeposit;
    private JComboBox<String> roomNumbers;
    private JLabel checkInTime;
    private JButton add,back;

    public CheckIn() {
        this(new StayService(new SqliteConnectionFactory(Path.of("hotel.db")),
                new JdbcGuestRepository(), new JdbcRoomRepository()));
    }

    CheckIn(StayService stayService) {
        this.stayService = Objects.requireNonNull(stayService);
        setTitle("New Customer Form");
        ScreenLayout page= new ScreenLayout(getTitle());
        FormPanel form= new FormPanel();
        documentTypes = new JComboBox<>(new String[] {"Passport", "CIN", "Residence Permit", "Driving License"});
        form.field("ID type", documentTypes);
        textFieldNumber = new JTextField(18);
        form.field("ID number", textFieldNumber);
        textFieldName = new JTextField(18);
        form.field("Name", textFieldName);
        r1= new JRadioButton("Male");
        r2= new JRadioButton("Female");
        ButtonGroup genders = new ButtonGroup();
        JPanel gender= new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        gender.setOpaque(false);
        for (JRadioButton option : new JRadioButton[]{r1, r2}) {
            option.setFont(AppTheme.bodyFont());
            option.setForeground(AppTheme.INK);
            option.setOpaque(false);
            genders.add(option);
            gender.add(option);
        }
        form.field("Gender", gender);
        textFieldCountry = new JTextField(18);
        form.field("Country", textFieldCountry);
        roomNumbers = new JComboBox<>();
        form.field("Room number", roomNumbers);
        checkInTime = new JLabel(new Date().toString());
        form.field("Checked in", checkInTime);
        textFieldDeposit = new JTextField(18);
        form.field("Deposit (dhs)", textFieldDeposit);
        page.body.add(ScreenLayout.scrollForm(form));
        add=AppTheme.button("Add", true);
        add.addActionListener(this);
        back=AppTheme.button("Back", false);
        back.addActionListener(this);
        page.footer.add(back, BorderLayout.LINE_START);
        page.footer.add(add, BorderLayout.LINE_END);
        roomNumbers.addActionListener(event ->
                add.setEnabled(roomNumbers.isEnabled() && roomNumbers.getSelectedItem() != null));
        page.open(this, 900, 700);
        loadAvailableRooms();
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (event.getSource() == add) {
            submitCheckIn();
        } else if (event.getSource() == back) {
            dispose();
        }
    }

    private void loadAvailableRooms() {
        String previouslySelected = (String) roomNumbers.getSelectedItem();
        setRoomSelectionEnabled(false);
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws SQLException {
                return stayService.availableRoomNumbers();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    List<String> availableRooms= get();
                    var model= new DefaultComboBoxModel<>(availableRooms.toArray(String[]::new));
                    if (previouslySelected != null) {
                        model.setSelectedItem(availableRooms.contains(previouslySelected)?
                                previouslySelected : null);
                    }
                    roomNumbers.setModel(model);
                    setRoomSelectionEnabled(!availableRooms.isEmpty());
                    if (availableRooms.isEmpty()) {
                        JOptionPane.showMessageDialog(CheckIn.this, "No rooms are currently available.");
                    }
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showFailure(failure);
                } catch (ExecutionException failure) {
                    showFailure(failure.getCause());
                }
            }
        }.execute();
    }

    private void submitCheckIn() {
        final Guest guest;
        try {
            String gender= r1.isSelected() ? r1.getText() : r2.isSelected() ? r2.getText() : null;
            guest= new Guest((String) documentTypes.getSelectedItem(), textFieldNumber.getText(),
                    textFieldName.getText(), gender, textFieldCountry.getText(),
                    (String) roomNumbers.getSelectedItem(), new Date().toString(),
                    new BigDecimal(textFieldDeposit.getText().strip()));
        } catch (NumberFormatException failure) {
            JOptionPane.showMessageDialog(this, "Deposit must be a valid non-negative number.",
                    "Check-in", JOptionPane.WARNING_MESSAGE);
            textFieldDeposit.requestFocusInWindow();
            return;
        } catch (IllegalArgumentException failure) {
            showFailure(failure);
            return;
        }

        checkInTime.setText(guest.checkInTime());
        setFormEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws SQLException {
                stayService.checkIn(guest);
                return null;
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    get();
                    JOptionPane.showMessageDialog(CheckIn.this, "New Customer Added Successfully");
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
                        loadAvailableRooms();
                    }
                }
            }
        }.execute();
    }

    private void setFormEnabled(boolean enabled) {
        documentTypes.setEnabled(enabled);
        textFieldNumber.setEnabled(enabled);
        textFieldName.setEnabled(enabled);
        r1.setEnabled(enabled);
        r2.setEnabled(enabled);
        textFieldCountry.setEnabled(enabled);
        textFieldDeposit.setEnabled(enabled);
        setRoomSelectionEnabled(enabled && roomNumbers.getItemCount() > 0);
        back.setEnabled(enabled);
        setDefaultCloseOperation(enabled ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
    }

    private void setRoomSelectionEnabled(boolean enabled) {
        roomNumbers.setEnabled(enabled);
        add.setEnabled(enabled && roomNumbers.getSelectedItem() != null);
    }

    private void showFailure(Throwable failure) {
        if (failure instanceof IllegalArgumentException || failure instanceof IllegalStateException) {
            JOptionPane.showMessageDialog(this, failure.getMessage(), "Check-in", JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, "Check-in database operation failed", failure);
            JOptionPane.showMessageDialog(this,
                    "The database operation could not be completed. Check the application log and database setup.",
                    "Check-in", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CheckIn::new);
    }
}
