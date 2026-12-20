package local.rumbletv;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Build;
import android.view.View;

/** Uses the TV surface's existing ZOOM measurement branch; never stretches video. */
public final class VideoScaling {
    private VideoScaling() {}

    // Filled with a typed ResizeMode.ZOOM field read by the TV patch.
    public static Object zoomMode() { return null; }

    public static boolean shouldFill(int width, int height, boolean fit, boolean pip) {
        return fit && !pip && height > 0 && width > height;
    }

    private static boolean inPictureInPicture(Context context) {
        if (Build.VERSION.SDK_INT < 26) return false;
        for (int depth = 0; context != null && depth < 16; depth++) {
            if (context instanceof Activity) return ((Activity) context).isInPictureInPictureMode();
            if (!(context instanceof ContextWrapper)) break;
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == context) break;
            context = base;
        }
        return false;
    }

    public static Object resizeMode(View view, int width, int height, Object current) {
        if (!RuntimeSettings.fillScreenEnabled()) return current;
        boolean fit = current instanceof Enum && "FIT".equals(((Enum<?>) current).name());
        if (!shouldFill(width, height, fit, inPictureInPicture(view.getContext()))) return current;
        Object zoom = zoomMode();
        return zoom != null ? zoom : current;
    }
}
