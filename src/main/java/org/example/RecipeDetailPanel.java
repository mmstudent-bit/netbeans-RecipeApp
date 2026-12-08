package org.example; 
import javax.swing.*; 
import javax.swing.event.ChangeEvent; 
import javax.swing.event.ChangeListener; 
import java.awt.*; 
import java.awt.event.ActionEvent; 
import java.awt.event.ActionListener;  

    public class RecipeDetailPanel extends javax.swing.JPanel { 
        private JTextField recipeTitleField; 
        private JTextArea ingredientsTextArea; 
        private JTextArea stepsTextArea; 
        private JLabel macrosLabel; 
        private JButton saveRecipeButton; 
        private JSpinner servingSpinner; 
        private Recipe currentRecipe; 
        private MainFrame mainFrame; 
        private int currentServings; 
        
        public RecipeDetailPanel(MainFrame mainFrame) { 
            this.mainFrame = mainFrame; initComponents(); 
        } 
        
        private void initComponents() { 
            setLayout(new BorderLayout(15, 15)); 
            setBackground(new Color(25, 60, 140)); 
            JPanel topPanel = new JPanel(new BorderLayout()); 
            topPanel.setOpaque(false); 
            recipeTitleField = new JTextField("Recipe Details"); 
            recipeTitleField.setFont(new Font("Serif", Font.BOLD, 22)); 
            JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT)); 
            rightControls.setOpaque(false); JLabel servingLabel = new JLabel("Servings:"); 
            servingLabel.setForeground(Color.WHITE); 
            servingSpinner = new JSpinner(new SpinnerNumberModel(4, 1, 100, 1)); 
            servingSpinner.addChangeListener(new ChangeListener() { 
                @Override 
                public void stateChanged(ChangeEvent evt) { 
                    servingSpinnerStateChanged(evt); 
                } 
            }); 
            saveRecipeButton = new JButton("Save Recipe"); 
            saveRecipeButton.addActionListener(new ActionListener() { 
                @Override
                public void actionPerformed(ActionEvent evt) { 
                    saveRecipeButtonActionPerformed(evt); 
                } 
            }); 
            
            rightControls.add(servingLabel); 
            rightControls.add(servingSpinner); 
            rightControls.add(saveRecipeButton); 
            topPanel.add(recipeTitleField, BorderLayout.WEST); 
            topPanel.add(rightControls, BorderLayout.EAST); 
            add(topPanel, BorderLayout.NORTH); 
            JPanel contentGrid = new JPanel(new GridLayout(1, 2, 20, 0)); 
            contentGrid.setOpaque(false); 
            JPanel leftPanel = new JPanel(new GridLayout(2, 1, 10, 10)); 
            leftPanel.setOpaque(false); ingredientsTextArea = new JTextArea(); 
            ingredientsTextArea.setFont(new Font("SansSerif", Font.PLAIN, 14)); 
            stepsTextArea = new JTextArea(); 
            stepsTextArea.setFont(new Font("SansSerif", Font.PLAIN, 14)); 
            leftPanel.add(new JScrollPane(ingredientsTextArea)); 
            leftPanel.add(new JScrollPane(stepsTextArea)); 
            JPanel rightPanel = new JPanel(new BorderLayout()); 
            rightPanel.setBackground(Color.DARK\_GRAY);
            macrosLabel = new JLabel();
            macrosLabel.setForeground(Color.WHITE); 
            macrosLabel.setFont(new Font("SansSerif", Font.PLAIN, 16)); 
            macrosLabel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20)); 
            rightPanel.add(macrosLabel, BorderLayout.CENTER); 
            contentGrid.add(leftPanel); 
            contentGrid.add(rightPanel); 
            add(contentGrid, BorderLayout.CENTER); 
        } 
        
        public void setRecipe(Recipe recipe) { 
            this.currentRecipe = recipe; 
            this.currentServings = recipe.getServings(); 
            this.servingSpinner.setValue(currentServings); 
            this.recipeTitleField.setText(recipe.getRecipeName()); 
            updateIngredientsDisplay(); 
            updateStepsDisplay(); 
            updateMacroDisplay(); 
        } 
        
        private void servingSpinnerStateChanged(ChangeEvent evt) { 
            if (currentRecipe == null) return; 
            int newServings = (Integer) servingSpinner.getValue(); 
            if (newServings != currentServings &amp;&amp; currentServings &gt; 0) { 
                double scaleFactor = (double) newServings / (double) currentServings; 
                currentRecipe.scalePortions(scaleFactor); 
                this.currentServings = newServings;
                updateIngredientsDisplay(); 
                updateMacroDisplay(); 
        } 
    } 
        private void saveRecipeButtonActionPerformed(ActionEvent evt) { 
            if (currentRecipe == null) return; 
            currentRecipe.setRecipeName(recipeTitleField.getText().trim()); 
            boolean success = mainFrame.getDbController().saveRecipe(currentRecipe, mainFrame.getCurrentUserId()); 
                if (success) { 
                    JOptionPane.showMessageDialog(this, "Recipe Saved Successfully!", "Success", JOptionPane.INFORMATION_MESSAGE); 
                    mainFrame.showView("SAVED_RECIPES"); 
                } else { 
                    JOptionPane.showMessageDialog(this, "Failed to save recipe to database.", "Database Error", JOptionPane.ERROR_MESSAGE); 
                } 
        } 
        
        private void updateIngredientsDisplay() { 
            StringBuilder sb = new StringBuilder("Ingredients:\\n"); 
            for (RecipeIngredient ri : currentRecipe.getIngredients()) { 
                sb.append("- ").append(ri.getFormattedLineItem()).append("\\n"); 
            } 
            
            ingredientsTextArea.setText(sb.toString()); 
        }
        
        private void updateStepsDisplay() { 
            StringBuilder sb = new StringBuilder("Instructions:\\n"); 
            for (RecipeStep step : currentRecipe.getSteps()) { 
                sb.append(step.getFormattedStep()).append("\\n"); 
            } 
            
            stepsTextArea.setText(sb.toString()); 
        } 
        
        private void updateMacroDisplay() { 
            if (currentRecipe == null) return; 
            double calories = currentRecipe.calculateTotalCalories(); 
            double protein = currentRecipe.calculateTotalProtein(); 
            double fat = currentRecipe.calculateTotalFat(); 
            double carbs = currentRecipe.calculateTotalCarbs(); 
            macrosLabel.setText(String.format("<h2>Nutritional Breakdown</h2><hr /><br />" + 
                    "<b>Total Calories:</b> %.1f kcal<br /><br />" + 
                    "<b>Protein:</b> %.1f g<br /><br />" + 
                    "<b>Fat:</b> %.1f g<br /><br />" + 
                    "<b>Carbohydrates:</b> %.1f g", calories, protein, fat, carbs)); 
        } 
        
        public void updateViewForUserRole(boolean isGuest) { 
            saveRecipeButton.setVisible(!isGuest); 
        } 
    
    }