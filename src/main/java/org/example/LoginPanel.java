
import javax.swing.*; 
import java.awt.*; 
import java.awt.event.ActionEvent; 
import java.awt.event.ActionListener; 

public class LoginPanel extends javax.swing.JPanel { 
    
    private JTextField usernameField; 
    private JPasswordField passwordField; 
    private JButton okButton; 
    private JButton createAccountButton;
    private JButton guestButton; 
    private MainFrame mainFrame; 
    
    public LoginPanel(MainFrame mainFrame){ 
        this.mainFrame = mainFrame; 
        initComponents(); 
    }
    
    private void initComponents(){ 
        setLayout(new GridBagLayout()); 
        setBackground(new Color(25, 60, 140)); 
        
        GridBagConstraints gbc = new GridBagConstraints(); 
        gbc.insets = new Insets(10, 10, 10, 10); 
        gbc.fill = GridBagConstraints.HORIZONTAL; 
        
        JLabel titleLabel = new JLabel("Log In", SwingConstants.CENTER); 
        titleLabel.setFont(new Font("Serif", Font.BOLD, 36)); 
        titleLabel.setForeground(Color.WHITE); 
        gbc.gridx = 0; 
        gbc.gridy = 0; 
        gbc.gridwidth = 2; 
        add(titleLabel, gbc); 
       
        usernameField = new JTextField(18); 
        usernameField.setFont(new Font("SansSerif", Font.PLAIN, 16)); 
        gbc.gridy = 1; 
        gbc.gridwidth = 2; 
        add(usernameField, gbc); 
        
        passwordField = new JPasswordField(18); 
        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 16)); 
        gbc.gridy = 2; 
        gbc.gridwidth = 2; 
        add(passwordField, gbc); 
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0)); 
        buttonPanel.setOpaque(false); 
        okButton = new JButton("OK"); 
        okButton.setPreferredSize(new Dimension(90, 35)); 
        okButton.addActionListener(new ActionListener(){ 
            @Override 
            public void actionPerformed(ActionEvent evt){ 
                okButtonActionPerformed(evt); } }); 
            createAccountButton = new JButton("Create Account");
            createAccountButton.setPreferredSize(new Dimension(140, 35));
            createAccountButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent evt) {
                    createAccountButtonActionPerformed(evt);
                }
            });
            guestButton = new JButton("Guest"); 
            guestButton.setPreferredSize(new Dimension(90, 35)); 
            guestButton.addActionListener(new ActionListener() { 
                @Override 
                public void actionPerformed(ActionEvent evt){ 
                    guestButtonActionPerformed(evt); 
                } 
            }); 
            
            buttonPanel.add(okButton);
            buttonPanel.add(createAccountButton);
            buttonPanel.add(guestButton); 
            gbc.gridy = 3; 
            gbc.gridwidth = 2; 
            add(buttonPanel, gbc); 
    } 
    
    private void okButtonActionPerformed(ActionEvent evt) { 
        String username = usernameField.getText().trim(); 
        String password = new String(passwordField.getPassword()); 
            if (!hasCredentials(username, password)) {
                JOptionPane.showMessageDialog(this, "Please enter both username and password.", "Input Error", JOptionPane.WARNING_MESSAGE); 
                return; 
            } 
            int userId = mainFrame.getDbController().loginUser(username, password); 
                if (userId != -1) { 
                    mainFrame.setGuestMode(false); 
                    mainFrame.setCurrentUserId(userId); 
                    mainFrame.showView("RECIPE_INSERT"); 
                } else { 
                    JOptionPane.showMessageDialog(this, "Invalid username or password.", "Authentication Failed", JOptionPane.ERROR_MESSAGE); 
                } 
    } 

    private void createAccountButtonActionPerformed(ActionEvent evt) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (!hasCredentials(username, password)) {
            JOptionPane.showMessageDialog(this, "Please enter both username and password.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (mainFrame.getDbController().registerUser(username, password)) {
            JOptionPane.showMessageDialog(this, "Account created. Please log in.", "Account Created", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Unable to create account. The username may already be in use, or a database error occurred.",
                    "Account Creation Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    static boolean hasCredentials(String username, String password) {
        return username != null && !username.trim().isEmpty() && password != null && !password.isEmpty();
    }

    private void guestButtonActionPerformed(ActionEvent evt) {
        mainFrame.setGuestMode(true); 
        mainFrame.setCurrentUserId(-1); 
        mainFrame.showView("RECIPE_INSERT");
    } 
}