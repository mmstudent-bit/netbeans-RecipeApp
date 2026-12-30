import javax.swing.JButton;
import java.lang.reflect.Field;

public final class LoginPanelTest {

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        testCreateAccountButtonIsAvailable();
        testCredentialValidation();
        System.out.println("Login panel tests passed.");
    }

    private static void testCreateAccountButtonIsAvailable() throws Exception {
        LoginPanel panel = new LoginPanel(null);
        JButton createAccountButton = field(panel, "createAccountButton", JButton.class);

        assertEquals("Create Account", createAccountButton.getText(), "create account button label");
        assertEquals(true, createAccountButton.getActionListeners().length > 0, "create account button action");
    }

    private static void testCredentialValidation() {
        assertEquals(false, LoginPanel.hasCredentials("", "password"), "empty username rejected");
        assertEquals(false, LoginPanel.hasCredentials("username", ""), "empty password rejected");
        assertEquals(false, LoginPanel.hasCredentials("   ", "password"), "blank username rejected");
        assertEquals(true, LoginPanel.hasCredentials("username", "password"), "complete credentials accepted");
    }

    private static <T> T field(Object target, String name, Class<T> type) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }

    private static void assertEquals(Object expected, Object actual, String description) {
        if (!expected.equals(actual)) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }
}