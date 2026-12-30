
import javax.swing.*;
import java.awt.*;



public class MainFrame extends javax.swing.JFrame{ 
    private CardLayout cardLayout;
    private JPanel containerPanel;
    private DatabaseController dbController; 
    private WebImportController webController; 
    private int currentUserId = -1; 
    private boolean isGuestMode = false; 

    private LoginPanel loginPanel; 
    private RecipeInsertPanel recipeInsertPanel; 
    private RecipeDetailPanel recipeDetailPanel; 
    private SavedRecipePanel savedRecipesPanel;

public MainFrame() { 
     initComponents();
    } 


private void initComponents(){ 
    dbController = new DatabaseController("data.db"); 
    webController = new WebImportController(); 
    
    setTitle("Recipe Customizer"); 
    setSize(900, 650); 
    setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE); 
    setLocationRelativeTo(null); 
    
    cardLayout = new CardLayout(); 
    containerPanel = new JPanel(cardLayout); 
    
    loginPanel = new LoginPanel(this); 
    recipeInsertPanel = new RecipeInsertPanel(this); 
    recipeDetailPanel = new RecipeDetailPanel(this); 
    savedRecipesPanel = new SavedRecipePanel(this);
    
    containerPanel.add(loginPanel, "LOGIN"); 
    containerPanel.add(recipeInsertPanel, "RECIPE_INSERT"); 
    containerPanel.add(recipeDetailPanel, "RECIPE_DETAIL"); 
    containerPanel.add(savedRecipesPanel, "SAVED_RECIPES"); 
    
    add(containerPanel);
    cardLayout.show(containerPanel, "LOGIN"); 
}
    
    public void showView(String viewName) { 
        if ("RECIPE_INSERT".equals(viewName)) {
            recipeInsertPanel.updateSavedRecipesButtonState(isGuestMode, currentUserId);
        } else if ("RECIPE_DETAIL".equals(viewName)) {
            recipeDetailPanel.updateViewForUserRole(isGuestMode);
        } else if ("SAVED_RECIPES".equals(viewName)) {
            savedRecipesPanel.refreshRecipes(); 
        }
        cardLayout.show(containerPanel, viewName);
    } 
    
    public DatabaseController getDbController() {
        return dbController; 
    } 
    
    public WebImportController getWebController() { 
        return webController; 
    } 
    
    public RecipeDetailPanel getRecipeDetailPanel() { 
        return recipeDetailPanel; 
    } 
    
    public SavedRecipePanel getSavedRecipesPanel() { 
        return savedRecipesPanel; 
    } 
    
    public int getCurrentUserId() { 
        return currentUserId; 
    } 
    
    public void setCurrentUserId(int currentUserId) { 
        this.currentUserId = currentUserId; 
    } 
    
    public boolean isGuestMode() { 
        return isGuestMode; 
    } 
    
    public void setGuestMode(boolean isGuestMode) { 
        this.isGuestMode = isGuestMode; 
    } 
    
    public static void main(String args[]) { 
        java.awt.EventQueue.invokeLater(new Runnable() { 
            @Override
            public void run() { 
                new MainFrame().setVisible(true); 
            } 
        }); 
    } 
}