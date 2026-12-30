package local.rumbletv;

import java.util.ArrayList;
import java.util.List;

/** Recognizes only supported video types; unrelated paging entries pass through. */
public final class FeedFilters {
    private FeedFilters() {}

    public static boolean isBoosted(Object item) { return false; }

    public static List<?> filter(List<?> items) {
        if (items == null) return null;
        ArrayList<Object> kept = null;
        for (int i = 0; i < items.size(); i++) {
            Object item = items.get(i);
            if (isBoosted(item) || StreamFilters.hidden(item)) {
                if (kept == null) {
                    kept = new ArrayList<>(items.size());
                    kept.addAll(items.subList(0, i));
                }
            } else if (kept != null) {
                kept.add(item);
            }
        }
        return kept == null ? items : kept;
    }
}
