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
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/**
 * Native start screen in the designer style:
 * blue header, logo, search bar, engine chips, AI chips.
 * Pure Android views — no extra resources, Gradle build stays green.
 */
final class HomeScreen {

    private static final int BG = Color.parseColor("#0E1013");
    private static final int HEADER = Color.parseColor("#1565C0");
    private static final int HEADER_DARK = Color.parseColor("#0D47A1");
    private static final int SURFACE = Color.parseColor("#1B1F26");
    private static final int CHIP_BG = Color.parseColor("#252A33");
    private static final int CHIP_BORDER = Color.parseColor("#2F3640");
    private static final int TEXT = Color.parseColor("#E8EBF0");
    private static final int MUTED = Color.parseColor("#8A93A3");
    private static final int ACCENT = Color.parseColor("#5B8CFF");
    private static final int SEARCH_BTN = Color.parseColor("#1E88E5");

    private static final String[][] AI_SERVICES = {
            {"ChatGPT", "https://chatgpt.com/?q=${q}"},
            {"Google AI", "https://www.google.com/search?udm=50&q=${q}"},
            {"Claude", "https://claude.ai/new?q=${q}"},
            {"Gemini", "https://gemini.google.com/app"},
            {"Copilot", "https://copilot.microsoft.com/?q=${q}"},
            {"Grok", "https://grok.com/?q=${q}"},
            {"DeepSeek", "https://chat.deepseek.com/"},
            {"Le Chat", "https://chat.mistral.ai/chat?q=${q}"},
            {"Алиса", "https://alice.yandex.ru/"},
            {"GigaChat", "https://giga.chat/"},
    };

