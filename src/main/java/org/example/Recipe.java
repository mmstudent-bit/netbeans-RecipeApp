

import java.util.ArrayList;
import java.util.List;

public class Recipe {

    private int recipeId;
    private String recipeName;
    private String description;
    private int prepTimeMins;
    private int cookTimeMins;
    private int servings;
    private List<RecipeIngredient> ingredients;
    private List<RecipeStep> steps;

    public Recipe() {
        this.ingredients = new ArrayList<>();
        this.steps = new ArrayList<>();
    }

    public Recipe(int recipeId, String recipeName, String description, 
                  int prepTimeMins, int cookTimeMins, int servings) {
        this.recipeId = recipeId;
        this.recipeName = recipeName;
        this.description = description;
        this.prepTimeMins = prepTimeMins;
        this.cookTimeMins = cookTimeMins;
        this.servings = servings;
        this.ingredients = new ArrayList<>();
        this.steps = new ArrayList<>();
    }

    public void scalePortions(double scaleFactor) {
        if (scaleFactor <= 0) throw new IllegalArgumentException("Scale factor must be greater than 0.");
        this.servings = (int) Math.round(this.servings * scaleFactor);
        for (RecipeIngredient ri : ingredients) {
            ri.setQuantity(ri.getQuantity() * scaleFactor);
        }
    }

    public double calculateTotalCalories() {
        double total = 0.0;
        for (RecipeIngredient ri : ingredients) {
            total += ri.calculateLineItemCalories();
        }
        return total;
    }

    public double calculateTotalProtein() {
        double total = 0.0;
        for (RecipeIngredient ri : ingredients) {
            if (ri.getIngredient() != null) {
                total += ri.getIngredient().getProtein() * ri.getQuantity();
            }
        }
        return total;
    }

    public double calculateTotalFat() {
        double total = 0.0;
        for (RecipeIngredient ri : ingredients) {
            if (ri.getIngredient() != null) {
                total += ri.getIngredient().getFat() * ri.getQuantity();
            }
        }
        return total;
    }

    public double calculateTotalCarbs() {
        double total = 0.0;
        for (RecipeIngredient ri : ingredients) {
            if (ri.getIngredient() != null) {
                total += ri.getIngredient().getCarbs() * ri.getQuantity();
            }
        }
        return total;
    }

    public void addIngredient(RecipeIngredient ingredient) { this.ingredients.add(ingredient); }
    public void addStep(RecipeStep step) { this.steps.add(step); }

    @Override
    public String toString() {
        return recipeName != null && !recipeName.trim().isEmpty() ? recipeName : "Untitled Recipe";
    }

    public int getRecipeId() { return recipeId; }
    public void setRecipeId(int recipeId) { this.recipeId = recipeId; }

    public String getRecipeName() { return recipeName; }
    public void setRecipeName(String recipeName) { this.recipeName = recipeName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getPrepTimeMins() { return prepTimeMins; }
    public void setPrepTimeMins(int prepTimeMins) { this.prepTimeMins = prepTimeMins; }

    public int getCookTimeMins() { return cookTimeMins; }
    public void setCookTimeMins(int cookTimeMins) { this.cookTimeMins = cookTimeMins; }

    public int getServings() { return servings; }
    public void setServings(int servings) { this.servings = servings; }

    public List<RecipeIngredient> getIngredients() { return ingredients; }
    public void setIngredients(List<RecipeIngredient> ingredients) { this.ingredients = ingredients; }

    public List<RecipeStep> getSteps() { return steps; }
    public void setSteps(List<RecipeStep> steps) { this.steps = steps; }


    public void loadRecipeIntoUI(Recipe recipe, RecipeDetailPanel panel) {
        StringBuilder rawIng = new StringBuilder();
        for (RecipeIngredient ing : recipe.getIngredients()) {
            rawIng.append(ing.getQuantity()).append(" ")
                    .append(ing.getUnit()).append(" ")
                    .append(ing.getIngredient().getIngredientName()).append("\n");
        }

        StringBuilder rawSteps = new StringBuilder();
        for (RecipeStep step : recipe.getSteps()) {
            rawSteps.append(step.getInstruction()).append("\n");
        }

        panel.displayRecipe(
                recipe.getRecipeName(),
                recipe.getServings(),
                rawIng.toString(),
                rawSteps.toString(),
                recipe.calculateTotalCalories(),
                recipe.calculateTotalProtein(),
                recipe.calculateTotalFat(),
                recipe.calculateTotalCarbs()
        );
    }

}