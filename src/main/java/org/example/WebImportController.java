package org.example;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class WebImportController {

    private static final int TIMEOUT_MS = 8000;
    private static final String USER_AGENT = 
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Safari/537.36";

    public Recipe extractRecipeFromURL(String recipeUrl) throws IOException {
        if (!validateURL(recipeUrl)) {
            throw new IllegalArgumentException("Invalid URL format: " + recipeUrl);
        }

        Document doc = Jsoup.connect(recipeUrl)
                            .userAgent(USER_AGENT)
                            .timeout(TIMEOUT_MS)
                            .get();

        String title = parseRecipeTitle(doc);
        List<RecipeIngredient> ingredients = parseIngredients(doc);
        List<RecipeStep> steps = parseInstructions(doc);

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
            URL url = new URL(urlString);
            String protocol = url.getProtocol();
            return "http".equalsIgnoreCase(protocol) || "https".equalsIgnoreCase(protocol);
        } catch (MalformedURLException e) {
            return false;
        }
    }

    private String parseRecipeTitle(Document doc) {
        String[] selectors = { "h1.recipe-title", "h1.entry-title", "h1.fn", "h1" };
        for (String selector : selectors) {
            Element el = doc.selectFirst(selector);
            if (el != null && !el.text().trim().isEmpty()) return el.text().trim();
        }
        return "Untitled Scraped Recipe";
    }

    private List<RecipeIngredient> parseIngredients(Document doc) {
        List<RecipeIngredient> list = new ArrayList<>();
        Elements elements = doc.select("ul.recipe-ingredients li, li.ingredient, div.ingredient");
        for (Element elem : elements) {
            String rawLine = elem.text().trim();
            if (!rawLine.isEmpty()) {
                Ingredient baseIng = new Ingredient(0, rawLine, "unit", "General", 120.0, 3.0, 2.0, 15.0);
                RecipeIngredient recIng = new RecipeIngredient(0, 0, baseIng, 1.0, "item", rawLine);
                list.add(recIng);
            }
        }
        return list;
    }

    private List<RecipeStep> parseInstructions(Document doc) {
        List<RecipeStep> steps = new ArrayList<>();
        Elements elements = doc.select("ol.recipe-steps li, ul.instructions li, div.step");
        int stepNum = 1;
        for (Element elem : elements) {
            String stepText = elem.text().trim();
            if (!stepText.isEmpty()) {
                steps.add(new RecipeStep(0, 0, stepNum++, stepText));
            }
        }
        return steps;
    }
}