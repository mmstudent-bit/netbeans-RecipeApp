import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

public final class RecipePersistenceTest {

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("recipe-save-test", ".db");
        try {
            DatabaseController databaseController = new DatabaseController(databaseFile.toString());
            createSchema(databaseController);
            try (Connection connection = databaseController.getConnection();
                    Statement statement = connection.createStatement()) {
                statement.execute("INSERT INTO USERS (user_id, username, password_hash) VALUES (7, 'recipe-user', 'hash')");
                statement.execute("INSERT INTO RECIPE (recipe_id, user_id, recipe_name, description, prep_time_mins, cook_time_mins, created_at) "
                        + "VALUES (1, 7, 'Legacy Recipe', 'Existing recipe', 5, 10, '2020-01-01 00:00:00')");
                statement.execute("INSERT INTO INGREDIENTS (ingredient_id, ingredient_name, default_unit, category, calories, protein, fat, carbs) "
                        + "VALUES (1, 'Carrot', 'piece', 'Vegetable', 25.0, 0.5, 0.1, 6.0)");
                statement.execute("INSERT INTO RECIPE_INGREDIENTS (recipe_id, ingredient_id, quantity, unit, preperation_note) "
                        + "VALUES (1, 1, 1.0, 'piece', 'legacy note')");
                statement.execute("INSERT INTO RECIPE_STEPS (recipe_id, step_number, instruction) VALUES (1, 1, 'Existing step.')");
            }

            Recipe recipe = new Recipe();
            recipe.setRecipeName("Saved Soup");
            recipe.setDescription("Test description");
            recipe.setPrepTimeMins(12);
            recipe.setCookTimeMins(30);
            recipe.setServings(4);
            recipe.addIngredient(new RecipeIngredient(0, 0,
                    new Ingredient(0, "Carrot", "piece", "Vegetable", 25.0, 0.5, 0.1, 6.0),
                    2.5, "piece", "diced"));
            recipe.addIngredient(new RecipeIngredient(0, 0,
                    new Ingredient(0, "Carrot", "piece", "Vegetable", 25.0, 0.5, 0.1, 6.0),
                    1.0, "piece", "grated"));
            recipe.addStep(new RecipeStep(0, 0, 1, "Simmer the soup."));

            assertEquals(true, databaseController.saveRecipe(recipe, 7), "save recipe");
            List<Recipe> savedRecipes = databaseController.getSavedRecipesByUser(7);
            assertEquals(2, savedRecipes.size(), "saved recipe count including legacy recipe");
            Recipe saved = savedRecipes.get(0).getRecipeName().equals("Saved Soup")
                    ? savedRecipes.get(0) : savedRecipes.get(1);
            String savedCreatedAt = getRecipeCreatedAt(databaseController, "Saved Soup");
            assertEquals(true, savedCreatedAt != null && !savedCreatedAt.isBlank(),
                    "saved recipe timestamp is set");
            assertEquals("Saved Soup", saved.getRecipeName(), "recipe name round trip");
            assertEquals("Test description", saved.getDescription(), "description round trip");
            assertEquals(12, saved.getPrepTimeMins(), "prep time round trip");
            assertEquals(30, saved.getCookTimeMins(), "cook time round trip");
            assertEquals(4, saved.getServings(), "servings round trip");
            assertEquals(2, saved.getIngredients().size(), "ingredient count round trip");
            assertEquals("Carrot", saved.getIngredients().get(0).getIngredient().getIngredientName(), "ingredient name round trip");
            assertEquals(2.5, saved.getIngredients().get(0).getQuantity(), "ingredient quantity round trip");
            assertEquals("diced", saved.getIngredients().get(0).getPreparationNote(), "ingredient note round trip");
            assertEquals("grated", saved.getIngredients().get(1).getPreparationNote(), "second ingredient note round trip");
            assertEquals(1, saved.getSteps().size(), "step count round trip");
            assertEquals("Simmer the soup.", saved.getSteps().get(0).getInstruction(), "step text round trip");
            Recipe legacy = savedRecipes.get(0).getRecipeName().equals("Legacy Recipe")
                    ? savedRecipes.get(0) : savedRecipes.get(1);
            assertEquals(1, legacy.getServings(), "legacy servings default");
            assertEquals("legacy note", legacy.getIngredients().get(0).getPreparationNote(), "legacy preparation note preserved");
            assertEquals(1, countIngredientsNamed(databaseController, "Carrot"), "existing ingredient reused");
            System.out.println("Recipe persistence tests passed.");
        } finally {
            Files.deleteIfExists(databaseFile);
        }

