public final class RecipeNutritionTest {

    public static void main(String[] args) {
        testEmptyRecipeTotals();
        testTotalsAcrossMultipleIngredients();
        System.out.println("Recipe nutrition tests passed.");
    }

    private static void testEmptyRecipeTotals() {
        Recipe recipe = new Recipe();

        assertEquals(0.0, recipe.calculateTotalCalories(), "empty recipe calories");
        assertEquals(0.0, recipe.calculateTotalProtein(), "empty recipe protein");
        assertEquals(0.0, recipe.calculateTotalFat(), "empty recipe fat");
        assertEquals(0.0, recipe.calculateTotalCarbs(), "empty recipe carbs");
    }

    private static void testTotalsAcrossMultipleIngredients() {
        Recipe recipe = new Recipe();
        Ingredient chicken = new Ingredient(1, "Chicken", "100 g", "Meat", 100.0, 20.0, 5.0, 0.0);
        Ingredient rice = new Ingredient(2, "Rice", "100 g", "Grain", 130.0, 2.7, 0.3, 28.0);
        recipe.addIngredient(new RecipeIngredient(1, 1, chicken, 1.5, "servings", null));
        recipe.addIngredient(new RecipeIngredient(2, 1, rice, 2.0, "servings", null));

        assertEquals(410.0, recipe.calculateTotalCalories(), "combined calories");
        assertEquals(35.4, recipe.calculateTotalProtein(), "combined protein");
        assertEquals(8.1, recipe.calculateTotalFat(), "combined fat");
        assertEquals(56.0, recipe.calculateTotalCarbs(), "combined carbs");
    }

    private static void assertEquals(double expected, double actual, String description) {
        if (Math.abs(expected - actual) > 0.000001) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }
}