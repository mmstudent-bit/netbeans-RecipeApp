package org.example;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Robust JSoup HTML Web Scraping Controller tailored for IB CS IA Criterion C requirements.
 * Implements browser spoofing, timeout thresholds, and structured parsing fallback.
 */
public class WebImportController {

    private static final int TIMEOUT_MS = 10000; // Capped at 10 seconds per Success Criterion #2
    private static final String BROWSER_USER_AGENT = 
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    public Recipe extractRecipeFromURL(String recipeUrl) throws IOException {
        // 1. Sanitize and validate URL structure
        if (!validateURL(recipeUrl)) {
            throw new IllegalArgumentException("Invalid URL protocol. String must begin with http:// or https://");
        }

        // 2. Execute HTTP GET with browser spoofing & 10s timeout threshold
        Document doc = Jsoup.connect(recipeUrl.trim())
                            .userAgent(BROWSER_USER_AGENT)
                            .referrer("https://www.google.com")
                            .timeout(TIMEOUT_MS)
                            .followRedirects(true)
                            .ignoreHttpErrors(false)
                            .get();

        // 3. Extract recipe fields
        String title = parseRecipeTitle(doc);
        List<RecipeIngredient> ingredients = parseIngredients(doc);
        List<RecipeStep> steps = parseInstructions(doc);

        if (ingredients.isEmpty() && steps.isEmpty()) {
            throw new IOException("Failed to locate recipe ingredients or steps in page HTML.");
        }

        // 4. Construct Recipe POJO instance
        Recipe recipe = new Recipe();
        recipe.setRecipeName(title);
        recipe.setIngredients(ingredients);
        recipe.setSteps(steps);
        recipe.setDescription("Imported from: " + recipeUrl);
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

    private String parseRecipeTitle(Document doc) {
        String[] selectors = { "h1.recipe-title", "h1.entry-title", "h1.headline", "h1" };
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
        Elements elements = doc.select("ul.recipe-ingredients li, li.ingredient, div.ingredient, ul li");
        
        for (Element elem : elements) {
            String rawLine = elem.text().trim();
            if (!rawLine.isEmpty() && rawLine.length() < 120 && Character.isDigit(rawLine.charAt(0))) {
                Ingredient baseIng = new Ingredient(0, rawLine, "item", "General", 100.0, 2.0, 1.0, 10.0);
                RecipeIngredient recIng = new RecipeIngredient(0, 0, baseIng, 1.0, "portion", rawLine);
                list.add(recIng);
            }
        }
        return list;
    }

    private List<RecipeStep> parseInstructions(Document doc) {
        List<RecipeStep> steps = new ArrayList<>();
        Elements elements = doc.select("ol.recipe-steps li, ol.instructions li, div.step, ol li");
        int stepNum = 1;
        for (Element elem : elements) {
            String stepText = elem.text().trim();
            if (!stepText.isEmpty() && stepText.length() > 5) {
                steps.add(new RecipeStep(0, 0, stepNum++, stepText));
            }
        }
        return steps;
    }
}