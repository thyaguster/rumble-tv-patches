package local.rumbletv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RelativeLayout;

public final class TvSettingsEntry {
    private static final String TAG = "local.rumbletv.settings.entry";
    private TvSettingsEntry() {}
    public static void showSidebar(Object activity) {} // Filled by TV settings patch.
    public static Activity owner(Object fragment) { return null; } // Typed Fragment.getActivity bridge.
    public static void attach(View root, Object fragment) {
        if (!(root instanceof RelativeLayout) || root.findViewWithTag(TAG) != null) return;
        Activity owner=owner(fragment);
        if (owner==null) return;
        Context context=root.getContext();
        int gridId=context.getResources().getIdentifier("browse_headers", "id", context.getPackageName());
        View grid=root.findViewById(gridId);
        if (grid==null || !(grid.getLayoutParams() instanceof RelativeLayout.LayoutParams)) return;
        float unit=context.getResources().getDisplayMetrics().density;
        Button button=new Button(context); button.setId(View.generateViewId()); button.setTag(TAG);
        button.setText("TV patch settings"); TvPatchSettingsActivity.styleButton(button); button.setTextSize(16);
        RelativeLayout.LayoutParams entry=new RelativeLayout.LayoutParams(-1, Math.round(56*unit));
        entry.addRule(RelativeLayout.ALIGN_PARENT_TOP); entry.setMargins(Math.round(8*unit),Math.round(8*unit),Math.round(8*unit),0);
        ((RelativeLayout) root).addView(button,0,entry);
        RelativeLayout.LayoutParams below=(RelativeLayout.LayoutParams) grid.getLayoutParams();
        below.addRule(RelativeLayout.BELOW,button.getId()); grid.setLayoutParams(below);
        button.setNextFocusDownId(gridId); grid.setNextFocusUpId(button.getId());
        button.setOnClickListener(v -> {
            Intent intent=new Intent(context,TvPatchSettingsActivity.class);
            owner.startActivity(intent);
        });
        button.setOnKeyListener((v,key,event) -> {
            if (key==KeyEvent.KEYCODE_DPAD_LEFT && event.getAction()==KeyEvent.ACTION_DOWN) {
                showSidebar(owner); return true;
            }
            return false;
        });
    }
    public static void focus(View root) {
        if (root==null) return;
        View entry=root.findViewWithTag(TAG); if (entry!=null) entry.post(() -> entry.requestFocus());
    }
    public static boolean headerKey(Object source, KeyEvent event) {
        if (!(source instanceof ViewGroup) || event==null || event.getKeyCode()!=KeyEvent.KEYCODE_DPAD_UP
                || event.getAction()!=KeyEvent.ACTION_DOWN) return false;
        ViewGroup grid=(ViewGroup) source;
        View entry=grid.getRootView().findViewWithTag(TAG);
        if (entry!=null && grid.getChildCount()>0 && grid.getChildAt(0).hasFocus()) return entry.requestFocus();
        return false;
    }
}