    private static final String[][] BRAND_COLORS = {
            {"Google", "#4285F4"},
            {"Bing", "#00809D"},
            {"Яндекс", "#FC3F1D"},
            {"Yandex", "#FC3F1D"},
            {"DuckDuckGo", "#DE5833"},
            {"Brave", "#FB542B"},
            {"Startpage", "#1B6EF3"},
            {"Mojeek", "#7BBE31"},
            {"Ecosia", "#36A874"},
            {"Kagi", "#FFB000"},
            {"Yahoo", "#5F01D1"},
            {"Mail.ru", "#005FF9"},
            {"Rambler", "#315EFB"},
            {"Gogo", "#FF6B00"},
            {"Qwant", "#5C6BC0"},
            {"Swisscows", "#E31C23"},
            {"Baidu", "#2932E1"},
            {"Naver", "#03C75A"},
            {"Sogou", "#FB6022"},
            {"Coc Coc", "#FFCC00"},
            {"ChatGPT", "#10A37F"},
            {"Claude", "#D97757"},
            {"Gemini", "#8E75B2"},
            {"Copilot", "#00A4EF"},
            {"Grok", "#1DA1F2"},
            {"DeepSeek", "#4D6BFE"},
            {"Le Chat", "#FF7000"},
            {"Алиса", "#FC3F1D"},
            {"GigaChat", "#00B956"},
            {"Google AI", "#4285F4"},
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
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(BG);
        scroll.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    View view() {
        return scroll;
    }

    void refresh() {
        String typed = query == null ? "" : query.getText().toString();
        content.removeAllViews();

        // ===== HEADER =====
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(dp(20), dp(28), dp(20), dp(22));
        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{HEADER, HEADER_DARK});
        header.setBackground(headerBg);

        LinearLayout logoRow = new LinearLayout(activity);
        logoRow.setOrientation(LinearLayout.HORIZONTAL);
        logoRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView logoQ = text("Q", 20, Color.WHITE);
        logoQ.setTypeface(Typeface.DEFAULT_BOLD);
        logoQ.setGravity(Gravity.CENTER);
        GradientDrawable qBg = shape(Color.parseColor("#2196F3"), 20);
        logoQ.setBackground(qBg);
        logoQ.setPadding(dp(10), dp(5), dp(10), dp(5));
        logoRow.addView(logoQ);

        TextView brand = text("  Open ru Search", 21, Color.WHITE);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        logoRow.addView(brand);
        header.addView(logoRow);

        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(0, dp(18), 0, 0);

        query = new EditText(activity);
        query.setSingleLine(true);
        query.setHint("Введите запрос для поиска…");
        query.setTextSize(15);
        query.setTextColor(TEXT);
        query.setHintTextColor(MUTED);
        query.setText(typed);
        query.setPadding(dp(16), dp(12), dp(12), dp(12));
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v, action, event) -> {
            search();
            return true;
        });
        GradientDrawable searchBg = shape(SURFACE, 14);
        searchBg.setStroke(dp(1), CHIP_BORDER);
        query.setBackground(searchBg);

        LinearLayout.LayoutParams queryLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        searchRow.addView(query, queryLp);

        TextView findBtn = text("Найти", 15, Color.WHITE);
        findBtn.setTypeface(Typeface.DEFAULT_BOLD);
        findBtn.setGravity(Gravity.CENTER);
        findBtn.setPadding(dp(18), dp(12), dp(18), dp(12));
        findBtn.setBackground(shape(SEARCH_BTN, 14));
        findBtn.setOnClickListener(v -> search());
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        btnLp.leftMargin = dp(8);
        searchRow.addView(findBtn, btnLp);

        header.addView(searchRow);
        content.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(28));

        LinearLayout modes = new LinearLayout(activity);
        modes.setGravity(Gravity.CENTER);
        modes.addView(modeChip("Поиск", !wiki, v -> setWiki(false)), spaced());
        modes.addView(modeChip("Википоиск", wiki, v -> setWiki(true)), spaced());
        body.addView(modes);
        spacer(body, 14);

        buildRegions(body);
        spacer(body, 10);

        sectionTitle(body, "В ПОИСКОВИКАХ");
        buildEngineChips(body);
        spacer(body, 18);

        sectionTitle(body, "ИСКАТЬ В ИИ");
        buildAiChips(body);
        spacer(body, 18);

        sectionTitle(body, "ЗАКРЕПЛЁННЫЕ");
        buildPinned(body);
        spacer(body, 18);

        buildHistory(body);

        TextView note = text(
                "Введите запрос сверху. Нажмите чип — запрос уйдёт в выбранный сервис.",
                12, MUTED);
        note.setPadding(dp(4), dp(12), dp(4), 0);
        body.addView(note);

        content.addView(body);
    }

    private void setWiki(boolean value) {
        wiki = value;
        refresh();
    }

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

    private void searchWith(MainActivity.Engine engine) {
        String text = typed();
        if (text.isEmpty()) {
            query.requestFocus();
            return;
        }
        remember(text);
        open(engine.template.replace("${q}", Uri.encode(text)));
    }

    private void searchAi(String template) {
        String text = typed();
        if (text.isEmpty()) {
            query.requestFocus();
            return;
        }
        remember(text);
        if (template.contains("${q}")) {
            open(template.replace("${q}", Uri.encode(text)));
        } else {
            open(template);
        }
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
                    org.json.JSONArray found = new org.json.JSONObject(scanner.useDelimiter("\\A").next())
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

    private void buildRegions(LinearLayout parent) {
        List<MainActivity.Engine> engines = activity.engines();
        Set<String> regions = new LinkedHashSet<>();
        regions.add("Все");
        for (MainActivity.Engine e : engines) {
            if (e.region != null && !e.region.isEmpty()) regions.add(e.region);
        }
        LinearLayout row = new LinearLayout(activity);
        for (String r : regions) {
            boolean active = r.equals(region);
            TextView chip = modeChip(r, active, v -> {
                region = r;
                refresh();
            });
            row.addView(chip, spaced());
        }
        parent.addView(scrolling(row));
    }

    private void buildEngineChips(LinearLayout parent) {
        List<MainActivity.Engine> engines = activity.engines();
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int count = 0;
        for (int i = 0; i < engines.size(); i++) {
            MainActivity.Engine engine = engines.get(i);
            if (!"Все".equals(region) && !region.equals(engine.region)) continue;
            final MainActivity.Engine eng = engine;
            final int index = i;
            View chip = makeBrandChip(engine.name, v -> {
                activity.chooseEngine(index);
                searchWith(eng);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(8), dp(8));
            row.addView(chip, lp);
            count++;
            if (count % 3 == 0) {
                parent.addView(row);
                row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
            }
        }
        if (row.getChildCount() > 0) parent.addView(row);
    }

    private void buildAiChips(LinearLayout parent) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int count = 0;
        for (String[] ai : AI_SERVICES) {
            final String template = ai[1];
            View chip = makeBrandChip(ai[0], v -> searchAi(template));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(8), dp(8));
            row.addView(chip, lp);
            count++;
            if (count % 3 == 0) {
                parent.addView(row);
                row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
            }
        }
        if (row.getChildCount() > 0) parent.addView(row);
    }

    private JSONArray pinned() {
        try {
            return new JSONArray(prefs.getString("pinned",
                    "[\"youtube.com\",\"tiktok.com\",\"web.telegram.org\",\"bing.com\"]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void buildPinned(LinearLayout parent) {
        LinearLayout row = new LinearLayout(activity);
        JSONArray sites = pinned();
        for (int i = 0; i < sites.length(); i++) {
            int index = i;
            String site = sites.optString(i);
            TextView chip = plainChip(site, v -> open("https://" + site));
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
        row.addView(plainChip("+", v -> addPinned()), spaced());
        parent.addView(scrolling(row));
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

    private void remember(String text) {
        try {
            JSONArray history = new JSONArray(prefs.getString("history", "[]"));
            JSONArray next = new JSONArray();
            next.put(text);
            for (int i = 0; i < history.length() && next.length() < 20; i++) {
                String item = history.optString(i);
                if (!item.equals(text)) next.put(item);
            }
            prefs.edit().putString("history", next.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    private void buildHistory(LinearLayout parent) {
        try {
            JSONArray history = new JSONArray(prefs.getString("history", "[]"));
            if (history.length() == 0) return;
            sectionTitle(parent, "ИСТОРИЯ");
            LinearLayout row = new LinearLayout(activity);
            for (int i = 0; i < Math.min(history.length(), 12); i++) {
                String item = history.optString(i);
                TextView chip = plainChip(item, v -> {
                    query.setText(item);
                    query.setSelection(item.length());
                    search();
                });
                row.addView(chip, spaced());
            }
            parent.addView(scrolling(row));
        } catch (JSONException ignored) {
        }
    }

    private void sectionTitle(LinearLayout parent, String title) {
        TextView t = text(title, 12, MUTED);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.06f);
        t.setPadding(dp(2), 0, 0, dp(8));
        parent.addView(t);
    }

    private void spacer(LinearLayout parent, int dpVal) {
        View v = new View(activity);
        parent.addView(v, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(dpVal)));
    }

    private View makeBrandChip(String name, View.OnClickListener action) {
        LinearLayout chip = new LinearLayout(activity);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(10), dp(8), dp(14), dp(8));

        GradientDrawable bg = shape(CHIP_BG, 20);
        bg.setStroke(dp(1), CHIP_BORDER);
        chip.setBackground(bg);
        chip.setOnClickListener(action);
        chip.setClickable(true);
        chip.setFocusable(true);

        int brand = brandColor(name);
        TextView letter = text(String.valueOf(Character.toUpperCase(name.charAt(0))), 12, Color.WHITE);
        letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setGravity(Gravity.CENTER);
        letter.setBackground(shape(brand, 11));
        letter.setMinWidth(dp(22));
        letter.setMinHeight(dp(22));
        letter.setPadding(dp(3), dp(1), dp(3), dp(1));
        chip.addView(letter);

        TextView label = text("  " + name, 13, TEXT);
        chip.addView(label);
        return chip;
    }

    private TextView modeChip(String label, boolean active, View.OnClickListener action) {
        TextView view = text(label, 13, active ? Color.WHITE : MUTED);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable bg = shape(active ? ACCENT : CHIP_BG, 18);
        if (!active) bg.setStroke(dp(1), CHIP_BORDER);
        view.setBackground(bg);
        view.setOnClickListener(action);
        return view;
    }

    private TextView plainChip(String label, View.OnClickListener action) {
        TextView view = text(label, 13, TEXT);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable bg = shape(CHIP_BG, 16);
        bg.setStroke(dp(1), CHIP_BORDER);
        view.setBackground(bg);
        view.setOnClickListener(action);
        return view;
    }

    private int brandColor(String name) {
        for (String[] pair : BRAND_COLORS) {
            if (name.toLowerCase().contains(pair[0].toLowerCase())
                    || pair[0].toLowerCase().contains(name.toLowerCase())) {
                return Color.parseColor(pair[1]);
            }
        }
        int hash = name.hashCode();
        float hue = (hash & 0xFF) / 255f * 360f;
        return Color.HSVToColor(new float[]{hue, 0.55f, 0.75f});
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

    private HorizontalScrollView scrolling(View row) {
        HorizontalScrollView view = new HorizontalScrollView(activity);
        view.setHorizontalScrollBarEnabled(false);
        view.addView(row);
        return view;
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        return lp;
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
