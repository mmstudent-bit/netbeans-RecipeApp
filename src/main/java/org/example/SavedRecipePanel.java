package org.example; 
import javax.swing.*; 
import javax.swing.event.ListSelectionEvent; 
import javax.swing.event.ListSelectionListener; 
import java.awt.*; 
import java.awt.event.ActionEvent; 
import java.awt.event.ActionListener; 
import java.util.List; 

    public class SavedRecipePanel extends javax.swing.JPanel { 
        private JButton addRecipeButton;
        private JTextField searchTextField; 
        private JButton searchButton; 
        private JList<Recipe> savedRecipesList;
    private DefaultListModel<Recipe> listModel;
    private MainFrame mainFrame;

    
    public SavedRecipePanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(15, 15));
        setBackground(new Color(25, 60, 140));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        topPanel.setOpaque(false);

        addRecipeButton = new JButton("Add Recipe");
        addRecipeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                addRecipeButtonActionPerformed(evt);
            }
        });

        searchTextField = new JTextField(20);
        searchButton = new JButton("Search");
        searchButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                searchButtonActionPerformed(evt);
            }
        });

        topPanel.add(addRecipeButton);
        topPanel.add(searchTextField);
        topPanel.add(searchButton);
        add(topPanel, BorderLayout.NORTH);

        listModel = new DefaultListModel<>();
        savedRecipesList = new JList<>(listModel);
        savedRecipesList.setFont(new Font("SansSerif", Font.PLAIN, 16));
        savedRecipesList.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent evt) {
                savedRecipesListValueChanged(evt);
            }
        });

        add(new JScrollPane(savedRecipesList), BorderLayout.CENTER);
    }

    private void addRecipeButtonActionPerformed(ActionEvent evt) {
        mainFrame.showView("RECIPE_INSERT");
    }

    private void searchButtonActionPerformed(ActionEvent evt) {
        String keyword = searchTextField.getText().trim();
        int userId = mainFrame.getCurrentUserId();
        if (userId != -1) {
            listModel.clear();
            List<Recipe> results = mainFrame.getDbController().searchRecipes(userId, keyword);
            for (Recipe r : results) {
                listModel.addElement(r);
            }
        }
    }

    private void savedRecipesListValueChanged(ListSelectionEvent evt) {
        if (!evt.getValueIsAdjusting() && savedRecipesList.getSelectedValue() != null) {
            Recipe selected = savedRecipesList.getSelectedValue();
            mainFrame.getRecipeDetailPanel().setRecipe(selected);
            mainFrame.showView("RECIPE_DETAIL");
        }
    }

    public void refreshRecipes() {
        listModel.clear();
        int userId = mainFrame.getCurrentUserId();
        if (userId != -1) {
            List<Recipe> recipes = mainFrame.getDbController().getSavedRecipesByUser(userId);
            for (Recipe r : recipes) {
                listModel.addElement(r);
            }
        }
    }
}