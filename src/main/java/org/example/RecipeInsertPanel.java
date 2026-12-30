
import javax.swing.*; 
import java.awt.*; 
import java.awt.event.ActionEvent; 
import java.awt.event.ActionListener; 
import java.io.IOException;
import org.jsoup.HttpStatusException;

public class RecipeInsertPanel extends javax.swing.JPanel { 
    private JTextField urlTextField; 
    private JButton goButton;
    private JButton pasteSourceButton;
    private JButton savedRecipesButton;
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

        urlTextField = new JTextField("https://www.allrecipes.com/recipe/10813/best-chocolate-chip-cookies/", 40);
        urlTextField.setFont(new Font("SansSerif", Font.PLAIN, 14));

        goButton = new JButton("go");
        goButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        goButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                goButtonActionPerformed(evt);
            }
        });

        pasteSourceButton = new JButton("Paste page source");
        pasteSourceButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        pasteSourceButton.addActionListener(evt -> pasteSourceButtonActionPerformed());

        savedRecipesButton = new JButton("Saved Recipes");
        savedRecipesButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        savedRecipesButton.setEnabled(false);
        savedRecipesButton.addActionListener(evt -> mainFrame.showView("SAVED_RECIPES"));

        inputPanel.add(urlTextField);
        inputPanel.add(goButton);
        inputPanel.add(pasteSourceButton);
        inputPanel.add(savedRecipesButton);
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

    void updateSavedRecipesButtonState(boolean isGuestMode, int currentUserId) {
        savedRecipesButton.setEnabled(!isGuestMode && currentUserId != -1);
    }

    
    private void goButtonActionPerformed(java.awt.event.ActionEvent evt) {
        String targetUrl = urlTextField.getText().trim();

        if (!mainFrame.getWebController().validateURL(targetUrl)) {
            showNotification("Error: Please provide a valid HTTP/HTTPS URL.");
            return;
        }

        try {
            Recipe extractedRecipe = mainFrame.getWebController().extractRecipeFromURL(targetUrl);
            showImportedRecipe(extractedRecipe);
        } catch (HttpStatusException ex) {
            JOptionPane.showMessageDialog(this,
                    WebImportController.httpFailureMessage(ex.getStatusCode()),
                    "Recipe import rejected", JOptionPane.WARNING_MESSAGE);
        } catch (IOException | IllegalArgumentException ex) {
            showNotification("Extraction failed: " + errorMessage(ex));
        }
    }

    private void pasteSourceButtonActionPerformed() {
        JTextArea sourceArea = new JTextArea(18, 60);
        sourceArea.setLineWrap(false);
        JPanel pastePanel = new JPanel(new BorderLayout(8, 8));
        pastePanel.add(new JLabel("Paste the recipe page's HTML source. It will be processed only on this computer."), BorderLayout.NORTH);
        pastePanel.add(new JScrollPane(sourceArea), BorderLayout.CENTER);

        int result = JOptionPane.showConfirmDialog(this, pastePanel, "Paste recipe page source",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Recipe extractedRecipe = mainFrame.getWebController().extractRecipeFromHtml(sourceArea.getText());
            showImportedRecipe(extractedRecipe);
        } catch (IOException | IllegalArgumentException ex) {
            showNotification("Extraction failed: " + errorMessage(ex));
        }
    }

    private void showImportedRecipe(Recipe recipe) {
        hideNotification();
        mainFrame.getRecipeDetailPanel().setRecipe(recipe);
        mainFrame.showView("RECIPE_DETAIL");
    }

    private String errorMessage(Exception ex) {
        String message = ex.getMessage();
        return message == null || message.trim().isEmpty() ? ex.toString() : message;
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