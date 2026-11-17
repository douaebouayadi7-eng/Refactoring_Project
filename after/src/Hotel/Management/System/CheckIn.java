package Hotel.Management.System;

import Hotel.domain.guest.Guest;
import Hotel.infrastructure.db.SqliteConnectionFactory;
import Hotel.repository.guest.JdbcGuestRepository;
import Hotel.repository.room.JdbcRoomRepository;
import Hotel.service.guest.StayService;
import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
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
        ImageIcon logo = new ImageIcon(getClass().getResource("/icon/favicon.png"));
        setIconImage(logo.getImage());
       JPanel panel=new JPanel();
       panel.setBounds(5,5,1290,590);
       panel.setBackground(new Color(3,45,48));
       panel.setLayout(null);    
       add(panel);

       ImageIcon img = new ImageIcon(ClassLoader.getSystemResource("icon/check.png"));
       Image scaledImg = img.getImage().getScaledInstance(300, 300, Image.SCALE_DEFAULT);
       ImageIcon scaledIcon = new ImageIcon(scaledImg);
       JLabel imageLabel = new JLabel(scaledIcon);
       imageLabel.setBounds(900, 150, 300, 300);
       panel.add(imageLabel);

       JLabel title = new JLabel("New Customer Form");
       title.setBounds(118,11,460,90);
       title.setFont(new Font("Tahoma", Font.BOLD, 40));
       title.setForeground(Color.WHITE);
       panel.add(title);
       
       JLabel labelID = new JLabel("ID :");
       labelID.setBounds(50,120,150,30);
       labelID.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelID.setForeground(Color.WHITE);
       panel.add(labelID);
       documentTypes = new JComboBox<>(new String[] {"Passport", "Aadhar Card", "Voter ID", "Driving License"});
       documentTypes.setFont(new Font("Tahoma", Font.BOLD, 18));
       documentTypes.setBounds(300, 120, 350, 30);
       documentTypes.setForeground(Color.WHITE);
       documentTypes.setBackground(new Color(16,108,115));
       panel.add(documentTypes);

       JLabel labelNumber = new JLabel("Id Number :");
       labelNumber.setBounds(50,160,150,30);
       labelNumber.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelNumber.setForeground(Color.WHITE);
       panel.add(labelNumber);
       textFieldNumber = new JTextField();
       textFieldNumber.setFont(new Font("Tahoma", Font.PLAIN, 18));
       textFieldNumber.setBounds(300, 160, 350, 30);
       textFieldNumber.setForeground(Color.WHITE);
       textFieldNumber.setBackground(new Color(16,108,115));
       panel.add(textFieldNumber);

       JLabel labelName = new JLabel("Name :");
       labelName.setBounds(50,200,150,30);
       labelName.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelName.setForeground(Color.WHITE);
       panel.add(labelName);
       textFieldName = new JTextField();
       textFieldName.setBounds(300, 200, 350, 30);
       textFieldName.setFont(new Font("Tahoma", Font.PLAIN, 18));
       textFieldName.setForeground(Color.WHITE);
       textFieldName.setBackground(new Color(16,108,115));
       panel.add(textFieldName);

       JLabel labelGender = new JLabel("Gender :");
       labelGender.setBounds(50,240,150,30);
       labelGender.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelGender.setForeground(Color.WHITE);
       panel.add(labelGender);
       r1= new JRadioButton("Male");
       r1.setFont(new Font("Tahoma", Font.BOLD, 18));
       r1.setBounds(300, 240, 100, 30);
       r1.setBackground(new Color(3,45,48));
       r1.setForeground(Color.white);
       panel.add(r1);
       r2= new JRadioButton("Female");
       r2.setBounds(400, 240, 350, 30);
       r2.setFont(new Font("Tahoma", Font.BOLD, 18));
       r2.setBackground(new Color(3,45,48));
       r2.setForeground(Color.white);
       panel.add(r2);
       ButtonGroup genders = new ButtonGroup();
       genders.add(r1);
       genders.add(r2);

       JLabel labelCountry = new JLabel("Country :");
       labelCountry.setBounds(50,280,150,30);
       labelCountry.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelCountry.setForeground(Color.WHITE);
       panel.add(labelCountry);
       textFieldCountry = new JTextField();
       textFieldCountry.setFont(new Font("Tahoma", Font.PLAIN, 18));
       textFieldCountry.setBounds(300, 280, 350, 30);
       textFieldCountry.setForeground(Color.WHITE);
       textFieldCountry.setBackground(new Color(16,108,115));
       panel.add(textFieldCountry);

       JLabel labelRoom= new JLabel("Allocated Room Number :");
       labelRoom.setBounds(50,320,200,30);
       labelRoom.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelRoom.setForeground(Color.WHITE);
       panel.add(labelRoom);
       roomNumbers = new JComboBox<>();
       roomNumbers.setBounds(300,320,350,30);
       roomNumbers.setFont(new Font("Tahoma", Font.BOLD, 18));
       roomNumbers.setForeground(Color.WHITE);
       roomNumbers.setBackground(new Color(16,108,115));
       panel.add(roomNumbers);

       JLabel labelCIS=new JLabel("Checked-In :");
       labelCIS.setBounds(50,360,150,30);
       labelCIS.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelCIS.setForeground(Color.WHITE);
       panel.add(labelCIS);

       checkInTime = new JLabel(new Date().toString());
       checkInTime.setBounds(300,360,350,30);
       checkInTime.setForeground(Color.WHITE);
       checkInTime.setFont(new Font("Tahoma", Font.BOLD, 18));
       panel.add(checkInTime);

       JLabel labelDeposit=new JLabel("Deposit :");
       labelDeposit.setBounds(50,400,150,30);
       labelDeposit.setFont(new Font("Tahoma", Font.PLAIN, 16));
       labelDeposit.setForeground(Color.WHITE);
       panel.add(labelDeposit);
       textFieldDeposit = new JTextField();
       textFieldDeposit.setBounds(300, 400, 350, 30);
       textFieldDeposit.setFont(new Font("Tahoma", Font.PLAIN, 18));
       textFieldDeposit.setForeground(Color.WHITE);
       textFieldDeposit.setBackground(new Color(16,108,115));
       panel.add(textFieldDeposit);

       add=new JButton("Add");
       add.setFont(new Font("Tahoma",Font.BOLD,25));
       add.setBounds(50,500,200,50);
       add.addActionListener(this);
       add.setBackground(Color.BLACK);
       add.setForeground(Color.WHITE);
       panel.add(add);

       back=new JButton("Back");
       back.setFont(new Font("Tahoma",Font.BOLD,25));
       back.setBounds(300,500,200,50);
       back.addActionListener(this);
       back.setBackground(Color.BLACK);
       back.setForeground(Color.WHITE);
       panel.add(back);

        roomNumbers.addActionListener(event ->
                add.setEnabled(roomNumbers.isEnabled() && roomNumbers.getSelectedItem() != null));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setLayout(null);
        setSize(1300,600);
        setLocation(475,85);
        loadAvailableRooms();
        setVisible(true);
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
