package org.example;

public class RecipeIngredient {

    private int recipeIngredientId;
    private int recipeId;
    private Ingredient ingredient;
    private double quantity;
    private String unit;
    private String preparationNote;

    public RecipeIngredient() {}

    public RecipeIngredient(int recipeIngredientId, int recipeId, Ingredient ingredient, 
                            double quantity, String unit, String preparationNote) {
        this.recipeIngredientId = recipeIngredientId;
        this.recipeId = recipeId;
        this.ingredient = ingredient;
        setQuantity(quantity);
        this.unit = unit;
        this.preparationNote = preparationNote;
    }

    public double calculateLineItemCalories() {
        return (ingredient != null) ? ingredient.getCalories() * quantity : 0.0;
    }

    public String getFormattedLineItem() {
        String name = (ingredient != null) ? ingredient.getIngredientName() : "Unknown Ingredient";
        if (preparationNote != null && !preparationNote.trim().isEmpty()) {
            return String.format("%.2f %s %s (%s)", quantity, unit, name, preparationNote);
        }
        return String.format("%.2f %s %s", quantity, unit, name);
    }

    public int getRecipeIngredientId() { 
        return recipeIngredientId; 
    }
    
    public void setRecipeIngredientId(int recipeIngredientId) { 
        this.recipeIngredientId = recipeIngredientId; 
    }

    public int getRecipeId() { 
        return recipeId; 
    }
    
    public void setRecipeId(int recipeId) { 
        this.recipeId = recipeId; 
    }
    
    
    public Ingredient getIngredient() {
        return ingredient;
    }
    
    public void setIngredient(Ingredient ingredient) { 
        this.ingredient = ingredient; 
    }

    public double getQuantity() {
        return quantity; 
    }
    
    public void setQuantity(double quantity) {
        if (quantity < 0) throw new IllegalArgumentException("Quantity cannot be negative.");
        this.quantity = quantity;
    }

    public String getUnit() { 
        return unit; 
    }
    
    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getPreparationNote() { 
        return preparationNote; 
    }
    
    public void setPreparationNote(String preparationNote) {
        this.preparationNote = preparationNote;
    }
}