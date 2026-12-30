import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;

public final class DatabaseControllerTest {

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("recipe-login-test", ".db");
        Path unavailableDatabaseFile = Files.createTempFile("recipe-registration-failure-test", ".db");
        try {
            DatabaseController databaseController = new DatabaseController(databaseFile.toString());
            try (Connection connection = databaseController.getConnection();
                    Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE USERS (user_id INTEGER PRIMARY KEY, username TEXT NOT NULL UNIQUE, password_hash TEXT NOT NULL)");
            }

            try (Connection connection = databaseController.getConnection();
                    PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO USERS (user_id, username, password_hash) VALUES (?, ?, ?)")) {
                statement.setInt(1, 42);
                statement.setString(2, "test-user");
                statement.setString(3, databaseController.hashPassword("correct-password"));
                statement.executeUpdate();
            }

            assertEquals(42, databaseController.loginUser("test-user", "correct-password"), "valid login");
            assertEquals(-1, databaseController.loginUser("test-user", "wrong-password"), "invalid password");
            assertEquals(-1, databaseController.loginUser("unknown-user", "correct-password"), "unknown user");

            assertEquals(true, databaseController.registerUser("  new-user  ", "new-password"), "account registration");
            int registeredUserId = databaseController.loginUser("new-user", "new-password");
            if (registeredUserId == -1) {
                throw new AssertionError("registered account should accept its password");
            }
            assertEquals(-1, databaseController.loginUser("new-user", "wrong-password"), "registered account rejects wrong password");
            assertEquals(false, databaseController.registerUser("new-user", "another-password"), "duplicate username registration");
            assertEquals(registeredUserId, databaseController.loginUser("new-user", "new-password"), "duplicate registration preserves original account");

            DatabaseController unavailableDatabaseController = new DatabaseController(unavailableDatabaseFile.toString());
            assertEquals(false, unavailableDatabaseController.registerUser("new-user", "new-password"),
                    "registration fails when the USERS table is unavailable");
            System.out.println("DatabaseController tests passed.");
        } finally {
            Files.deleteIfExists(databaseFile);
            Files.deleteIfExists(unavailableDatabaseFile);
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
}