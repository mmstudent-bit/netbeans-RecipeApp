import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JEditorPane;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public final class RecipeDetailPanelTest {

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        testDisplaysImportedAndSavedRecipes();
        testImportedIngredientScalingAndReset();
        testRawIngredientScalingAndAmbiguousLines();
        testImportedDirectionsRemainEditable();
        testReplacingRecipeClearsOldContent();
        testServingLimitAndGuestSaveAccess();
        testSavePersistsSnapshotThenNavigates();
        testSavedImportedIngredientScalingDoesNotDouble();
        testSaveFailureAndMissingRecipeStayOnDetailView();
        testSaveFailureShowsDatabaseDetails();
        System.out.println("Recipe detail panel tests passed.");
    }

    private static void testDisplaysImportedAndSavedRecipes() throws Exception {
        RecipeDetailPanel panel = new RecipeDetailPanel(null);
        Recipe recipe = new Recipe();
        recipe.setRecipeName("Flour Cake");
        recipe.setDescription("Imported from pasted page source");
        recipe.setServings(2);
        recipe.addIngredient(new RecipeIngredient(1, 1,
                new Ingredient(1, "Flour", "cup", "Baking", 100.0, 2.0, 1.0, 20.0),
                2.0, "cup", "sifted"));
        recipe.addIngredient(new RecipeIngredient(2, 1,
                new Ingredient(2, "1 cup sugar", "item", "Baking", 50.0, 0.0, 0.0, 13.0),
                1.0, "portion", "1 cup sugar"));
        recipe.addStep(new RecipeStep(1, 1, 1, "Mix the ingredients."));

        setRecipe(panel, recipe);

        assertEquals("Flour Cake", field(panel, "titleField", JTextField.class).getText(), "recipe title");
        DefaultListModel<String> ingredients = field(panel, "ingredientsListModel", DefaultListModel.class);
        assertEquals(2, ingredients.size(), "ingredient count");
        assertEquals("• 2.00 cup Flour (sifted)", ingredients.getElementAt(0), "formatted saved ingredient");
        assertEquals("• 1 cup sugar", ingredients.getElementAt(1), "non-duplicated imported ingredient");
        assertContains(field(panel, "stepsTextArea", JTextArea.class).getText(),
                "1. Mix the ingredients.", "recipe step");

        field(panel, "servingsSpinner", JSpinner.class).setValue(4);
        assertEquals("• 4.00 cup Flour (sifted)", ingredients.getElementAt(0), "scaled saved ingredient");
        assertEquals("• 2 cup sugar", ingredients.getElementAt(1), "scaled imported ingredient");
        assertContains(field(panel, "macroHtmlPane", JEditorPane.class).getText(),
                "500 kcal", "nutrition scaled with servings");

        field(panel, "servingsSpinner", JSpinner.class).setValue(1);
        assertEquals("• 1.00 cup Flour (sifted)", ingredients.getElementAt(0), "decreased saved ingredient");
        assertEquals("• 0.5 cup sugar", ingredients.getElementAt(1), "decreased imported ingredient");
        field(panel, "servingsSpinner", JSpinner.class).setValue(2);
        assertEquals("• 2.00 cup Flour (sifted)", ingredients.getElementAt(0), "ingredient reset to original serving size");
        assertEquals("• 1 cup sugar", ingredients.getElementAt(1), "imported ingredient reset to original serving size");
    }

    private static void testImportedIngredientScalingAndReset() throws Exception {
        Recipe recipe = new Recipe();
        recipe.setRecipeName("Imported Fractions");
        recipe.setDescription("Imported from a recipe page");
        recipe.setServings(2);
        recipe.addIngredient(new RecipeIngredient(1, 1,
                new Ingredient(1, "1 1/2 cups oats", "item", "General", 10, 0, 0, 0),
                1.0, "portion", "1 1/2 cups oats"));
        recipe.addIngredient(new RecipeIngredient(2, 1,
                new Ingredient(2, "salt to taste", "item", "General", 0, 0, 0, 0),
                1.0, "portion", "salt to taste"));
        RecipeDetailPanel panel = new RecipeDetailPanel(null);
        panel.setRecipe(recipe);
        DefaultListModel<String> ingredients = field(panel, "ingredientsListModel", DefaultListModel.class);

        field(panel, "servingsSpinner", JSpinner.class).setValue(4);
        assertEquals("• 3 cups oats", ingredients.getElementAt(0), "scaled mixed-fraction imported ingredient");
        assertEquals("• salt to taste (×2)", ingredients.getElementAt(1), "ambiguous imported amount uses multiplier");
        field(panel, "servingsSpinner", JSpinner.class).setValue(1);
        assertEquals("• 0.75 cups oats", ingredients.getElementAt(0), "decreased imported mixed fraction");
        assertEquals("• salt to taste (×0.5)", ingredients.getElementAt(1), "ambiguous amount indicates reduced multiplier");
        field(panel, "servingsSpinner", JSpinner.class).setValue(2);
        assertEquals("• 1 1/2 cups oats", ingredients.getElementAt(0), "mixed fraction returns to original text");
        assertEquals("• salt to taste", ingredients.getElementAt(1), "ambiguous line returns to original text");
    }

    private static void testRawIngredientScalingAndAmbiguousLines() throws Exception {
        RecipeDetailPanel panel = new RecipeDetailPanel(null);
        panel.displayRecipe("Raw Recipe", 2, "1/2 teaspoon salt\n½ cup milk\nto taste", "", 0, 0, 0, 0);
        DefaultListModel<String> ingredients = field(panel, "ingredientsListModel", DefaultListModel.class);
        assertEquals("• 1/2 teaspoon salt", ingredients.getElementAt(0), "raw fraction at original servings");

        field(panel, "servingsSpinner", JSpinner.class).setValue(4);
        assertEquals("• 1 teaspoon salt", ingredients.getElementAt(0), "scaled raw fraction");
        assertEquals("• 1 cup milk", ingredients.getElementAt(1), "scaled unicode fraction");
        assertEquals("• to taste (×2)", ingredients.getElementAt(2), "raw ambiguous line multiplier");
        field(panel, "servingsSpinner", JSpinner.class).setValue(1);
        assertEquals("• 0.25 teaspoon salt", ingredients.getElementAt(0), "decreased raw fraction");
        assertEquals("• to taste (×0.5)", ingredients.getElementAt(2), "decreased raw ambiguous line multiplier");
    }

    private static void testImportedDirectionsRemainEditable() throws Exception {
        String html = """
                <html><body>
                <h1>Simple Recipe</h1>
                <div class="mm-recipes-steps">
                    <div class="mm-recipes-steps__content">
                        <ol>
                            <li><p>350 degrees F is the oven temperature.</p></li>
                            <li><p>Mix.</p></li>
                            <li><p>1.5 minutes per side is enough.</p></li>
                        </ol>
                    </div>
                </div>
                </body></html>
                """;
        Recipe recipe = new WebImportController().extractRecipeFromHtml(html);
        RecipeDetailPanel panel = new RecipeDetailPanel(null);
        panel.setRecipe(recipe);

        JTextArea steps = field(panel, "stepsTextArea", JTextArea.class);
        String displayedSteps = steps.getText();
        assertContains(displayedSteps, "1. 350 degrees F is the oven temperature.", "first imported direction");
        assertContains(displayedSteps, "2. Mix.", "second imported direction");
        assertContains(displayedSteps, "3. 1.5 minutes per side is enough.", "decimal-leading imported direction");
        assertEquals(true, steps.isEditable(), "directions field remains editable");

        steps.setText("Edited directions");
        assertEquals("Edited directions", steps.getText(), "user can edit imported directions");
        assertEquals("Preheat the oven.", RecipeDataCleaner.parseLines("1. Preheat the oven.").get(0),
                "numbered list marker is removed from directions");
    }

    private static void testReplacingRecipeClearsOldContent() throws Exception {
        RecipeDetailPanel panel = new RecipeDetailPanel(null);
        Recipe firstRecipe = new Recipe();
        firstRecipe.setRecipeName("First");
        firstRecipe.setServings(2);
        firstRecipe.addIngredient(new RecipeIngredient(1, 1,
                new Ingredient(1, "Old ingredient", "item", "Other", 10.0, 0.0, 0.0, 0.0),
                1.0, "item", null));
        firstRecipe.addStep(new RecipeStep(1, 1, 1, "Old step."));
        setRecipe(panel, firstRecipe);

        Recipe replacement = new Recipe();
        replacement.setRecipeName("Replacement");
        replacement.setServings(1);
        replacement.addIngredient(new RecipeIngredient(2, 2,
                new Ingredient(2, "New ingredient", "item", "Other", 5.0, 0.0, 0.0, 0.0),
                1.0, "item", null));
        setRecipe(panel, replacement);

        DefaultListModel<String> ingredients = field(panel, "ingredientsListModel", DefaultListModel.class);
        assertEquals(1, ingredients.size(), "replacement ingredient count");
        assertEquals("• 1.00 item New ingredient", ingredients.getElementAt(0), "replacement ingredient");
        assertEquals("", field(panel, "stepsTextArea", JTextArea.class).getText(), "old steps cleared");
        assertEquals("Replacement", field(panel, "titleField", JTextField.class).getText(), "replacement title");
    }

    private static void testServingLimitAndGuestSaveAccess() throws Exception {
        RecipeDetailPanel panel = new RecipeDetailPanel(null);
        Recipe recipe = new Recipe();
        recipe.setRecipeName("Large Recipe");
        recipe.setServings(700);
        recipe.addIngredient(new RecipeIngredient(1, 1,
                new Ingredient(1, "Flour", "cup", "Baking", 100.0, 0.0, 0.0, 0.0),
                7.0, "cup", null));
        setRecipe(panel, recipe);
        assertEquals(500, field(panel, "servingsSpinner", JSpinner.class).getValue(), "maximum displayed servings");
        DefaultListModel<String> ingredients = field(panel, "ingredientsListModel", DefaultListModel.class);
        assertEquals("• 5.00 cup Flour", ingredients.getElementAt(0), "ingredient initially scaled to serving cap");
        field(panel, "servingsSpinner", JSpinner.class).setValue(250);
        assertEquals("• 2.50 cup Flour", ingredients.getElementAt(0), "ingredient scales below serving cap");

        panel.updateViewForUserRole(true);
        JButton saveButton = field(panel, "saveRecipeButton", JButton.class);
        assertEquals(false, saveButton.isEnabled(), "guest save access");
        JButton newRecipeButton = field(panel, "newRecipeButton", JButton.class);
        assertEquals("New Recipe", newRecipeButton.getText(), "new recipe button label");
        assertEquals(true, newRecipeButton.getActionListeners().length > 0, "new recipe button action");
        assertEquals(true, newRecipeButton.isEnabled(), "guest new recipe access");
        panel.updateViewForUserRole(false);
        assertEquals(true, saveButton.isEnabled(), "signed-in save access");
        assertEquals(true, newRecipeButton.isEnabled(), "signed-in new recipe access");
    }

    private static void testSavePersistsSnapshotThenNavigates() throws Exception {
        List<Recipe> savedRecipes = new ArrayList<>();
        List<String> navigatedViews = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        RecipeDetailPanel panel = new RecipeDetailPanel(null, recipe -> {
            savedRecipes.add(recipe);
            return true;
        }, navigatedViews::add, failures::add);
        Recipe source = new Recipe();
        source.setRecipeName("Original title");
        source.setDescription("Imported description");
        source.setPrepTimeMins(10);
        source.setCookTimeMins(20);
        source.setServings(2);
        source.addIngredient(new RecipeIngredient(1, 1,
                new Ingredient(1, "Flour", "cup", "Baking", 100.0, 2.0, 1.0, 20.0),
                1.5, "cup", "sifted"));
        source.addStep(new RecipeStep(1, 1, 1, "Mix the flour."));
        panel.setRecipe(source);

        field(panel, "titleField", JTextField.class).setText("Updated recipe");
        field(panel, "servingsSpinner", JSpinner.class).setValue(4);
        field(panel, "stepsTextArea", JTextArea.class).setText("1. Mix well.\n2. Bake until golden.");
        field(panel, "saveRecipeButton", JButton.class).doClick();

        assertEquals(1, savedRecipes.size(), "recipe save call count");
        Recipe saved = savedRecipes.get(0);
        assertEquals("Updated recipe", saved.getRecipeName(), "edited recipe title saved");
        assertEquals("Imported description", saved.getDescription(), "recipe description preserved");
        assertEquals(10, saved.getPrepTimeMins(), "prep time preserved");
        assertEquals(20, saved.getCookTimeMins(), "cook time preserved");
        assertEquals(4, saved.getServings(), "edited serving count saved");
        assertEquals(3.0, saved.getIngredients().get(0).getQuantity(), "ingredient quantity scaled to servings");
        assertEquals(2, saved.getSteps().size(), "edited step count saved");
        assertEquals("Mix well.", saved.getSteps().get(0).getInstruction(), "first edited step saved");
        assertEquals("Bake until golden.", saved.getSteps().get(1).getInstruction(), "second edited step saved");
        assertEquals(1.5, source.getIngredients().get(0).getQuantity(), "source recipe ingredient remains unchanged");
        assertEquals(List.of("SAVED_RECIPES"), navigatedViews, "navigate to saved recipes after save");
        assertEquals(0, failures.size(), "successful save has no failure message");
    }

    private static void testSavedImportedIngredientScalingDoesNotDouble() throws Exception {
        List<Recipe> savedRecipes = new ArrayList<>();
        RecipeDetailPanel panel = new RecipeDetailPanel(null, recipe -> {
            savedRecipes.add(recipe);
            return true;
        }, view -> { }, message -> { });
        Recipe source = new Recipe();
        source.setRecipeName("Imported Recipe");
        source.setDescription("Imported from a recipe page");
        source.setServings(2);
        source.addIngredient(new RecipeIngredient(1, 1,
                new Ingredient(1, "1 1/2 cups oats", "item", "General", 10, 0, 0, 0),
                1.0, "portion", "1 1/2 cups oats"));
        panel.setRecipe(source);
        field(panel, "servingsSpinner", JSpinner.class).setValue(4);
        field(panel, "saveRecipeButton", JButton.class).doClick();

        Recipe saved = savedRecipes.get(0);
        assertEquals(2.0, saved.getIngredients().get(0).getQuantity(), "saved imported multiplier reflects servings");
        RecipeDetailPanel reopenedPanel = new RecipeDetailPanel(null);
        reopenedPanel.setRecipe(saved);
        DefaultListModel<String> reopenedIngredients = field(reopenedPanel, "ingredientsListModel", DefaultListModel.class);
        assertEquals("• 3 cups oats", reopenedIngredients.getElementAt(0), "saved import renders scaled amount once");
        field(reopenedPanel, "servingsSpinner", JSpinner.class).setValue(8);
        assertEquals("• 6 cups oats", reopenedIngredients.getElementAt(0), "saved import scales from reloaded servings");
    }

    private static void testSaveFailureAndMissingRecipeStayOnDetailView() throws Exception {
        List<String> navigatedViews = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        int[] saveCalls = {0};
        RecipeDetailPanel panel = new RecipeDetailPanel(null, recipe -> {
            saveCalls[0]++;
            return false;
        }, navigatedViews::add, failures::add);
        panel.setRecipe(new Recipe());
        field(panel, "titleField", JTextField.class).setText("Valid title");
        field(panel, "saveRecipeButton", JButton.class).doClick();

        assertEquals(1, saveCalls[0], "failed save attempt");
        assertEquals(0, navigatedViews.size(), "failed save does not navigate");
        assertEquals(1, failures.size(), "failed save reports an error");
        assertEquals("Could not save the recipe. Please try again.", failures.get(0),
                "failed save uses generic message when there is no database detail");

        RecipeDetailPanel blankTitlePanel = new RecipeDetailPanel(null, recipe -> {
            saveCalls[0]++;
            return true;
        }, navigatedViews::add, failures::add);
        blankTitlePanel.setRecipe(new Recipe());
        field(blankTitlePanel, "titleField", JTextField.class).setText("   ");
        field(blankTitlePanel, "saveRecipeButton", JButton.class).doClick();
        assertEquals(1, saveCalls[0], "blank title does not attempt persistence");
        assertEquals(0, navigatedViews.size(), "blank title does not navigate");
        assertEquals(2, failures.size(), "blank title reports an error");

        RecipeDetailPanel emptyPanel = new RecipeDetailPanel(null, recipe -> {
            saveCalls[0]++;
            return true;
        }, navigatedViews::add, failures::add);
        field(emptyPanel, "saveRecipeButton", JButton.class).doClick();
        assertEquals(1, saveCalls[0], "missing recipe does not attempt persistence");
        assertEquals(0, navigatedViews.size(), "missing recipe does not navigate");
        assertEquals(3, failures.size(), "missing recipe reports an error");
    }

    private static void testSaveFailureShowsDatabaseDetails() throws Exception {
        List<String> navigatedViews = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        RecipeDetailPanel panel = new RecipeDetailPanel(null, recipe -> false, navigatedViews::add,
                failures::add, () -> "[SQLITE_CONSTRAINT_FOREIGNKEY] FOREIGN KEY constraint failed");
        panel.setRecipe(new Recipe());
        field(panel, "titleField", JTextField.class).setText("Valid title");
        field(panel, "saveRecipeButton", JButton.class).doClick();

        assertEquals(1, failures.size(), "database failure detail is reported");
        assertContains(failures.get(0), "FOREIGN KEY constraint failed", "database failure detail");
        assertEquals(0, navigatedViews.size(), "database failure does not navigate");
    }

    private static void setRecipe(RecipeDetailPanel panel, Recipe recipe) {
        panel.setRecipe(recipe);
    }

    private static <T> T field(Object target, String name, Class<T> type) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }

    private static void assertContains(String text, String expected, String description) {
        if (!text.contains(expected)) {
            throw new AssertionError(description + ": expected text to contain <" + expected + "> but was <" + text + ">");
        }
    }

    private static void assertEquals(Object expected, Object actual, String description) {
        if (!expected.equals(actual)) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertEquals(double expected, double actual, String description) {
        if (Math.abs(expected - actual) > 0.000001) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }
}