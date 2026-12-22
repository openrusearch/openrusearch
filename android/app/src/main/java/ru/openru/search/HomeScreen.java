package ru.openru.search;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/** The start page of the desktop browser (start.html), rebuilt with Android views. */
final class HomeScreen {
    private static final int PAPER = Color.parseColor("#232323");
    private static final int CARD = Color.parseColor("#2E2E2E");
    private static final int CHIP = Color.parseColor("#4A4A4A");
    private static final int ACCENT = Color.parseColor("#6FB1FF");
    private static final int SOFT = Color.parseColor("#B8B8B8");
    private static final String AI_URL = "https://www.google.com/search?udm=50&q=";

    private static final String[][] SERVICES = {
            {"DeepSeek", "нейросеть", "https://chat.deepseek.com"},
            {"Claude", "нейросеть", "https://claude.ai"},
            {"Arena AI", "сравнение моделей", "https://lmarena.ai"},
            {"ChatGPT", "нейросеть", "https://chatgpt.com"},
    };

    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final ScrollView scroll;
    private final LinearLayout content;
    private EditText query;
    private String region = "Все";
    private boolean wiki;

    HomeScreen(MainActivity activity) {
        this.activity = activity;
        prefs = activity.getSharedPreferences("home", Context.MODE_PRIVATE);
        scroll = new ScrollView(activity);
        scroll.setBackgroundColor(PAPER);
        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(20), dp(16), dp(32));
        scroll.addView(content);
    }

    View view() {
        return scroll;
    }

    void refresh() {
        String typed = query == null ? "" : query.getText().toString();
        content.removeAllViews();

        TextView title = text("Open Ru Search", 32, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        content.addView(title);
        TextView subtitle = text("Один запрос — в выбранный вами поисковик", 14, SOFT);
        subtitle.setGravity(Gravity.CENTER);
        add(subtitle, 4);

        LinearLayout modes = new LinearLayout(activity);
        modes.setGravity(Gravity.CENTER);
        modes.addView(chip("Поиск", !wiki, v -> setWiki(false)), spaced());
        modes.addView(chip("Википоиск", wiki, v -> setWiki(true)), spaced());
        add(modes, 14);

        query = field("Что будем искать?");
        query.setText(typed);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v, action, event) -> {
            search();
            return true;
        });
        add(query, 12);

        LinearLayout actions = new LinearLayout(activity);
        actions.addView(primary("Искать", v -> search()),
                new LinearLayout.LayoutParams(0, dp(46), 2));
        LinearLayout.LayoutParams ai = new LinearLayout.LayoutParams(0, dp(46), 1);
        ai.leftMargin = dp(8);
        actions.addView(primary("✦ AI", v -> askAi()), ai);
        add(actions, 8);

        buildPinned();
        buildEngines();
        buildServices();
        buildHistory();
    }

    private void setWiki(boolean value) {
        wiki = value;
        refresh();
    }

    // ---------- search ----------

    private String typed() {
        return query.getText().toString().trim();
    }

    private void search() {
        String text = typed();
        if (text.isEmpty()) {
            query.requestFocus();
            return;
        }
        remember(text);
        if (wiki) {
            activity.hideKeyboard();
            searchWikipedia(text);
        } else if (text.matches("(?iu)^(https?://)?[a-zа-я0-9-]+(\\.[a-zа-я0-9-]+)+(/\\S*)?$")) {
            open(text.startsWith("http") ? text : "https://" + text);
        } else {
            open(activity.searchUrl(text));
        }
    }

    private void askAi() {
        String text = typed();
        if (text.isEmpty()) {
            query.requestFocus();
            return;
        }
        remember(text);
        open(AI_URL + Uri.encode(text));
    }

    private void open(String url) {
        query.setText("");
        activity.open(url);
    }

    private void searchWikipedia(String text) {
        activity.toast("Ищу в Википедии…");
        new Thread(() -> {
            List<String> titles = new ArrayList<>();
            boolean failed = false;
            try {
                URL url = new URL("https://ru.wikipedia.org/w/api.php?action=query&list=search"
                        + "&format=json&srlimit=8&srsearch=" + Uri.encode(text));
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestProperty("User-Agent",
                        "OpenRuSearch/1.0 (https://github.com/openrusearch/openrusearch)");
                try (InputStream in = connection.getInputStream();
                     Scanner scanner = new Scanner(in, StandardCharsets.UTF_8.name())) {
                    JSONArray found = new JSONObject(scanner.useDelimiter("\\A").next())
                            .getJSONObject("query").getJSONArray("search");
                    for (int i = 0; i < found.length(); i++) {
                        titles.add(found.getJSONObject(i).getString("title"));
                    }
                }
            } catch (Exception e) {
                failed = true;
            }
            boolean error = failed;
            activity.runOnUiThread(() -> showWikipedia(titles, error));
        }).start();
    }

    private void showWikipedia(List<String> titles, boolean error) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity)
                .setTitle("Википедия")
                .setNegativeButton("Закрыть", null);
        if (error) dialog.setMessage("Не получилось связаться с Википедией");
        else if (titles.isEmpty()) dialog.setMessage("Ничего не найдено");
        else {
            dialog.setItems(titles.toArray(new String[0]), (d, i) -> open(
                    "https://ru.wikipedia.org/wiki/" + Uri.encode(titles.get(i).replace(' ', '_'))));
        }
        dialog.show();
    }

    // ---------- pinned sites ----------

    private JSONArray pinned() {
        try {
            return new JSONArray(prefs.getString("pinned",
                    "[\"youtube.com\",\"tiktok.com\",\"web.telegram.org\",\"bing.com\"]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void buildPinned() {
        LinearLayout row = new LinearLayout(activity);
        JSONArray sites = pinned();
        for (int i = 0; i < sites.length(); i++) {
            int index = i;
            String site = sites.optString(i);
            TextView chip = chip(site, false, v -> open("https://" + site));
            chip.setOnLongClickListener(v -> {
                new AlertDialog.Builder(activity)
                        .setMessage("Открепить " + site + "?")
                        .setPositiveButton("Открепить", (d, w) -> {
                            JSONArray updated = pinned();
                            updated.remove(index);
                            prefs.edit().putString("pinned", updated.toString()).apply();
                            refresh();
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
                return true;
            });
            row.addView(chip, spaced());
        }
        row.addView(chip("+", false, v -> addPinned()), spaced());
        add(scrolling(row), 14);
    }

    private void addPinned() {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setHint("сайт, например bing.com");
        new AlertDialog.Builder(activity)
                .setTitle("Закрепить сайт")
                .setView(input)
                .setPositiveButton("Добавить", (d, w) -> {
                    String site = input.getText().toString().trim()
                            .replaceFirst("(?i)^https?://", "");
                    if (site.isEmpty()) return;
                    prefs.edit().putString("pinned", pinned().put(site).toString()).apply();
                    refresh();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ---------- engines ----------

    private void buildEngines() {
        heading("Выберите поисковик");
        List<MainActivity.Engine> engines = activity.engines();
        Set<String> regions = new LinkedHashSet<>();
        regions.add("Все");
        for (MainActivity.Engine engine : engines) regions.add(engine.region);

        LinearLayout filter = new LinearLayout(activity);
        for (String name : regions) {
            filter.addView(chip(name, name.equals(region), v -> {
                region = name;
                refresh();
            }), spaced());
        }
        add(scrolling(filter), 8);

        GridLayout grid = grid();
        for (int i = 0; i < engines.size(); i++) {
            int index = i;
            MainActivity.Engine engine = engines.get(i);
            if (!region.equals("Все") && !region.equals(engine.region)) continue;
            addCard(grid, engine.name, engine.region, engine == activity.engine(), v -> {
                activity.chooseEngine(index);
                refresh();
            });
        }
        add(grid, 8);
        add(primary("Открыть поиск", v -> {
            if (!typed().isEmpty()) search();
            else if (activity.engine() != null) {
                Uri uri = Uri.parse(activity.searchUrl(""));
                open(uri.getScheme() + "://" + uri.getHost());
            }
        }), 8);
    }

    private void buildServices() {
        heading("Разное");
        GridLayout grid = grid();
        for (String[] service : SERVICES) {
            addCard(grid, service[0], service[1], false, v -> open(service[2]));
        }
        add(grid, 8);
    }

    // ---------- history of queries ----------

    private JSONArray history() {
        try {
            return new JSONArray(prefs.getString("queries", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void remember(String text) {
        JSONArray old = history();
        JSONArray updated = new JSONArray().put(text);
        for (int i = 0; i < old.length() && updated.length() < 100; i++) {
            if (!text.equals(old.optString(i))) updated.put(old.optString(i));
        }
        prefs.edit().putString("queries", updated.toString()).apply();
    }

    private void buildHistory() {
        JSONArray queries = history();
        if (queries.length() == 0) return;
        heading("История поиска");
        for (int i = 0; i < Math.min(9, queries.length()); i++) {
            String item = queries.optString(i);
            TextView row = text(item, 15, Color.WHITE);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setBackground(shape(CARD, 10));
            row.setOnClickListener(v -> {
                query.setText(item);
                search();
            });
            add(row, 6);
        }
        add(chip("Очистить историю", false, v -> {
            prefs.edit().remove("queries").apply();
            refresh();
        }), 10);
    }

    // ---------- views ----------

    private int dp(int value) {
        return activity.dp(value);
    }

    private void add(View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        content.addView(view, params);
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.setMargins(dp(3), 0, dp(3), 0);
        return params;
    }

    private void heading(String value) {
        TextView view = text(value, 18, Color.WHITE);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        add(view, 24);
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private EditText field(String hint) {
        EditText field = new EditText(activity);
        field.setSingleLine(true);
        field.setHint(hint);
        field.setTextSize(17);
        field.setTextColor(Color.WHITE);
        field.setHintTextColor(SOFT);
        field.setPadding(dp(18), dp(14), dp(18), dp(14));
        field.setBackground(shape(CHIP, 16));
        return field;
    }

    private TextView chip(String label, boolean active, View.OnClickListener action) {
        TextView view = text(label, 14, active ? PAPER : Color.WHITE);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(14), dp(9), dp(14), dp(9));
        view.setBackground(shape(active ? ACCENT : CHIP, 20));
        view.setOnClickListener(action);
        return view;
    }

    private TextView primary(String label, View.OnClickListener action) {
        TextView view = chip(label, true, action);
        view.setTextSize(16);
        view.setMinHeight(dp(46));
        return view;
    }

    private HorizontalScrollView scrolling(View row) {
        HorizontalScrollView view = new HorizontalScrollView(activity);
        view.setHorizontalScrollBarEnabled(false);
        view.addView(row);
        return view;
    }

    private GridLayout grid() {
        GridLayout grid = new GridLayout(activity);
        grid.setColumnCount(2);
        return grid;
    }

    private void addCard(GridLayout grid, String name, String note, boolean active,
                         View.OnClickListener action) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable background = shape(CARD, 12);
        if (active) background.setStroke(dp(2), ACCENT);
        card.setBackground(background);
        card.addView(text(name, 15, Color.WHITE));
        card.addView(text(note, 11, SOFT));
        card.setOnClickListener(action);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        params.width = 0;
        params.setMargins(dp(3), dp(3), dp(3), dp(3));
        grid.addView(card, params);
    }
}
