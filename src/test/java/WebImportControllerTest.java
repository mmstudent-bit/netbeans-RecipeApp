import com.sun.net.httpserver.HttpServer;
import org.jsoup.HttpStatusException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class WebImportControllerTest {

    public static void main(String[] args) throws Exception {
        testAllrecipesMarkup();
        testAllrecipesArticleStepsMarkup();
        testAllrecipesArticleStepsFromUrl();
        testLegacyAllrecipesMarkup();
        testGenericMarkup();
        testInvalidAndEmptySource();
        testHttp402();
        System.out.println("WebImportController tests passed.");
    }

    private static void testLegacyAllrecipesMarkup() throws Exception {
        String html = """
                <html><body>
                <h1 id="recipe-main-content">Legacy Cookie Recipe</h1>
                <span class="ingredients-item-name">1 cup flour</span>
                <span class="recipe-directions__list--item">Mix the flour with the other ingredients.</span>
                </body></html>
                """;

        Recipe recipe = new WebImportController().extractRecipeFromHtml(html);
        assertEquals(1, recipe.getIngredients().size(), "legacy Allrecipes ingredient count");
        assertEquals(1, recipe.getSteps().size(), "legacy Allrecipes direction count");
    }

    private static void testAllrecipesMarkup() throws Exception {
        String html = """
                <html><body>
                <h1 id="recipe-main-content">Chocolate Chip Cookies</h1>
                <ul class="mm-recipes-structured-ingredients__list">
                    <li class="mm-recipes-structured-ingredients__list-item">2 cups flour</li>
                    <li class="mm-recipes-structured-ingredients__list-item">1 cup sugar</li>
                </ul>
                <ol class="mm-recipes-steps__list">
                    <li class="mm-recipes-steps__list-item">Preheat the oven to 350 degrees.</li>
                    <li class="mm-recipes-steps__list-item">Bake until the edges are golden.</li>
                </ol>
                </body></html>
                """;

        Recipe recipe = new WebImportController().extractRecipeFromHtml(html);
        assertEquals("Chocolate Chip Cookies", recipe.getRecipeName(), "Allrecipes title");
        assertEquals(2, recipe.getIngredients().size(), "Allrecipes ingredient count");
        assertEquals(2, recipe.getSteps().size(), "Allrecipes direction count");
        assertEquals("Imported from pasted page source", recipe.getDescription(), "pasted-source description");
    }

    private static void testAllrecipesArticleStepsMarkup() throws Exception {
        String html = """
                <html><body>
                <h1>Chocolate Chip Cookies</h1>
                <ul class="mm-recipes-structured-ingredients__list">
                    <li class="mm-recipes-structured-ingredients__list-item">2 cups flour</li>
                </ul>
                <div class="mm-recipes-steps">
                    <h2>Directions</h2>
                    <div class="mm-recipes-steps__content">
                        <ol id="mntl-sc-block_33-0">
                            <li><p class="mntl-sc-block-html">Gather your ingredients.</p>
                                <figure><figcaption><p>Photo caption, not a direction.</p></figcaption></figure></li>
                            <li><p class="mntl-sc-block-html">Mix.</p></li>
                            <li><p class="mntl-sc-block-html">350 degrees F is the oven temperature.</p></li>
                        </ol>
                        <div class="mntl-sc-block-callout"><h3>Tips</h3><p>Tip text is not a direction.</p></div>
                    </div>
                </div>
                </body></html>
                """;

        Recipe recipe = new WebImportController().extractRecipeFromHtml(html);
        assertEquals(3, recipe.getSteps().size(), "Allrecipes article direction count");
        assertEquals("Gather your ingredients.", recipe.getSteps().get(0).getInstruction(), "first Allrecipes direction");
        assertEquals("Mix.", recipe.getSteps().get(1).getInstruction(), "short Allrecipes direction");
        assertEquals("350 degrees F is the oven temperature.", recipe.getSteps().get(2).getInstruction(), "number-leading Allrecipes direction");
        assertEquals(false, recipe.getSteps().stream().anyMatch(step -> step.getInstruction().contains("caption")
                || step.getInstruction().contains("Tip text")), "captions and tips excluded from directions");
    }

    private static void testAllrecipesArticleStepsFromUrl() throws Exception {
        String html = """
                <html><body>
                <h1>URL Recipe</h1>
                <div class="mm-recipes-steps__content"><ol>
                    <li><p>Stir the ingredients together.</p></li>
                    <li><p>Cook until done.</p></li>
                </ol></div>
                </body></html>
                """;
        byte[] response = html.getBytes(StandardCharsets.UTF_8);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/recipe", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/recipe";
            Recipe recipe = new WebImportController().extractRecipeFromURL(url);
            assertEquals(2, recipe.getSteps().size(), "URL Allrecipes direction count");
            assertEquals("Cook until done.", recipe.getSteps().get(1).getInstruction(), "last URL Allrecipes direction");
        } finally {
            server.stop(0);
        }
    }

    private static void testGenericMarkup() throws Exception {
        String html = """
                <html><body>
                <h1>Simple Soup</h1>
                <ul class="recipe-ingredients"><li>1 cup broth</li></ul>
                <ol class="recipe-steps"><li>Heat the broth until simmering.</li></ol>
                </body></html>
                """;

        Recipe recipe = new WebImportController().extractRecipeFromHtml(html);
        assertEquals("Simple Soup", recipe.getRecipeName(), "generic title");
        assertEquals(1, recipe.getIngredients().size(), "generic ingredient count");
        assertEquals(1, recipe.getSteps().size(), "generic direction count");
    }

    private static void testInvalidAndEmptySource() throws Exception {
        WebImportController controller = new WebImportController();
        expectThrows(IllegalArgumentException.class, () -> controller.extractRecipeFromHtml(null));
        expectThrows(IllegalArgumentException.class, () -> controller.extractRecipeFromHtml("  "));
        expectThrows(IOException.class, () -> controller.extractRecipeFromHtml("<html><body><h1>Access denied</h1></body></html>"));
        expectThrows(IOException.class, () -> controller.extractRecipeFromHtml("<html><body><nav><ul><li>1 cup flour</li></ul><ol><li>Stir until everything is mixed together.</li></ol></nav></body></html>"));
        assertEquals(false, controller.validateURL("file:///recipe.html"), "file URL validation");
    }

    private static void testHttp402() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/blocked", exchange -> {
            exchange.sendResponseHeaders(402, -1);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/blocked";
            HttpStatusException exception = expectThrows(HttpStatusException.class,
                    () -> new WebImportController().extractRecipeFromURL(url));
            assertEquals(402, exception.getStatusCode(), "HTTP error status");
            String message = WebImportController.httpFailureMessage(exception.getStatusCode());
            assertContains(message, "HTTP 402", "HTTP 402 user message");
            assertContains(message, "cannot override", "HTTP 402 access-decision guidance");
            assertContains(message, "only on this computer", "local pasted-source guidance");
        } finally {
            server.stop(0);
        }
    }

    private static <T extends Throwable> T expectThrows(Class<T> expectedType, ThrowingRunnable action) throws Exception {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expectedType.isInstance(actual)) {
                return expectedType.cast(actual);
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName() + " but got " + actual, actual);
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " to be thrown");
    }

    private static void assertEquals(Object expected, Object actual, String description) {
        if (!expected.equals(actual)) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertContains(String text, String expected, String description) {
        if (!text.contains(expected)) {
            throw new AssertionError(description + ": expected text to contain <" + expected + "> but was <" + text + ">");
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}