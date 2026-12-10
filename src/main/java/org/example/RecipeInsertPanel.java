package org.example;
import javax.swing.*; 
import java.awt.*; 
import java.awt.event.ActionEvent; 
import java.awt.event.ActionListener; 

public class RecipeInsertPanel extends javax.swing.JPanel { 
    private JTextField urlTextField; 
    private JComboBox<String> websiteDropdown;
    private JButton goButton;
    private JPanel notificationBanner;
    private JLabel notificationLabel;
    private MainFrame mainFrame;

    public RecipeInsertPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(20, 20));
        setBackground(new Color(25, 60, 140));

        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 150));
        inputPanel.setOpaque(false);

        urlTextField = new JTextField("https://www.allrecipes.com/recipe/10813/best-chocolate-chip-cookies/", 25);
        urlTextField.setFont(new Font("SansSerif", Font.PLAIN, 14));

        String[] sites = { "AllRecipes", "SimplyRecipes", "StayAtHomeChef" };
        websiteDropdown = new JComboBox<>(sites);
        websiteDropdown.setFont(new Font("SansSerif", Font.PLAIN, 14));

        goButton = new JButton("go");
        goButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        goButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                goButtonActionPerformed(evt);
            }
        });

        inputPanel.add(urlTextField);
        inputPanel.add(websiteDropdown);
        inputPanel.add(goButton);
        add(inputPanel, BorderLayout.CENTER);

        notificationBanner = new JPanel(new FlowLayout(FlowLayout.LEFT));
        notificationBanner.setBackground(new Color(180, 80, 0));
        notificationLabel = new JLabel("! Notification: reason");
        notificationLabel.setForeground(Color.WHITE);
        notificationLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        notificationBanner.add(notificationLabel);
        notificationBanner.setVisible(false);

        add(notificationBanner, BorderLayout.SOUTH);
    }

    
 private void goButtonActionPerformed(java.awt.event.ActionEvent evt) {
    String targetUrl = urlTextField.getText().trim();

    if (!mainFrame.getWebController().validateURL(targetUrl)) {
        showNotification("Error: Please provide a valid HTTP/HTTPS URL.");
        return;
    }

    try {
        hideNotification();
        Recipe extractedRecipe = mainFrame.getWebController().extractRecipeFromURL(targetUrl);
        mainFrame.getRecipeDetailPanel().setRecipe(extractedRecipe);
        mainFrame.showView("RECIPE_DETAIL");
    } catch (Throwable ex) {
        ex.printStackTrace();

        String msg = ex.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            msg = ex.toString(); 
        }
        showNotification("Extraction failed: " + msg);
    }
}
    public void showNotification(String message) {
        notificationLabel.setText("! " + message);
        notificationBanner.setVisible(true);
        revalidate();
    }

    public void hideNotification() {
        notificationBanner.setVisible(false);
        revalidate();
    }
    
    
}