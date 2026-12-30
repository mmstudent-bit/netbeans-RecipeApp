import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

    public class RecipeDetailPanel extends JPanel {
        private static final Pattern LEADING_INGREDIENT_AMOUNT = Pattern.compile(
                "^(\\s*)((?:\\d+\\s+)?\\d+/\\d+|(?:\\d+\\s*)?[¼½¾⅓⅔⅛⅜⅝⅞]|\\d+(?:\\.\\d+)?)(?=\\s|$)(.*)$");

         private JTextField titleField;
         private JSpinner servingsSpinner;
         private JButton saveRecipeButton;
         private JButton newRecipeButton;
         private MainFrame mainFrame;
         private Recipe currentRecipe;
         private RecipeSaveHandler recipeSaveHandler;
         private ViewNavigator viewNavigator;
         private SaveFailureReporter saveFailureReporter;
         private SaveFailureDetailProvider saveFailureDetailProvider;

         private DefaultListModel<String> ingredientsListModel;
         private JList<String> ingredientsList;
         private JTextArea stepsTextArea;

        private JEditorPane macroHtmlPane;
        private MacroPieChartPanel chartPanel;

        private int baseServings = 1;
        private int ingredientBaseServings = 1;
        private List<String> rawIngredientLines = List.of();
        private double baseCalories = 0.0;
        private double baseProtein = 0.0;
        private double baseFat = 0.0;
        private double baseCarbs = 0.0;

        public RecipeDetailPanel(MainFrame mainFrame) {
            this(mainFrame,
                    mainFrame == null ? null : recipe -> mainFrame.getDbController().saveRecipe(recipe, mainFrame.getCurrentUserId()),
                    mainFrame == null ? null : mainFrame::showView,
                    null);
        }

        RecipeDetailPanel(MainFrame mainFrame, RecipeSaveHandler recipeSaveHandler,
                          ViewNavigator viewNavigator, SaveFailureReporter saveFailureReporter) {
            this(mainFrame, recipeSaveHandler, viewNavigator, saveFailureReporter, null);
        }

        RecipeDetailPanel(MainFrame mainFrame, RecipeSaveHandler recipeSaveHandler,
                          ViewNavigator viewNavigator, SaveFailureReporter saveFailureReporter,
                          SaveFailureDetailProvider saveFailureDetailProvider) {
            this.mainFrame = mainFrame;
            this.recipeSaveHandler = recipeSaveHandler != null ? recipeSaveHandler : recipe -> false;
            this.viewNavigator = viewNavigator != null ? viewNavigator : view -> { };
            this.saveFailureReporter = saveFailureReporter != null ? saveFailureReporter
                    : message -> JOptionPane.showMessageDialog(this, message, "Save Failed", JOptionPane.ERROR_MESSAGE);
            this.saveFailureDetailProvider = saveFailureDetailProvider != null ? saveFailureDetailProvider
                    : mainFrame != null ? mainFrame.getDbController()::getLastSaveError : () -> "";
            setLayout(new BorderLayout(10, 10));
            setBorder(new EmptyBorder(10, 10, 10, 10));
            setBackground(new Color(245, 247, 250));
            initComponents();
            layoutComponents();
        }

        private void initComponents() {
            titleField = new JTextField(20);
            titleField.setFont(new Font("SansSerif", Font.BOLD, 16));
            servingsSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 500, 1));

            servingsSpinner.addChangeListener(e -> onServingsChanged());
            saveRecipeButton = new JButton("Save Recipe");
            saveRecipeButton.setBackground(new Color(41, 128, 185));
            saveRecipeButton.setForeground(Color.WHITE);
            saveRecipeButton.setFocusPainted(false);
            saveRecipeButton.addActionListener(e -> onSaveClicked());
            newRecipeButton = new JButton("New Recipe");
            newRecipeButton.addActionListener(e -> mainFrame.showView("RECIPE_INSERT"));


            ingredientsListModel = new DefaultListModel<>();
            ingredientsList = new JList<>(ingredientsListModel);
            ingredientsList.setFont(new Font("SansSerif", Font.PLAIN, 13));
            stepsTextArea = new JTextArea();
            stepsTextArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
            stepsTextArea.setLineWrap(true); stepsTextArea.setWrapStyleWord(true);

            macroHtmlPane = new JEditorPane();
            macroHtmlPane.setContentType("text/html");
            macroHtmlPane.setEditable(false);
            macroHtmlPane.setOpaque(false);

            chartPanel = new MacroPieChartPanel(0, 0, 0);
        }

        private void layoutComponents() {
            JPanel headerPanel = new JPanel(new BorderLayout(10, 0));
            headerPanel.setOpaque(false);

            JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            leftHeader.setOpaque(false);
            leftHeader.add(new JLabel("Recipe Title:"));
            leftHeader.add(titleField);
            leftHeader.add(new JLabel("Servings:"));
            leftHeader.add(servingsSpinner);
            headerPanel.add(leftHeader, BorderLayout.WEST);
            JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            actionPanel.setOpaque(false);
            actionPanel.add(newRecipeButton);
            actionPanel.add(saveRecipeButton);
            headerPanel.add(actionPanel, BorderLayout.EAST);
            add(headerPanel, BorderLayout.NORTH);

            JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
            mainSplit.setResizeWeight(0.55);
            mainSplit.setContinuousLayout(true);

            JPanel leftContainer = new JPanel(new GridLayout(2, 1, 0, 10));
            leftContainer.setOpaque(false);

            JScrollPane ingScroll = new JScrollPane(ingredientsList);
            ingScroll.setBorder(createCustomTitle("Ingredients"));
            leftContainer.add(ingScroll);

            JScrollPane stepsScroll = new JScrollPane(stepsTextArea);
            stepsScroll.setBorder(createCustomTitle("Steps / Directions"));
            leftContainer.add(stepsScroll);

            mainSplit.setLeftComponent(leftContainer);

            JPanel rightContainer = new JPanel(new BorderLayout(10, 10));
            rightContainer.setBorder(createCustomTitle("Nutritional Breakdown"));
            rightContainer.setBackground(Color.WHITE);

            JScrollPane macroScroll = new JScrollPane(macroHtmlPane);
            macroScroll.setBorder(null);
            macroScroll.setPreferredSize(new Dimension(250, 120));

            rightContainer.add(macroScroll, BorderLayout.NORTH);
            rightContainer.add(chartPanel, BorderLayout.CENTER);

            mainSplit.setRightComponent(rightContainer);
            add(mainSplit, BorderLayout.CENTER);
        }

        private TitledBorder createCustomTitle(String title) {
            return BorderFactory.createTitledBorder(
                    BorderFactory.createEtchedBorder(), title, TitledBorder.LEFT, TitledBorder.TOP,
                    new Font("SansSerif", Font.BOLD, 14), new Color(41, 128, 185));
        }

        public void updateViewForUserRole(boolean isGuest) {
            saveRecipeButton.setEnabled(!isGuest);
        }

        public void setRecipe(Recipe recipe) {
            if (recipe == null) {
                displayRecipe("", 1, "", "", 0.0, 0.0, 0.0, 0.0);
                return;
            }

            StringBuilder rawSteps = new StringBuilder();
            List<RecipeStep> steps = recipe.getSteps();
            if (steps != null) {
                for (RecipeStep step : steps) {
                    if (step != null && step.getInstruction() != null) {
                        rawSteps.append(step.getInstruction()).append("\n");
                    }
                }
            }

            boolean hasIngredients = recipe.getIngredients() != null;
            displayRecipe(recipe.getRecipeName(), recipe.getServings(), "", rawSteps.toString(),
                    hasIngredients ? recipe.calculateTotalCalories() : 0.0,
                    hasIngredients ? recipe.calculateTotalProtein() : 0.0,
                    hasIngredients ? recipe.calculateTotalFat() : 0.0,
                    hasIngredients ? recipe.calculateTotalCarbs() : 0.0);
            currentRecipe = recipe;
            ingredientBaseServings = Math.max(1, recipe.getServings());
            updateIngredientDisplay();
        }

        private boolean isImportedIngredientLine(Recipe recipe, RecipeIngredient ingredient) {
            Ingredient baseIngredient = ingredient.getIngredient();
            String ingredientName = baseIngredient != null ? baseIngredient.getIngredientName() : null;
            String description = recipe.getDescription();
            return description != null && description.startsWith("Imported from ")
                    && "portion".equals(ingredient.getUnit())
                    && ingredientName != null
                    && ingredientName.equals(ingredient.getPreparationNote());
        }

        public void displayRecipe(String title, int servings, String rawIngredientsText,
                                  String rawStepsText, double cals, double protein, double fat, double carbs) {
            currentRecipe = null;
            titleField.setText(RecipeDataCleaner.cleanText(title));

            int requestedServings = Math.max(1, servings);
            this.baseServings = Math.min(500, requestedServings);
            this.ingredientBaseServings = requestedServings;
            double servingsScale = (double) baseServings / requestedServings;
            this.baseCalories = cals * servingsScale;
            this.baseProtein = protein * servingsScale;
            this.baseFat = fat * servingsScale;
            this.baseCarbs = carbs * servingsScale;

            ingredientsListModel.clear();
            rawIngredientLines = List.of();
            servingsSpinner.setValue(baseServings);
            rawIngredientLines = RecipeDataCleaner.parseLines(rawIngredientsText);
            updateIngredientDisplay();

            List<String>parsedSteps = RecipeDataCleaner.parseLines(rawStepsText);
            StringBuilder stepsFormatted = new StringBuilder();
            int stepCount = 1;
            for (String step : parsedSteps) {
                stepsFormatted.append(stepCount++).append(". ").append(step).append("\n\n");
            }
            stepsTextArea.setText(stepsFormatted.toString().trim());

            updateNutritionalDisplay(1.0);
        }

        private void onServingsChanged() {
            int currentServings = (Integer) servingsSpinner.getValue();
            double scaleFactor = (double) currentServings / baseServings;
            updateIngredientDisplay();
            updateNutritionalDisplay(scaleFactor);
        }

        private void updateIngredientDisplay() {
            ingredientsListModel.clear();
            int currentServings = (Integer) servingsSpinner.getValue();
            double servingScale = (double) currentServings / Math.max(1, ingredientBaseServings);

            if (currentRecipe == null) {
                for (String line : rawIngredientLines) {
                    ingredientsListModel.addElement("• " + scaleIngredientText(line, servingScale));
                }
                return;
            }

            if (currentRecipe.getIngredients() == null) {
                return;
            }

            for (RecipeIngredient ingredient : currentRecipe.getIngredients()) {
                if (ingredient == null) {
                    continue;
                }

                if (isImportedIngredientLine(currentRecipe, ingredient)) {
                    String line = ingredient.getIngredient().getIngredientName();
                    ingredientsListModel.addElement("• " + scaleIngredientText(line,
                            ingredient.getQuantity() * servingScale));
                } else {
                    RecipeIngredient scaledIngredient = new RecipeIngredient(ingredient.getRecipeIngredientId(),
                            ingredient.getRecipeId(), ingredient.getIngredient(),
                            ingredient.getQuantity() * servingScale, ingredient.getUnit(),
                            ingredient.getPreparationNote());
                    ingredientsListModel.addElement("• " + scaledIngredient.getFormattedLineItem());
                }
            }
        }

        private String scaleIngredientText(String line, double factor) {
            if (Math.abs(factor - 1.0) < 0.000001) {
                return line;
            }

            Matcher matcher = LEADING_INGREDIENT_AMOUNT.matcher(line);
            if (!matcher.matches()) {
                return line + " (×" + formatAmount(factor) + ")";
            }

            try {
                double scaledAmount = parseIngredientAmount(matcher.group(2)) * factor;
                return matcher.group(1) + formatAmount(scaledAmount) + matcher.group(3);
            } catch (NumberFormatException exception) {
                return line + " (×" + formatAmount(factor) + ")";
            }
        }

        private double parseIngredientAmount(String amount) {
            String trimmedAmount = amount.trim();
            int separator = trimmedAmount.lastIndexOf(' ');
            if (separator > 0) {
                return Double.parseDouble(trimmedAmount.substring(0, separator).trim())
                        + parseIngredientAmount(trimmedAmount.substring(separator + 1));
            }

            int fractionIndex = trimmedAmount.indexOf('/');
            if (fractionIndex >= 0) {
                double numerator = Double.parseDouble(trimmedAmount.substring(0, fractionIndex));
                double denominator = Double.parseDouble(trimmedAmount.substring(fractionIndex + 1));
                return numerator / denominator;
            }

            int glyphIndex = -1;
            for (int i = 0; i < trimmedAmount.length(); i++) {
                if ("¼½¾⅓⅔⅛⅜⅝⅞".indexOf(trimmedAmount.charAt(i)) >= 0) {
                    glyphIndex = i;
                    break;
                }
            }
            if (glyphIndex >= 0) {
                double whole = glyphIndex == 0 ? 0.0
                        : Double.parseDouble(trimmedAmount.substring(0, glyphIndex).trim());
                return whole + fractionValue(trimmedAmount.charAt(glyphIndex));
            }

            return Double.parseDouble(trimmedAmount);
        }

        private double fractionValue(char fraction) {
            return switch (fraction) {
                case '¼' -> 0.25;
                case '½' -> 0.5;
                case '¾' -> 0.75;
                case '⅓' -> 1.0 / 3.0;
                case '⅔' -> 2.0 / 3.0;
                case '⅛' -> 0.125;
                case '⅜' -> 0.375;
                case '⅝' -> 0.625;
                case '⅞' -> 0.875;
                default -> throw new NumberFormatException("Unsupported fraction: " + fraction);
            };
        }

        private String formatAmount(double amount) {
            String formatted = String.format(Locale.ROOT, "%.3f", amount);
            while (formatted.contains(".") && formatted.endsWith("0")) {
                formatted = formatted.substring(0, formatted.length() - 1);
            }
            if (formatted.endsWith(".")) {
                formatted = formatted.substring(0, formatted.length() - 1);
            }
            return formatted;
        }

        private void updateNutritionalDisplay(double factor) {
            double currentCals = baseCalories * factor;
            double currentProtein = baseProtein * factor;
            double currentFat = baseFat * factor;
            double currentCarbs = baseCarbs * factor;

            String htmlContent = String.format(
                    "<html><body style ='font-family:SansSerif; font-size:11px; color:#2c3e50:'>" +
                            "<h3 style='margin-bottom:5px color:#2980b9;'>Macro Summary</h3><hr />" +
                            "<b>Calories:</b> %.0f kcal<br />" +
                            "<b>Protein:</b> %.1f g<br />" +
                            "<b>Fat:</b> %.1f g<br />" +
                            "<b>Carbohydrates:</b> %.1f g" +
                            "</body></html>",
                    currentCals, currentProtein, currentFat, currentCarbs
            );

            macroHtmlPane.setText(htmlContent);
            chartPanel.updateValues(currentProtein, currentFat, currentCarbs);
        }

        private void onSaveClicked() {
            if (mainFrame != null && (mainFrame.isGuestMode() || mainFrame.getCurrentUserId() == -1)) {
                saveFailureReporter.report("Please log in to save recipes.");
                return;
            }
            if (currentRecipe == null) {
                saveFailureReporter.report("There is no recipe to save.");
                return;
            }

            String recipeName = titleField.getText().trim();
            if (recipeName.isEmpty()) {
                saveFailureReporter.report("Please enter a recipe title before saving.");
                return;
            }

            Recipe recipeToSave = createRecipeForSaving(recipeName);
            if (recipeSaveHandler.save(recipeToSave)) {
                viewNavigator.showView("SAVED_RECIPES");
            } else {
                String detail = saveFailureDetailProvider.getDetail();
                String message = detail == null || detail.isBlank()
                        ? "Could not save the recipe. Please try again."
                        : "Could not save the recipe. Details: " + detail;
                saveFailureReporter.report(message);
            }
        }

        private Recipe createRecipeForSaving(String recipeName) {
            Recipe recipeToSave = new Recipe();
            recipeToSave.setRecipeName(recipeName);
            recipeToSave.setDescription(currentRecipe.getDescription());
            recipeToSave.setPrepTimeMins(currentRecipe.getPrepTimeMins());
            recipeToSave.setCookTimeMins(currentRecipe.getCookTimeMins());

            int servings = (Integer) servingsSpinner.getValue();
            int originalServings = Math.max(1, currentRecipe.getServings());
            double servingScale = (double) servings / originalServings;
            recipeToSave.setServings(servings);

            if (currentRecipe.getIngredients() != null) {
                for (RecipeIngredient ingredient : currentRecipe.getIngredients()) {
                    if (ingredient != null) {
                        recipeToSave.addIngredient(new RecipeIngredient(0, 0, ingredient.getIngredient(),
                                ingredient.getQuantity() * servingScale, ingredient.getUnit(),
                                ingredient.getPreparationNote()));
                    }
                }
            }

            List<String> instructions = RecipeDataCleaner.parseLines(stepsTextArea.getText());
            for (int i = 0; i < instructions.size(); i++) {
                recipeToSave.addStep(new RecipeStep(0, 0, i + 1, instructions.get(i)));
            }
            return recipeToSave;
        }

        @FunctionalInterface
        interface RecipeSaveHandler {
            boolean save(Recipe recipe);
        }

        @FunctionalInterface
        interface ViewNavigator {
            void showView(String viewName);
        }

        @FunctionalInterface
        interface SaveFailureReporter {
            void report(String message);
        }

        @FunctionalInterface
        interface SaveFailureDetailProvider {
            String getDetail();
        }

        private static class MacroPieChartPanel extends JPanel {
            private double protein;
            private double fat;
            private double carbs;

            public MacroPieChartPanel(double p, double f, double c) {
                this.protein = p;
                this.fat = f;
                this.carbs = c;
                setBackground(Color.WHITE);
            }


            public void updateValues(double p, double f, double c) {
                this.protein = p;
                this.fat = f;
                this.carbs = c;
                repaint();
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                double total = protein + fat + carbs;
                if (total <= 0) {
                    g2.setColor(Color.GRAY); g2.drawString("No macro data available", getWidth() / 4, getHeight() / 2);
                    return;
                }

                int diameter = Math.min(getWidth(), getHeight()) - 50;
                int x = (getWidth() - diameter) / 2;
                int y = (getHeight() - diameter) / 2 - 10;
                int pAngle = (int) Math.round((protein / total) * 360);
                int fAngle = (int) Math.round((fat / total) * 360);
                int cAngle = 360 - (pAngle + fAngle);
                int currentAngle = 0;

                g2.setColor(new Color(52, 152, 219));
                g2.fillArc(x, y, diameter, diameter, currentAngle, pAngle);
                currentAngle += pAngle;

                g2.setColor(new Color(241, 196, 15));
                g2.fillArc(x, y, diameter, diameter, currentAngle, fAngle);
                currentAngle += fAngle;

                g2.setColor(new Color(46, 204, 113));
                g2.fillArc(x, y, diameter, diameter, currentAngle, cAngle);
                int legendY = y + diameter + 20;

                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                drawLegendItem(g2, "Protein", new Color(52, 152, 219), x, legendY);
                drawLegendItem(g2, "Fat", new Color(241, 196, 15), x + 70, legendY);
                drawLegendItem(g2, "Carbs", new Color(46, 204, 113), x + 130, legendY);
            }

            private void drawLegendItem(Graphics2D g2, String label, Color color, int lx, int ly) {
                g2.setColor(color);
                g2.fillRect(lx, ly, 10, 10);
                g2.setColor(Color.BLACK);
                g2.drawString(label, lx + 14, ly + 9);
            }
        }
    }