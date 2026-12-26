package dev.satin.scrollhelper;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CheckedTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

final class AppPickerAdapter extends BaseAdapter {
    private static final int ICON_DP = 36;
    private static final int GAP_DP = 14;
    private static final int ROW_DP = 52;
    private static final float LIST_SCREEN_SHARE = 0.55f;

    private final Activity activity;
    private final ExecutorService iconLoader;
    private final List<Map.Entry<String, String>> apps;
    private final List<Map.Entry<String, String>> visible;
    private final Set<String> selected;
    private final Set<String> locked;
    private final String lockedNote;
    private final Map<String, Drawable> icons = new HashMap<>();
    private final Set<String> requested = new HashSet<>();

    AppPickerAdapter(Activity activity, List<Map.Entry<String, String>> apps, Set<String> selected,
            Set<String> locked, String lockedNote, ExecutorService iconLoader) {
        this.activity = activity;
        this.apps = apps;
        this.visible = new ArrayList<>(apps);
        this.selected = selected;
        this.locked = locked;
        this.lockedNote = lockedNote;
        this.iconLoader = iconLoader;
    }

    void show(AlertDialog.Builder builder, String searchHint) {
        EditText search = new EditText(activity);
        search.setHint(searchHint);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filter(s.toString());
            }
        });

        ListView list = new ListView(activity);
        list.setDivider(null);
        list.setAdapter(this);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String pkg = getItem(position).getKey();
                if (!selected.remove(pkg)) selected.add(pkg);
                notifyDataSetChanged();
            }
        });

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.setMargins(dp(20), dp(8), dp(20), dp(8));
        content.addView(search, searchLp);
        int listHeight = Math.round(activity.getResources().getDisplayMetrics().heightPixels * LIST_SCREEN_SHARE);
        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, listHeight, 1f));

        AlertDialog dialog = builder.setView(content).create();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();
    }

    private void filter(String query) {
        String wanted = searchable(query.trim());
        visible.clear();
        for (Map.Entry<String, String> app : apps) {
            if (searchable(app.getValue()).contains(wanted) || searchable(app.getKey()).contains(wanted)) visible.add(app);
        }
        notifyDataSetChanged();
    }

    private static String searchable(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    @Override
    public int getCount() {
        return visible.size();
    }

    @Override
    public Map.Entry<String, String> getItem(int position) {
        return visible.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public boolean areAllItemsEnabled() {
        return false;
    }

    @Override
    public boolean isEnabled(int position) {
        return !locked.contains(getItem(position).getKey());
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        CheckedTextView row = (CheckedTextView) (convertView != null ? convertView
                : activity.getLayoutInflater().inflate(
                        android.R.layout.simple_list_item_multiple_choice, parent, false));
        Map.Entry<String, String> app = getItem(position);
        boolean isLocked = locked.contains(app.getKey());
        row.setText(isLocked ? app.getValue() + "\n" + lockedNote : app.getValue());
        row.setEnabled(!isLocked);
        row.setMinHeight(dp(ROW_DP));
        row.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
        row.setAlpha(isLocked ? 0.5f : 1f);
        row.setChecked(selected.contains(app.getKey()));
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
        if (iconLoader.isShutdown() || !requested.add(pkg)) return;
        iconLoader.execute(new Runnable() {
            @Override
            public void run() {
                final Drawable icon = loadIcon(pkg);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isDestroyed()) return;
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
