package org.example;

public class Substitution {

    private int substitutionId;
    private Ingredient originalIngredient;
    private Ingredient substituteIngredient;
    private String note;

    public Substitution() {}

    public Substitution(int substitutionId, Ingredient originalIngredient, 
                        Ingredient substituteIngredient, String note) {
        this.substitutionId = substitutionId;
        setOriginalIngredient(originalIngredient);
        setSubstituteIngredient(substituteIngredient);
        this.note = note;
    }

    public String getFormattedSubstitution() {
        String origName = (originalIngredient != null) ? originalIngredient.getIngredientName() : "Original";
        String subName = (substituteIngredient != null) ? substituteIngredient.getIngredientName() : "Substitute";
        if (note != null && !note.trim().isEmpty()) {
            return String.format("Replace %s with %s (%s)", origName, subName, note.trim());
        }
        return String.format("Replace %s with %s", origName, subName);
    }

    public boolean isValidSubstitution() {
        if (originalIngredient == null || substituteIngredient == null) return false;
        return originalIngredient.getIngredientId() != substituteIngredient.getIngredientId();
    }

    public int getSubstitutionId() { return substitutionId; }
    public void setSubstitutionId(int substitutionId) { this.substitutionId = substitutionId; }

    public Ingredient getOriginalIngredient() { return originalIngredient; }
    public void setOriginalIngredient(Ingredient originalIngredient) {
        if (originalIngredient == null) throw new IllegalArgumentException("Original ingredient cannot be null.");
        this.originalIngredient = originalIngredient;
    }

    public Ingredient getSubstituteIngredient() { return substituteIngredient; }
    public void setSubstituteIngredient(Ingredient substituteIngredient) {
        if (substituteIngredient == null) throw new IllegalArgumentException("Substitute ingredient cannot be null.");
        this.substituteIngredient = substituteIngredient;
    }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}