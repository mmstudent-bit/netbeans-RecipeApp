
import java.sql.*;
import java.util.ArrayList;
import java.util.List; 
import java.security.MessageDigest; 
import java.security.NoSuchAlgorithmException; 



    public class DatabaseController { 
        private String dbUrl;
        private volatile String lastSaveError = "";
     
    
    public void DatabaseController(){
        this.dbUrl = "jdbc:sqlite:recipe_app.db"; 
    } 
    
    public DatabaseController(String customDbPath){ 
        this.dbUrl = "jdbc:sqlite:" + customDbPath; 
    } 
    
    public Connection getConnection() throws SQLException { 
        Connection conn = DriverManager.getConnection(dbUrl); 
        try (Statement stmt = conn.createStatement()) { 
            stmt.execute("PRAGMA foreign_keys = ON;"); 
        } 
        return conn; 
    } 
    public boolean testDatabaseConnection() { 
        String query = "SELECT name FROM sqlite_master WHERE type='table' AND name='RECIPE';"; 
        try (Connection conn = getConnection(); 
                Statement stmt = conn.createStatement(); 
                ResultSet rs = stmt.executeQuery(query)) { 
            return rs.next(); 
        } catch (SQLException e) { 
            System.err.println("Failed to connect to SQLite database: " + e.getMessage()); 
            return false; 
        } 
    } 
    
    public String hashPassword(String rawPassword) { 
        try { 
            MessageDigest md = MessageDigest.getInstance("SHA-256"); 
            byte[] hash = md.digest(rawPassword.getBytes()); 
            StringBuilder hexString = new StringBuilder(); 
                for (byte b : hash) { 
                    String hex = Integer.toHexString(0xff & b); 
                        if (hex.length() == 1) 
                            hexString.append('0'); 
                        hexString.append(hex); 
                } 
                return hexString.toString(); 
        } catch (NoSuchAlgorithmException e) { 
            throw new RuntimeException("SHA-256 unavailable.", e); 
        } 
    } 
    
    public int loginUser(String username, String rawPassword) { 
        String sql = "SELECT user_id, password_hash FROM USERS WHERE username = ?;"; 
        try (Connection conn = getConnection(); 
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username.trim()); 
            ResultSet rs = pstmt.executeQuery(); 
                if (rs.next()) { 
                    String storedHash = rs.getString("password_hash"); 
                        if (storedHash.equals(hashPassword(rawPassword))) { 
                            return rs.getInt("user_id"); 
                        } 
                } 
        } catch (SQLException e) { 
            System.err.println("Login query error: " + e.getMessage()); 
        } 
        return -1; 
    } 
    
    public boolean registerUser(String username, String rawPassword) { 
        String sql = "INSERT INTO USERS (username, password_hash) VALUES (?, ?);"; 
        try (Connection conn = getConnection(); 
                PreparedStatement pstmt = conn.prepareStatement(sql)) { 
            pstmt.setString(1, username.trim()); 
            pstmt.setString(2, hashPassword(rawPassword)); 
            pstmt.executeUpdate(); 
            return true; 
        } catch (SQLException e) { 
            System.err.println("Registration error: " + e.getMessage()); return false; 
        } 
    } 

    public boolean saveRecipe(Recipe recipe, int userId) { 
        lastSaveError = "";
        String insertRecipeSQL = "INSERT INTO RECIPE (user_id, recipe_name, description, prep_time_mins, cook_time_mins, servings, source_url, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP);";
        String insertIngSQL = "INSERT INTO INGREDIENTS (ingredient_name, default_unit, category, calories, protein, fat, carbs) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?);"; 
        String insertRecipeIngSQL = "INSERT INTO RECIPE_INGREDIENTS (recipe_id, ingredient_id, quantity, unit, preparation_note) " 
                + "VALUES (?, ?, ?, ?, ?);"; 
        String insertStepSQL = "INSERT INTO RECIPE_STEPS (recipe_id, step_number, instruction) VALUES (?, ?, ?);"; 
        Connection conn = null; 
        try { conn = getConnection(); 
        conn.setAutoCommit(false); 
        ensureRecipeSchema(conn);
        int generatedRecipeId = -1; 
        try (PreparedStatement pstmt = conn.prepareStatement(insertRecipeSQL, Statement.RETURN_GENERATED_KEYS)) { 
            pstmt.setInt(1, userId); 
            pstmt.setString(2, recipe.getRecipeName()); 
            pstmt.setString(3, recipe.getDescription()); 
            pstmt.setInt(4, recipe.getPrepTimeMins()); 
            pstmt.setInt(5, recipe.getCookTimeMins()); 
            pstmt.setInt(6, recipe.getServings()); 
            pstmt.setString(7, ""); 
            pstmt.executeUpdate(); 
            
            ResultSet rsKey = pstmt.getGeneratedKeys(); 
            
                if (rsKey.next()) { 
                    generatedRecipeId = rsKey.getInt(1); 
                } 
        } 
                if (generatedRecipeId == -1) { 
                    conn.rollback();
                    lastSaveError = "SQLite did not return a recipe ID after inserting the recipe.";
                    return false;
                } 
                for (RecipeIngredient ri : recipe.getIngredients()) { 
                    Ingredient base = ri.getIngredient(); 
                    String ingName = (base != null) ? base.getIngredientName() : "Unknown Ingredient"; 
                    int resolvedIngId = getIngredientId(conn, ingName);
                    if (resolvedIngId == -1) {
                        try (PreparedStatement pstmtIng = conn.prepareStatement(insertIngSQL)) {
                            pstmtIng.setString(1, ingName);
                            pstmtIng.setString(2, ri.getUnit());
                            pstmtIng.setString(3, (base != null) ? base.getCategory() : "General");
                            pstmtIng.setDouble(4, (base != null) ? base.getCalories() : 0.0);
                            pstmtIng.setDouble(5, (base != null) ? base.getProtein() : 0.0);
                            pstmtIng.setDouble(6, (base != null) ? base.getFat() : 0.0);
                            pstmtIng.setDouble(7, (base != null) ? base.getCarbs() : 0.0);
                            pstmtIng.executeUpdate();
                        }
                        resolvedIngId = getIngredientId(conn, ingName);
                    }
                    if (resolvedIngId == -1) {
                        throw new SQLException("Unable to resolve ingredient: " + ingName);
                    }
                    try (PreparedStatement pstmtRecIng = conn.prepareStatement(insertRecipeIngSQL)) {
                        pstmtRecIng.setInt(1, generatedRecipeId); 
                        pstmtRecIng.setInt(2, resolvedIngId); 
                        pstmtRecIng.setDouble(3, ri.getQuantity()); 
                        pstmtRecIng.setString(4, ri.getUnit()); 
                        pstmtRecIng.setString(5, ri.getPreparationNote());
                        pstmtRecIng.executeUpdate(); } } 
                for (RecipeStep step : recipe.getSteps()) { 
                    try (PreparedStatement pstmtStep = conn.prepareStatement(insertStepSQL)) { 
                        pstmtStep.setInt(1, generatedRecipeId); 
                        pstmtStep.setInt(2, step.getStepNumber()); 
                        pstmtStep.setString(3, step.getInstruction()); 
                        pstmtStep.executeUpdate(); } } conn.commit(); return true; } 
        catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); 
                } catch (SQLException ex) { 
                    ex.printStackTrace(); 
                } 
            }
            lastSaveError = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            System.err.println("Error saving recipe: " + lastSaveError);
            return false; 
        } finally { if (conn != null) { 
            try { conn.setAutoCommit(true); 
            conn.close(); 
            } 
            catch (SQLException e) { 
                e.printStackTrace(); 
            } 
        } 
    } 
    }

    public String getLastSaveError() {
        return lastSaveError;
    }

    private int getIngredientId(Connection conn, String ingredientName) throws SQLException {
        String sql = "SELECT ingredient_id FROM INGREDIENTS WHERE ingredient_name = ? ORDER BY ingredient_id LIMIT 1;";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, ingredientName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt("ingredient_id") : -1;
            }
        }
    }

    private void ensureRecipeSchema(Connection conn) throws SQLException {
        if (!hasColumn(conn, "RECIPE", "servings")) {
            try (Statement statement = conn.createStatement()) {
                statement.execute("ALTER TABLE RECIPE ADD COLUMN servings INTEGER NOT NULL DEFAULT 1;");
            }
        }
        if (!hasColumn(conn, "RECIPE", "source_url")) {
            try (Statement statement = conn.createStatement()) {
                statement.execute("ALTER TABLE RECIPE ADD COLUMN source_url TEXT;");
            }
        }
        if (!hasColumn(conn, "RECIPE", "created_at")) {
            try (Statement statement = conn.createStatement()) {
                statement.execute("ALTER TABLE RECIPE ADD COLUMN created_at TEXT;");
            }
        }
        if (!hasColumn(conn, "RECIPE_INGREDIENTS", "preparation_note")) {
            try (Statement statement = conn.createStatement()) {
                statement.execute("ALTER TABLE RECIPE_INGREDIENTS ADD COLUMN preparation_note TEXT;");
            }
            if (hasColumn(conn, "RECIPE_INGREDIENTS", "preperation_note")) {
                try (Statement statement = conn.createStatement()) {
                    statement.execute("UPDATE RECIPE_INGREDIENTS SET preparation_note = preperation_note;");
                }
            }
        }
    }

    private boolean hasColumn(Connection conn, String tableName, String columnName) throws SQLException {
        try (Statement statement = conn.createStatement();
                ResultSet resultSet = statement.executeQuery("PRAGMA table_info(" + tableName + ");")) {
            while (resultSet.next()) {
                if (columnName.equalsIgnoreCase(resultSet.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<Recipe> getSavedRecipesByUser(int userId) {
        List<Recipe> recipeList = new ArrayList<>();
        String sql = "SELECT * FROM RECIPE WHERE user_id = ? ORDER BY created_at DESC;";

        try (Connection conn = getConnection()) {
            ensureRecipeSchema(conn);
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();

                while (rs.next()) {
                    int recipeId = rs.getInt("recipe_id");
                    Recipe recipe = new Recipe(
                            recipeId,
                            rs.getString("recipe_name"),
                            rs.getString("description"),
                            rs.getInt("prep_time_mins"),
                            rs.getInt("cook_time_mins"),
                            rs.getInt("servings")
                    );
                    recipe.setIngredients(getIngredientsForRecipe(conn, recipeId));
                    recipe.setSteps(getStepsForRecipe(conn, recipeId));
                    recipeList.add(recipe);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error reading saved recipes: " + e.getMessage());
        }
        return recipeList;
    }

    private List<RecipeIngredient> getIngredientsForRecipe(Connection conn, int recipeId) throws SQLException {
        List<RecipeIngredient> ingredients = new ArrayList<>();
        String sql = "SELECT ri.recipe_ingredient_id, ri.quantity, ri.unit, ri.preparation_note, "
                + "i.ingredient_id, i.ingredient_name, i.default_unit, i.category, i.calories, i.protein, i.fat, i.carbs "
                + "FROM RECIPE_INGREDIENTS ri "
                + "JOIN INGREDIENTS i ON ri.ingredient_id = i.ingredient_id "
                + "WHERE ri.recipe_id = ?;";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, recipeId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Ingredient base = new Ingredient(
                        rs.getInt("ingredient_id"),
                        rs.getString("ingredient_name"),
                        rs.getString("default_unit"),
                        rs.getString("category"),
                        rs.getDouble("calories"),
                        rs.getDouble("protein"),
                        rs.getDouble("fat"),
                        rs.getDouble("carbs")
                );

                RecipeIngredient ri = new RecipeIngredient(
                        rs.getInt("recipe_ingredient_id"),
                        recipeId,
                        base,
                        rs.getDouble("quantity"),
                        rs.getString("unit"),
                        rs.getString("preparation_note")
                );
                ingredients.add(ri);
            }
        }
        return ingredients;
    }

    private List<RecipeStep> getStepsForRecipe(Connection conn, int recipeId) throws SQLException {
        List<RecipeStep> steps = new ArrayList<>();
        String sql = "SELECT * FROM RECIPE_STEPS WHERE recipe_id = ? ORDER BY step_number ASC;";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, recipeId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                RecipeStep step = new RecipeStep(
                        rs.getInt("step_id"),
                        recipeId,
                        rs.getInt("step_number"),
                        rs.getString("instruction")
                );
                steps.add(step);
            }
        }
        return steps;
    }

    public List<Recipe> searchRecipes(int userId, String keyword) {
        List<Recipe> results = new ArrayList<>();
        String sql = "SELECT * FROM RECIPE WHERE user_id = ? AND (recipe_name LIKE ? OR description LIKE ?) ORDER BY created_at DESC;";

        try (Connection conn = getConnection()) {
            ensureRecipeSchema(conn);
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, userId);
                String searchPattern = "%" + keyword.trim() + "%";
                pstmt.setString(2, searchPattern);
                pstmt.setString(3, searchPattern);

                ResultSet rs = pstmt.executeQuery();
                while (rs.next()) {
                    int recipeId = rs.getInt("recipe_id");
                    Recipe recipe = new Recipe(
                            recipeId,
                            rs.getString("recipe_name"),
                            rs.getString("description"),
                            rs.getInt("prep_time_mins"),
                            rs.getInt("cook_time_mins"),
                            rs.getInt("servings")
                    );
                    recipe.setIngredients(getIngredientsForRecipe(conn, recipeId));
                    recipe.setSteps(getStepsForRecipe(conn, recipeId));
                    results.add(recipe);
                }
            }
        } catch (SQLException e) {
            System.err.println("Search query error: " + e.getMessage());
        }
        return results;
    }

    public boolean deleteRecipe(int recipeId) {
        String sql = "DELETE FROM RECIPE WHERE recipe_id = ?;";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, recipeId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Recipe deletion error: " + e.getMessage());
            return false;
        }
    }
}
