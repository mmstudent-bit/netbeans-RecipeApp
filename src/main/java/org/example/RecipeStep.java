package org.example;

public class RecipeStep {

    private int stepId;
    private int recipeId;
    private int stepNumber;
    private String instruction;

    public RecipeStep() {}

    public RecipeStep(int stepId, int recipeId, int stepNumber, String instruction) {
        this.stepId = stepId;
        this.recipeId = recipeId;
        setStepNumber(stepNumber);
        setInstruction(instruction);
    }

    public String getFormattedStep() {
        if (instruction == null || instruction.trim().isEmpty()) {
            return String.format("Step %d. [No instruction provided]", stepNumber);
        }
        return String.format("Step %d. %s", stepNumber, instruction.trim());
    }

    public boolean isValidStep() {
        return stepNumber > 0 && instruction != null && !instruction.trim().isEmpty();
    }

    public int getStepId() { 
        return stepId;
    }
    
    public void setStepId(int stepId) { 
        this.stepId = stepId;
    }
    

    public int getRecipeId() { 
        return recipeId; 
    }
    
    public void setRecipeId(int recipeId) { 
        this.recipeId = recipeId;
    }
    

    public int getStepNumber() { 
        return stepNumber;
    }
    
    public void setStepNumber(int stepNumber) {
        if (stepNumber <= 0) throw new IllegalArgumentException("Step number must be positive.");
        this.stepNumber = stepNumber;
    }

    public String getInstruction() { 
        return instruction;
    }
    
    public void setInstruction(String instruction) {
        if (instruction == null || instruction.trim().isEmpty()) {
            throw new IllegalArgumentException("Instruction text cannot be empty.");
        }
        this.instruction = instruction;
    }
}