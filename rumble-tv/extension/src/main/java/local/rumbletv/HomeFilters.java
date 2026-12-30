package local.rumbletv;

import java.util.ArrayList;
import java.util.List;

/** Typed bridges below are filled by the patches for the supported TV version. */
public final class HomeFilters {
    private HomeFilters() {}

    public static boolean isBoosted(Object video) { return false; }
    public static String sectionKind(Object section) { return ""; }
    public static String sectionTitle(Object section) { return ""; }
    public static String hiddenKinds() { return "shorts"; }
    public static String hiddenTitles() { return ""; }

    public static List<?> filterVideos(List<?> videos) {
        if (videos == null) return null;
        ArrayList<Object> kept = new ArrayList<>(videos.size());
        for (Object video : videos) {
            if (video == null || (!isBoosted(video) && !StreamFilters.hidden(video))) kept.add(video);
        }
        return kept;
    }

    private static boolean contains(String entries, String value) {
        if (value == null || entries.isEmpty()) return false;
        for (String entry : entries.split(",")) {
            if (!entry.trim().isEmpty() && entry.trim().equalsIgnoreCase(value.trim())) return true;
        }
        return false;
    }

    public static List<?> filterSections(List<?> sections) {
        if (sections == null) return null;
        ArrayList<Object> kept = new ArrayList<>(sections.size());
        for (Object section : sections) {
            if (section == null || (!contains(hiddenKinds(), sectionKind(section))
                    && !contains(hiddenTitles(), sectionTitle(section)))) kept.add(section);
        }
        return kept;
    }
}
