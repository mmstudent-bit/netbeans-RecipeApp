

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/** Imports recipe data from accessible HTML pages. */
public class WebImportController {

    private static final int TIMEOUT_MS = 10000; // Capped at 10 seconds per Success Criterion #2
    public Recipe extractRecipeFromURL(String recipeUrl) throws IOException {
        if (!validateURL(recipeUrl)) {
            throw new IllegalArgumentException("Invalid URL protocol. String must begin with http:// or https://");
        }

        Document doc = Jsoup.connect(recipeUrl.trim())
                            .timeout(TIMEOUT_MS)
                            .followRedirects(true)
                            .get();

        return extractRecipeFromDocument(doc, recipeUrl.trim());
    }

    public Recipe extractRecipeFromHtml(String html) throws IOException {
        if (html == null || html.trim().isEmpty()) {
            throw new IllegalArgumentException("Paste the recipe page source before importing.");
        }

        return extractRecipeFromDocument(Jsoup.parse(html), "pasted page source");
    }

    private Recipe extractRecipeFromDocument(Document doc, String sourceDescription) throws IOException {
        String title = parseRecipeTitle(doc);
        List<RecipeIngredient> ingredients = parseIngredients(doc);
        List<RecipeStep> steps = parseInstructions(doc);

        if (ingredients.isEmpty() && steps.isEmpty()) {
            throw new IOException("Could not find recipe ingredients or directions in the page source.");
        }

        Recipe recipe = new Recipe();
        recipe.setRecipeName(title);
        recipe.setIngredients(ingredients);
        recipe.setSteps(steps);
        recipe.setDescription("Imported from " + sourceDescription);
        recipe.setServings(4);

        return recipe;
    }

    public boolean validateURL(String urlString) {
        if (urlString == null || urlString.trim().isEmpty()) return false;
        try {
            URI uri = new URI(urlString.trim());
            String scheme = uri.getScheme();
            return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
        } catch (Exception e) {
            return false;
        }
    }

    static String httpFailureMessage(int statusCode) {
        if (statusCode == 402) {
            return "The website returned HTTP 402 and rejected the automatic request. This import cannot override that decision. If you can view the recipe in your browser, choose Paste page source; the HTML will be processed only on this computer.";
        }
        return "The website returned HTTP " + statusCode + " and rejected the request. If you can view the recipe in your browser, choose Paste page source to import its HTML locally.";
    }

    private String parseRecipeTitle(Document doc) {
        String[] selectors = { "h1#recipe-main-content", "h1.recipe-title", "h1.entry-title", "h1.headline", "h1" };
        for (String selector : selectors) {
            Element el = doc.selectFirst(selector);
            if (el != null && !el.text().trim().isEmpty()) {
                return el.text().trim();
            }
        }
        return "Imported Recipe";
    }

    private List<RecipeIngredient> parseIngredients(Document doc) {
        List<RecipeIngredient> list = new ArrayList<>();
        Elements elements = doc.select("ul.mm-recipes-structured-ingredients__list li, li.ingredients-item, ul.recipe-ingredients li, li.ingredient, div.ingredient");
        if (elements.isEmpty()) {
            elements = doc.select(".ingredients-item-name, [data-ingredient-name='true']");
        }

        for (Element elem : elements) {
            String rawLine = elem.text().trim();
            if (!rawLine.isEmpty() && rawLine.length() < 120) {
                Ingredient baseIng = new Ingredient(0, rawLine, "item", "General", 100.0, 2.0, 1.0, 10.0);
                RecipeIngredient recIng = new RecipeIngredient(0, 0, baseIng, 1.0, "portion", rawLine);
                list.add(recIng);
            }
        }
        return list;
    }

    private List<RecipeStep> parseInstructions(Document doc) {
        List<RecipeStep> steps = new ArrayList<>();
        Elements allrecipesSteps = doc.select(".mm-recipes-steps__content > ol > li, .mm-recipes-steps > ol > li");
        for (Element elem : allrecipesSteps) {
            Element instruction = elem.clone();
            instruction.select("figure, .mntl-figure-caption, noscript, img, picture, video, audio").remove();
            addInstruction(steps, instruction.text());
        }
        if (!steps.isEmpty()) {
            return steps;
        }

        Elements elements = doc.select("ol.mm-recipes-steps__list li, .mm-recipes-steps__list-item, .recipe-directions__list--item, ol.recipe-steps li, ol.instructions li, div.step");
        for (Element elem : elements) {
            addInstruction(steps, elem.text());
        }
        return steps;
    }

    private void addInstruction(List<RecipeStep> steps, String text) {
        String instruction = text == null ? "" : text.trim();
        if (instruction.isEmpty()) {
            return;
        }

        steps.add(new RecipeStep(0, 0, steps.size() + 1, instruction));
    }
}