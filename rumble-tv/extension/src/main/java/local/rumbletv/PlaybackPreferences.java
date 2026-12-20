package local.rumbletv;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Map;

/** Local playback preferences; no networking or account access. */
public final class PlaybackPreferences {
    private static SharedPreferences preferences;

    public static void initialize(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences("rumble_tv_patches", Context.MODE_PRIVATE);
    }

    public static String defaultSpeedName() {
        return "NORMAL";
    }

    public static void rememberSpeed(Enum<?> speed) {
        if (preferences != null && speed != null) {
            preferences.edit().putString("playback_speed", speed.name()).apply();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void restoreSpeed(Map<Object, Object> speeds) {
        String name = preferences == null ? defaultSpeedName()
                : preferences.getString("playback_speed", defaultSpeedName());
        for (Map.Entry<Object, Object> entry : speeds.entrySet()) {
            if (entry.getValue() instanceof Enum) {
                Enum current = (Enum) entry.getValue();
                try {
                    entry.setValue(Enum.valueOf(current.getDeclaringClass(), name));
                } catch (IllegalArgumentException ignored) {
                    // Retain the app's normal speed if an old preference is invalid.
                }
            }
        }
    }

    private PlaybackPreferences() {}
}
