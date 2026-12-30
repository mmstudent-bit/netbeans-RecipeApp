import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


    public class RecipeDataCleaner {
        public static String cleanText(String input) {
            if (input == null) return "";
            String cleaned = input.replace("\\\\n", "\\n")
                                    .replace("\\\\r", "\\r")
                                    .replace("\\\\t", "\\t")
                                    .replace(" ", " ")
                                    .replace("&amp;", "&amp;");

            cleaned = cleaned.replaceAll("(?i)^\\\\s*\\)?n\\s*-?", "")
                    .replaceAll("(?i)^\\s*instructions\\s*:\\s*", "");

            return cleaned.trim(); }

        public static List<String> parseLines(String rawText) {
            List<String> items = new ArrayList<>();
            if (rawText == null || rawText.trim().isEmpty()) {
                return items;
            }
            String sanitized = cleanText(rawText);
            String[] lines = sanitized.split("\\r?\\n");

            for (String line : lines) {
                String trimmed = line.trim();
                trimmed = trimmed.replaceFirst("^(?:[-*\\u2022]\\s*|\\d+[.)]\\s+|\\(\\d+\\)\\s+)", "").trim();
                if (!trimmed.isEmpty()) {
                    items.add(trimmed);
                }
            } return items;
        }

        public static String stripHtmlTags(String htmlInput) {
            if (htmlInput == null)
                return "";
            return htmlInput.replaceAll("<[^>]*>", "").trim();
        }
    }