package local.rumbletv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.EditText;
import android.text.InputFilter;
import android.text.InputType;
import android.os.Handler;

/** Framework-only Activity: all controls work with D-pad and OK/Back. */
public final class TvPatchSettingsActivity extends Activity {
    private LinearLayout options;
    private Button timer;
    private final Handler refreshHandler = new Handler(android.os.Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (timer != null) timer.setText("Sleep timer: " + SleepTimer.status());
            refreshHandler.postDelayed(this, 1000);
        }
    };
    @Override public void onResume() { super.onResume(); if (RuntimeSettings.sleepAvailable()) refreshHandler.post(refresh); }
    @Override public void onPause() { refreshHandler.removeCallbacks(refresh); super.onPause(); }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    public static void styleButton(Button button) {
        StateListDrawable background = new StateListDrawable();
        GradientDrawable focused = new GradientDrawable(); focused.setColor(0xff84c840); focused.setCornerRadius(10);
        GradientDrawable idle = new GradientDrawable(); idle.setColor(0xff183344); idle.setCornerRadius(10);
        background.addState(new int[]{android.R.attr.state_focused}, focused);
        background.addState(new int[]{android.R.attr.state_pressed}, focused);
        background.addState(new int[]{}, idle);
        button.setBackground(background);
        button.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_focused}, {}},
                new int[]{Color.BLACK, Color.WHITE}));
        button.setAllCaps(false); button.setTextSize(18); button.setFocusable(true);
    }
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this); view.setText(value); view.setTextSize(size); view.setTextColor(color);
        return view;
    }
    private Button button(String label) {
        Button button = new Button(this); styleButton(button); button.setText(label);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START); button.setPadding(dp(20), 0, dp(20), 0);
        button.setMinHeight(dp(60));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(64));
        params.bottomMargin = dp(12); options.addView(button, params);
        return button;
    }
    private String onOff(boolean enabled) { return enabled ? "On" : "Off"; }
    private String quality() { int value = RuntimeSettings.qualityHeight(); return value == 0 ? "Auto" : value + "p"; }
    @Override public void onBackPressed() { finish(); }
    private static final class BackApi33 {
        static void install(Activity activity) {
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, activity::finish);
        }
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); RuntimeSettings.initialize(this);
        if (android.os.Build.VERSION.SDK_INT >= 33) BackApi33.install(this);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(40), dp(24), dp(40), dp(24)); root.setBackgroundColor(0xff071520);
        TextView title = text("TV patch settings", 28, Color.WHITE); title.setTypeface(null, Typeface.BOLD);
        root.addView(title);
        TextView subtitle = text("Options for this device. Starting quality applies to the next video.", 16, 0xffc7d4df);
        subtitle.setPadding(0, dp(8), 0, dp(18)); root.addView(subtitle);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(false);
        options = new LinearLayout(this); options.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(options); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (RuntimeSettings.qualityAvailable()) {
            Button quality = button("Starting quality: " + quality());
            quality.setOnClickListener(v -> choose("Starting quality", RuntimeSettings.QUALITIES,
                    new String[]{"Auto", "360p", "480p", "720p", "1080p", "1440p", "2160p"},
                    RuntimeSettings.qualityHeight(), RuntimeSettings.QUALITY, quality, "Starting quality: "));
        }
        if (RuntimeSettings.skipAvailable()) {
            Button skip = button("Remote skip interval: " + RuntimeSettings.skipSeconds() + " seconds");
            skip.setOnClickListener(v -> choose("Remote skip interval", RuntimeSettings.SKIPS,
                    new String[]{"5 seconds", "10 seconds", "15 seconds", "30 seconds", "60 seconds"},
                    RuntimeSettings.skipSeconds(), RuntimeSettings.SKIP, skip, "Remote skip interval: "));
        }
        if (RuntimeSettings.fillAvailable()) {
            Button fill = button("Fill screen (crop edges): " + onOff(RuntimeSettings.fillScreenEnabled()));
            fill.setOnClickListener(v -> {
                RuntimeSettings.setBoolean(RuntimeSettings.FILL, !RuntimeSettings.fillScreenEnabled());
                fill.setText("Fill screen (crop edges): " + onOff(RuntimeSettings.fillScreenEnabled()));
            });
        }
        if (RuntimeSettings.relatedAvailable()) {
            Button related = button("Hide related-video row: " + onOff(RuntimeSettings.hideRelatedEnabled()));
            related.setOnClickListener(v -> {
                RuntimeSettings.setBoolean(RuntimeSettings.RELATED, !RuntimeSettings.hideRelatedEnabled());
                related.setText("Hide related-video row: " + onOff(RuntimeSettings.hideRelatedEnabled()));
            });
        }
        if (RuntimeSettings.sleepAvailable()) {
            timer = button("Sleep timer: " + SleepTimer.status());
            timer.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Sleep timer")
                    .setItems(new String[]{"Off / cancel timer", "1 minute", "5 minutes", "10 minutes", "15 minutes", "30 minutes", "45 minutes", "60 minutes", "90 minutes", "120 minutes"},
                    (dialog, index) -> {
                        if (index == 0) SleepTimer.cancel();
                        else SleepTimer.start(new int[]{0,1,5,10,15,30,45,60,90,120}[index]);
                        timer.setText("Sleep timer: " + SleepTimer.status());
                    }).show());
        }
        if (RuntimeSettings.streamAvailable()) {
            editRules("Hidden channels", StreamFilters.CHANNELS,
                    "Exact channel display names, separated by commas or new lines.");
            editRules("Hidden categories", StreamFilters.CATEGORIES,
                    "Exact category names, separated by commas or new lines.");
            editRules("Hidden title/tag keywords", StreamFilters.WORDS,
                    "Literal words or phrases in titles/tags, separated by commas or new lines. Matching ignores case.");
            options.addView(text("Filters apply when lists reload. Clear a list to stop using it.", 16, 0xffc7d4df));
        }
        if (options.getChildCount() == 0) {
            options.addView(text("No playback controls are included in this build. Include the quality, remote skip, Fill screen or related-row patch to configure it here.", 18, Color.WHITE));
        } else {
            Button reset = button("Restore patch defaults");
            reset.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Restore patch defaults?")
                    .setMessage("Reset patch preferences, clear filter rules and cancel the sleep timer? Native settings and saved playback speed are preserved.")
                    .setNegativeButton("Cancel", null).setPositiveButton("Restore", (dialog, which) -> {
                        RuntimeSettings.reset(); SleepTimer.cancel(); recreate();
                    }).show());
        }
        Button done = button("Back to Rumble"); done.setOnClickListener(v -> finish());
        setContentView(root);
        root.post(() -> {
            for (int i=0; i<options.getChildCount(); i++) {
                View child=options.getChildAt(i); if (child.isFocusable()) { child.requestFocus(); break; }
            }
        });
    }
    private void editRules(String title, String key, String help) {
        Button rule = button(title + ": " + (RuntimeSettings.text(key).trim().isEmpty() ? "None" : "Configured"));
        rule.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            input.setMinLines(2); input.setMaxLines(5);
            input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4000)});
            input.setText(RuntimeSettings.text(key));
            new AlertDialog.Builder(this).setTitle(title).setMessage(help).setView(input)
                    .setNegativeButton("Cancel", null).setNeutralButton("Clear", (dialog, which) -> {
                        RuntimeSettings.setText(key, ""); rule.setText(title + ": None");
                    }).setPositiveButton("Save", (dialog, which) -> {
                        String value = input.getText().toString().trim(); RuntimeSettings.setText(key, value);
                        rule.setText(title + ": " + (value.isEmpty() ? "None" : "Configured"));
                    }).show();
        });
    }
    private void choose(String title, int[] values, String[] labels, int current, String key, Button button, String prefix) {
        int selected = 0;
        for (int i = 0; i < values.length; i++) if (values[i] == current) selected = i;
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title)
                .setSingleChoiceItems(labels, selected, (choice, index) -> {
                    RuntimeSettings.setInt(key, values[index]); button.setText(prefix + labels[index]); choice.dismiss();
                }).setNegativeButton("Cancel", null).create();
        dialog.show();
        final int currentIndex = selected;
        dialog.getListView().post(() -> {
            dialog.getListView().requestFocus(); dialog.getListView().setSelection(currentIndex);
        });
    }
}
