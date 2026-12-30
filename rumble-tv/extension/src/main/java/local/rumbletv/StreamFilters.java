package local.rumbletv;

import java.util.List;
import java.util.Locale;

/** Comma/newline-separated rules; names are exact, title/tag keywords are literal substrings. */
public final class StreamFilters {
    public static final String CHANNELS = "hidden_channels";
    public static final String CATEGORIES = "hidden_categories";
    public static final String WORDS = "hidden_words";
    private StreamFilters() {}
    public static Object unwrap(Object item) { return null; }
    public static String channel(Object item) { return null; }
    public static String title(Object item) { return null; }
    public static Object categories(Object item) { return null; }
    public static List<?> tags(Object item) { return null; }
    public static Object firstCategory(Object categories) { return null; }
    public static Object secondCategory(Object categories) { return null; }
    public static String categoryTitle(Object category) { return null; }

    public static boolean matches(String rules, String value, boolean substring) {
        if (value == null || rules.isEmpty()) return false;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (String token : rules.split("[,\\r\\n]+")) {
            String rule = token.trim().toLowerCase(Locale.ROOT);
            if (!rule.isEmpty() && (substring ? normalized.contains(rule) : normalized.equals(rule))) return true;
        }
        return false;
    }
    public static boolean hidden(Object item) {
        if (!RuntimeSettings.streamAvailable() || !RuntimeSettings.settingsInstalled() || item == null) return false;
        String channels = RuntimeSettings.text(CHANNELS), cats = RuntimeSettings.text(CATEGORIES), words = RuntimeSettings.text(WORDS);
        if (channels.isEmpty() && cats.isEmpty() && words.isEmpty()) return false;
        Object video = unwrap(item);
        if (matches(channels, channel(video), false) || matches(words, title(video), true)) return true;
        Object categories = categories(video);
        if (!cats.isEmpty() && categories != null) {
            if (categories instanceof List) {
                for (Object category : (List<?>) categories) if (matches(cats, categoryTitle(category), false)) return true;
            } else if (matches(cats, categoryTitle(firstCategory(categories)), false)
                    || matches(cats, categoryTitle(secondCategory(categories)), false)) return true;
        }
        List<?> tags = words.isEmpty() ? null : tags(video);
        if (tags != null) for (Object tag : tags) if (tag instanceof String && matches(words, (String) tag, true)) return true;
        return false;
    }
}
