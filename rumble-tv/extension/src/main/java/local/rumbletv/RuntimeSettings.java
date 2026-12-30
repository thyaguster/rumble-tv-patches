package local.rumbletv;

import android.content.Context;
import android.content.SharedPreferences;

/** Local settings. Patch-time defaults remain effective without the settings patch. */
public final class RuntimeSettings {
    private static volatile SharedPreferences preferences;
    public static final String FILL = "fill_screen";
    public static final String RELATED = "hide_related_row";
    public static final String SKIP = "skip_seconds";
    public static final String QUALITY = "quality_height";
    public static final int[] SKIPS = {5, 10, 15, 30, 60};
    public static final int[] QUALITIES = {0, 360, 480, 720, 1080, 1440, 2160};

    private RuntimeSettings() {}
    public static void initialize(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences("rumble_tv_patch_settings", Context.MODE_PRIVATE);
    }
    // Filled independently by the patches actually selected in this build.
    public static boolean settingsInstalled() { return false; }
    public static boolean fillAvailable() { return false; }
    public static boolean relatedAvailable() { return false; }
    public static boolean skipAvailable() { return false; }
    public static boolean qualityAvailable() { return false; }
    public static boolean sleepAvailable() { return false; }
    public static boolean streamAvailable() { return false; }
    public static String text(String key) {
        SharedPreferences current = preferences;
        if (!settingsInstalled() || current == null) return "";
        try { String value = current.getString(key, ""); return value == null ? "" : value; }
        catch (ClassCastException ignored) { return ""; }
    }
    public static void setText(String key, String value) {
        preferences.edit().putString(key, value).apply();
    }
    public static int defaultSkipSeconds() { return 30; }
    public static int defaultQualityHeight() { return 1080; }

    private static boolean readBoolean(String key, boolean fallback) {
        SharedPreferences current = preferences;
        if (!settingsInstalled() || current == null) return fallback;
        try { return current.getBoolean(key, fallback); }
        catch (ClassCastException ignored) { return fallback; }
    }
    private static int readChoice(String key, int fallback, int[] choices) {
        SharedPreferences current = preferences;
        if (!settingsInstalled() || current == null) return fallback;
        int value;
        try { value = current.getInt(key, fallback); }
        catch (ClassCastException ignored) { return fallback; }
        for (int choice : choices) if (value == choice) return value;
        return fallback;
    }
    public static boolean fillScreenEnabled() { return readBoolean(FILL, true); }
    public static boolean hideRelatedEnabled() { return readBoolean(RELATED, true); }
    public static int skipSeconds() { return readChoice(SKIP, defaultSkipSeconds(), SKIPS); }
    public static int skipMillis() { return skipSeconds() * 1000; }
    public static int qualityHeight() { return readChoice(QUALITY, defaultQualityHeight(), QUALITIES); }
    public static int startingHeight(int original) { int value = qualityHeight(); return value == 0 ? original : value; }
    public static boolean adaptiveQuality(boolean original) { return qualityHeight() == 0 && original; }
    public static void setBoolean(String key, boolean value) { preferences.edit().putBoolean(key, value).apply(); }
    public static void setInt(String key, int value) { preferences.edit().putInt(key, value).apply(); }
    public static void reset() { preferences.edit().clear().apply(); }
}
