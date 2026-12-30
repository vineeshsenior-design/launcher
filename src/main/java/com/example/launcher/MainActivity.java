package com.example.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int MAX_FAVORITES = 6;

    private static class App {
        String id;
        String name;
    }

    private SharedPreferences prefs;
    private final List<App> apps = new ArrayList<>();
    private boolean onHome = true;
    private boolean showingHidden = false;
    private LinearLayout list;
    private String query = "";
    private GestureDetector gestures;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (onHome && a != null && a.getY() - b.getY() > 150) {
                    showDrawer(false);
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadApps();
        showHome();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        showHome();
    }

    @Override
    public void onBackPressed() {
        showHome();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        gestures.onTouchEvent(event);
        return super.dispatchTouchEvent(event);
    }

    private void loadApps() {
        apps.clear();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo info : getPackageManager().queryIntentActivities(main, 0)) {
            if (info.activityInfo.packageName.equals(getPackageName())) continue;
            App app = new App();
            app.id = new ComponentName(info.activityInfo.packageName,
                    info.activityInfo.name).flattenToString();
            app.name = prefs.getString("name:" + app.id,
                    info.loadLabel(getPackageManager()).toString());
            apps.add(app);
        }
        Collections.sort(apps, (x, y) -> x.name.compareToIgnoreCase(y.name));
    }

    private Set<String> saved(String key) {
        return new HashSet<>(prefs.getStringSet(key, new HashSet<String>()));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, dp(12), 0, dp(12));
        return view;
    }

    private LinearLayout page() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);
        page.setPadding(dp(32), dp(48), dp(32), dp(24));
        page.setFitsSystemWindows(true);
        return page;
    }

    private void showHome() {
        onHome = true;
        LinearLayout home = page();

        TextClock time = new TextClock(this);
        time.setTextSize(56);
        time.setTextColor(Color.WHITE);
        home.addView(time);

        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE, d MMMM");
        date.setFormat24Hour("EEEE, d MMMM");
        date.setTextSize(16);
        date.setTextColor(Color.GRAY);
        home.addView(date);

        LinearLayout favorites = new LinearLayout(this);
        favorites.setOrientation(LinearLayout.VERTICAL);
        favorites.setGravity(Gravity.CENTER_VERTICAL);
        Set<String> chosen = saved("favorites");
        int shown = 0;
        for (App app : apps) {
            if (chosen.contains(app.id)) {
                favorites.addView(row(app, 26));
                shown++;
            }
        }
        if (shown == 0) {
            favorites.addView(text("എല്ലാ ആപ്പുകളും തുറന്ന്, ഒരു ആപ്പിൽ അമർത്തിപ്പിടിച്ച് ഇവിടെ ചേർക്കൂ",
                    16, Color.GRAY));
        }
        home.addView(favorites, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView all = text("എല്ലാ ആപ്പുകളും", 14, Color.GRAY);
        all.setOnClickListener(v -> showDrawer(false));
        home.addView(all);

        setContentView(home);
    }

    private void showDrawer(boolean hidden) {
        onHome = false;
        showingHidden = hidden;
        query = "";
        LinearLayout drawer = page();

        EditText search = new EditText(this);
        search.setHint(hidden ? "മറച്ച ആപ്പുകൾ" : "തിരയുക");
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.GRAY);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) {
                query = s.toString().trim().toLowerCase();
                fillList();
            }
        });
        drawer.addView(search);

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        drawer.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(drawer);
        fillList();
    }

    private void fillList() {
        list.removeAllViews();
        Set<String> hidden = saved("hidden");
        for (App app : apps) {
            if (hidden.contains(app.id) != showingHidden) continue;
            if (!app.name.toLowerCase().contains(query)) continue;
            list.addView(row(app, 22));
        }
        if (!showingHidden && query.isEmpty() && !hidden.isEmpty()) {
            TextView more = text("മറച്ച ആപ്പുകൾ", 14, Color.GRAY);
            more.setOnClickListener(v -> showDrawer(true));
            list.addView(more);
        }
    }

    private View row(App app, int size) {
        TextView view = text(app.name, size, Color.WHITE);
        view.setOnClickListener(v -> open(app));
        view.setOnLongClickListener(v -> {
            options(app);
            return true;
        });
        return view;
    }

    private void open(App app) {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName.unflattenFromString(app.id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "ആപ്പ് തുറക്കാനായില്ല", Toast.LENGTH_SHORT).show();
        }
    }

    private void options(App app) {
        boolean favorite = saved("favorites").contains(app.id);
        boolean hidden = saved("hidden").contains(app.id);
        String[] items = {
                favorite ? "ഹോമിൽ നിന്ന് മാറ്റുക" : "ഹോമിൽ ചേർക്കുക",
                "പേര് മാറ്റുക",
                hidden ? "വീണ്ടും കാണിക്കുക" : "മറയ്ക്കുക"
        };
        new AlertDialog.Builder(this)
                .setTitle(app.name)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        toggle("favorites", app.id, MAX_FAVORITES);
                        showHome();
                    } else if (which == 1) {
                        rename(app);
                    } else {
                        toggle("hidden", app.id, Integer.MAX_VALUE);
                        showHome();
                    }
                })
                .show();
    }

    private void toggle(String key, String id, int limit) {
        Set<String> set = saved(key);
        if (!set.remove(id)) {
            if (set.size() >= limit) {
                Toast.makeText(this, "പരമാവധി " + limit + " ആപ്പുകൾ", Toast.LENGTH_SHORT).show();
                return;
            }
            set.add(id);
        }
        prefs.edit().putStringSet(key, set).apply();
    }

    private void rename(App app) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(app.name);
        new AlertDialog.Builder(this)
                .setTitle("പുതിയ പേര്")
                .setView(input)
                .setPositiveButton("ശരി", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    SharedPreferences.Editor editor = prefs.edit();
                    if (name.isEmpty()) editor.remove("name:" + app.id);
                    else editor.putString("name:" + app.id, name);
                    editor.apply();
                    loadApps();
                    showHome();
                })
                .setNegativeButton("വേണ്ട", null)
                .show();
    }
}
