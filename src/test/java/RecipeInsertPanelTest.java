import javax.swing.JButton;
import java.lang.reflect.Field;

public final class RecipeInsertPanelTest {

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        testSavedRecipesButtonAccess();
        testDisabledButtonDoesNotFire();
        System.out.println("Recipe insert panel tests passed.");
    }

    private static void testSavedRecipesButtonAccess() throws Exception {
        RecipeInsertPanel panel = new RecipeInsertPanel(null);
        JButton button = field(panel, "savedRecipesButton", JButton.class);

        assertEquals("Saved Recipes", button.getText(), "saved recipes button label");
        assertEquals(false, button.isEnabled(), "button starts disabled without a user");

        panel.updateSavedRecipesButtonState(false, 12);
        assertEquals(true, button.isEnabled(), "signed-in user can open saved recipes");

        panel.updateSavedRecipesButtonState(true, 12);
        assertEquals(false, button.isEnabled(), "guest cannot open saved recipes");

        panel.updateSavedRecipesButtonState(false, -1);
        assertEquals(false, button.isEnabled(), "missing user id keeps button disabled");
    }

    private static void testDisabledButtonDoesNotFire() throws Exception {
        RecipeInsertPanel panel = new RecipeInsertPanel(null);
        JButton button = field(panel, "savedRecipesButton", JButton.class);
        int[] clicks = {0};
        button.addActionListener(evt -> clicks[0]++);

        button.doClick();

        assertEquals(0, clicks[0], "disabled button ignores clicks");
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