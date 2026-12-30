package local.rumbletv;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.lang.ref.WeakReference;

/** A device-local elapsed-time timer. Never starts or resumes playback. */
public final class SleepTimer {
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static volatile WeakReference<Object> player = new WeakReference<>(null);
    private static long deadline;
    private static final Runnable expiry = SleepTimer::tick;
    private SleepTimer() {}
    public static void bind(Object current) { player = new WeakReference<>(current); }
    public static void unbind(Object current) {
        if (player.get() == current) player = new WeakReference<>(null);
    }
    public static void pause(Object current) { }
    public static long remainingMillis() { return Math.max(0L, deadline - SystemClock.elapsedRealtime()); }
    public static boolean active() { return deadline != 0; }
    public static void cancel() { deadline = 0; handler.removeCallbacks(expiry); }
    public static void start(int minutes) {
        if (minutes < 1 || minutes > 240) throw new IllegalArgumentException("Timer must be 1 to 240 minutes");
        cancel(); deadline = SystemClock.elapsedRealtime() + minutes * 60000L;
        tick();
    }
    private static void tick() {
        if (!active()) return;
        long remaining = remainingMillis();
        if (remaining > 0) {
            // Recheck the monotonic deadline after sleep instead of accumulating uptime delays.
            handler.postDelayed(expiry, Math.min(remaining, 1000L));
            return;
        }
        cancel();
        Object current = player.get();
        if (current != null) {
            try { pause(current); }
            catch (IllegalStateException ignored) { /* Player released while the timer expired. */ }
        }
    }
    public static String status() {
        if (!active()) return "Off";
        long seconds = (remainingMillis() + 999L) / 1000L;
        return (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60) + " remaining";
    }
}
