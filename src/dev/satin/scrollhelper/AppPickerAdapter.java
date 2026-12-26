package dev.satin.scrollhelper;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckedTextView;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

final class AppPickerAdapter extends ArrayAdapter<Map.Entry<String, String>> {
    private static final int ICON_DP = 36;
    private static final int GAP_DP = 14;

    private final Activity activity;
    private final ExecutorService worker;
    private final Map<String, Drawable> icons = new HashMap<>();
    private final Set<String> requested = new HashSet<>();

    AppPickerAdapter(Activity activity, List<Map.Entry<String, String>> apps, ExecutorService worker) {
        super(activity, android.R.layout.simple_list_item_multiple_choice, apps);
        this.activity = activity;
        this.worker = worker;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        CheckedTextView row = (CheckedTextView) super.getView(position, convertView, parent);
        Map.Entry<String, String> app = getItem(position);
        row.setText(app.getValue());
        row.setCompoundDrawablePadding(dp(GAP_DP));
        Drawable icon = icons.get(app.getKey());
        if (icon == null) {
            icon = new ColorDrawable(0);
            requestIcon(app.getKey());
        }
        icon.setBounds(0, 0, dp(ICON_DP), dp(ICON_DP));
        row.setCompoundDrawablesRelative(icon, null, null, null);
        return row;
    }

    private void requestIcon(final String pkg) {
        if (worker.isShutdown() || !requested.add(pkg)) return;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                final Drawable icon = loadIcon(pkg);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        icons.put(pkg, icon);
                        notifyDataSetChanged();
                    }
                });
            }
        });
    }

    private Drawable loadIcon(String pkg) {
        PackageManager pm = activity.getPackageManager();
        try {
            return pm.getApplicationIcon(pkg);
        } catch (PackageManager.NameNotFoundException e) {
            return pm.getDefaultActivityIcon();
        }
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, activity.getResources().getDisplayMetrics()));
    }
}