        if (args.length > 0) {
            testCopiedDatabase(Path.of(args[0]));
        }
    }

    private static void testCopiedDatabase(Path sourceDatabaseFile) throws Exception {
        Path databaseFile = Files.createTempFile("recipe-save-copy-test", ".db");
        try {
            Files.copy(sourceDatabaseFile, databaseFile, StandardCopyOption.REPLACE_EXISTING);
            DatabaseController databaseController = new DatabaseController(databaseFile.toString());
            int userId;
            try (Connection connection = databaseController.getConnection();
                    Statement statement = connection.createStatement();
                    ResultSet resultSet = statement.executeQuery("SELECT user_id FROM USERS ORDER BY user_id LIMIT 1")) {
                if (!resultSet.next()) {
                    throw new AssertionError("Copied application database has no user to test recipe saving");
                }
                userId = resultSet.getInt("user_id");
            }

            String suffix = UUID.randomUUID().toString();
            String importedIngredientName = "Imported Save Test Ingredient " + suffix;
            Recipe importedRecipe = new Recipe();
            importedRecipe.setRecipeName("Imported Save Test Recipe " + suffix);
            importedRecipe.setDescription("Recipe imported for persistence regression");
            importedRecipe.setServings(2);
            importedRecipe.addIngredient(new RecipeIngredient(0, 0,
                    new Ingredient(0, importedIngredientName, "cup", "Test", 10.0, 1.0, 0.5, 2.0),
                    1.5, "cup", "chopped"));
            importedRecipe.addStep(new RecipeStep(0, 0, 1, "Mix the newly imported ingredient."));

            assertEquals(0, countIngredientsNamed(databaseController, importedIngredientName),
                    "imported ingredient does not exist before save");
            assertEquals(true, databaseController.saveRecipe(importedRecipe, userId),
                    "save imported recipe to isolated copy of application database");
            assertEquals("", databaseController.getLastSaveError(), "successful save clears prior failure detail");
            Recipe savedRecipe = databaseController.getSavedRecipesByUser(userId).stream()
                    .filter(recipe -> importedRecipe.getRecipeName().equals(recipe.getRecipeName()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Imported recipe was not loaded after saving"));
            assertEquals(1, savedRecipe.getIngredients().size(), "imported ingredient reload count");
            assertEquals(importedIngredientName,
                    savedRecipe.getIngredients().get(0).getIngredient().getIngredientName(),
                    "new imported ingredient reload");
            assertEquals("chopped", savedRecipe.getIngredients().get(0).getPreparationNote(),
                    "imported preparation note reload");
            assertEquals(1, savedRecipe.getSteps().size(), "imported directions reload count");
            assertEquals("Mix the newly imported ingredient.", savedRecipe.getSteps().get(0).getInstruction(),
                    "imported directions reload");

            String failedRecipeName = "Failed Save Test Recipe " + suffix;
            Recipe failedRecipe = new Recipe();
            failedRecipe.setRecipeName(failedRecipeName);
            failedRecipe.addIngredient(new RecipeIngredient(0, 0,
                    new Ingredient(0, "Rollback Test Ingredient " + suffix, "item", "Test", 0, 0, 0, 0),
                    1.0, "item", null));
            assertEquals(false, databaseController.saveRecipe(failedRecipe, -1),
                    "invalid user save is rejected");
            assertEquals(true, databaseController.getLastSaveError().contains("FOREIGN KEY"),
                    "failed save exposes the SQLite cause");
            assertEquals(0, countIngredientsNamed(databaseController, "Rollback Test Ingredient " + suffix),
                    "failed save rolls back its ingredient");
            assertEquals(false, databaseController.getSavedRecipesByUser(userId).stream()
                    .anyMatch(recipe -> failedRecipeName.equals(recipe.getRecipeName())),
                    "failed save does not leave a recipe behind");
            System.out.println("Copied application database save tests passed.");
        } finally {
            Files.deleteIfExists(Path.of(databaseFile + "-wal"));
            Files.deleteIfExists(Path.of(databaseFile + "-shm"));
            Files.deleteIfExists(databaseFile);
        }
    }

    private static void createSchema(DatabaseController databaseController) throws Exception {
        try (Connection connection = databaseController.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE USERS (user_id INTEGER PRIMARY KEY, username TEXT NOT NULL UNIQUE, password_hash TEXT NOT NULL)");
            statement.execute("CREATE TABLE RECIPE (recipe_id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, recipe_name TEXT NOT NULL, description TEXT, prep_time_mins INTEGER, cook_time_mins INTEGER, created_at TEXT, FOREIGN KEY (user_id) REFERENCES USERS(user_id))");
            statement.execute("CREATE TABLE INGREDIENTS (ingredient_id INTEGER PRIMARY KEY AUTOINCREMENT, ingredient_name TEXT NOT NULL, default_unit TEXT, category TEXT, calories REAL, protein REAL, fat REAL, carbs REAL)");
            statement.execute("CREATE TABLE RECIPE_INGREDIENTS (recipe_ingredient_id INTEGER PRIMARY KEY AUTOINCREMENT, recipe_id INTEGER NOT NULL, ingredient_id INTEGER NOT NULL, quantity REAL, unit TEXT, preperation_note TEXT, FOREIGN KEY (recipe_id) REFERENCES RECIPE(recipe_id), FOREIGN KEY (ingredient_id) REFERENCES INGREDIENTS(ingredient_id))");
            statement.execute("CREATE TABLE RECIPE_STEPS (step_id INTEGER PRIMARY KEY AUTOINCREMENT, recipe_id INTEGER NOT NULL, step_number INTEGER, instruction TEXT, FOREIGN KEY (recipe_id) REFERENCES RECIPE(recipe_id))");
        }
    }

    private static int countIngredientsNamed(DatabaseController databaseController, String name) throws Exception {
        try (Connection connection = databaseController.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM INGREDIENTS WHERE ingredient_name = ?")) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static String getRecipeCreatedAt(DatabaseController databaseController, String recipeName) throws Exception {
        try (Connection connection = databaseController.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT created_at FROM RECIPE WHERE recipe_name = ?")) {
            statement.setString(1, recipeName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString("created_at") : null;
            }
        }
    }

    private static void assertEquals(int expected, int actual, String description) {
        if (expected != actual) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertEquals(boolean expected, boolean actual, String description) {
        if (expected != actual) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertEquals(double expected, double actual, String description) {
        if (Math.abs(expected - actual) > 0.000001) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertEquals(Object expected, Object actual, String description) {
        if (!expected.equals(actual)) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }
}