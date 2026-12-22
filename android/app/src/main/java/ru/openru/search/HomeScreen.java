package ru.openru.search;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Designer-style start screen:
 * blue header, brand logos, staggered animations, AI + engines chips.
 * Pure Android views — no extra libraries, APK build stays green.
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
            {"ChatGPT", "chatgpt.com", "https://chatgpt.com/?q=${q}"},
            {"Google AI", "google.com", "https://www.google.com/search?udm=50&q=${q}"},
            {"Claude", "claude.ai", "https://claude.ai/new?q=${q}"},
            {"Gemini", "gemini.google.com", "https://gemini.google.com/app"},
            {"Copilot", "copilot.microsoft.com", "https://copilot.microsoft.com/?q=${q}"},
            {"Grok", "grok.com", "https://grok.com/?q=${q}"},
            {"DeepSeek", "deepseek.com", "https://chat.deepseek.com/"},
            {"Le Chat", "mistral.ai", "https://chat.mistral.ai/chat?q=${q}"},
            {"Алиса", "alice.yandex.ru", "https://alice.yandex.ru/"},
            {"GigaChat", "giga.chat", "https://giga.chat/"},
    };

    private static final Map<String, String> DOMAINS = new HashMap<>();
    static {
        DOMAINS.put("Google", "google.com");
        DOMAINS.put("Bing", "bing.com");
        DOMAINS.put("DuckDuckGo", "duckduckgo.com");
        DOMAINS.put("Brave Search", "search.brave.com");
        DOMAINS.put("Startpage", "startpage.com");
        DOMAINS.put("Mojeek", "mojeek.com");
        DOMAINS.put("Kagi", "kagi.com");
        DOMAINS.put("Yahoo", "search.yahoo.com");
        DOMAINS.put("Яндекс", "yandex.ru");
        DOMAINS.put("Mail.ru", "mail.ru");
        DOMAINS.put("Rambler", "rambler.ru");
        DOMAINS.put("Gogo.ru", "gogo.ru");
        DOMAINS.put("Qwant", "qwant.com");
        DOMAINS.put("Ecosia", "ecosia.org");
        DOMAINS.put("Swisscows", "swisscows.com");
        DOMAINS.put("Baidu", "baidu.com");
        DOMAINS.put("Naver", "naver.com");
        DOMAINS.put("Sogou", "sogou.com");
        DOMAINS.put("Coc Coc", "coccoc.com");
        DOMAINS.put("Seznam", "seznam.cz");
    }

    private static final Map<String, Integer> BRAND = new HashMap<>();
    static {
        BRAND.put("Google", Color.parseColor("#4285F4"));
        BRAND.put("Bing", Color.parseColor("#00809D"));
        BRAND.put("Яндекс", Color.parseColor("#FC3F1D"));
        BRAND.put("DuckDuckGo", Color.parseColor("#DE5833"));
        BRAND.put("Brave Search", Color.parseColor("#FB542B"));
        BRAND.put("Startpage", Color.parseColor("#1B6EF3"));
        BRAND.put("Mojeek", Color.parseColor("#7BBE31"));
        BRAND.put("Ecosia", Color.parseColor("#36A874"));
        BRAND.put("Kagi", Color.parseColor("#FFB000"));
        BRAND.put("Yahoo", Color.parseColor("#5F01D1"));
        BRAND.put("Mail.ru", Color.parseColor("#005FF9"));
        BRAND.put("Rambler", Color.parseColor("#315EFB"));
        BRAND.put("Gogo.ru", Color.parseColor("#FF6B00"));
        BRAND.put("Qwant", Color.parseColor("#5C6BC0"));
        BRAND.put("Swisscows", Color.parseColor("#E31C23"));
        BRAND.put("Baidu", Color.parseColor("#2932E1"));
        BRAND.put("Naver", Color.parseColor("#03C75A"));
        BRAND.put("Sogou", Color.parseColor("#FB6022"));
        BRAND.put("Coc Coc", Color.parseColor("#FFCC00"));
        BRAND.put("ChatGPT", Color.parseColor("#10A37F"));
        BRAND.put("Claude", Color.parseColor("#D97757"));
        BRAND.put("Gemini", Color.parseColor("#8E75B2"));
        BRAND.put("Copilot", Color.parseColor("#00A4EF"));
        BRAND.put("Grok", Color.parseColor("#1DA1F2"));
        BRAND.put("DeepSeek", Color.parseColor("#4D6BFE"));
        BRAND.put("Le Chat", Color.parseColor("#FF7000"));
        BRAND.put("Алиса", Color.parseColor("#FC3F1D"));
        BRAND.put("GigaChat", Color.parseColor("#00B956"));
        BRAND.put("Google AI", Color.parseColor("#4285F4"));
    }

    private static final ExecutorService IO = Executors.newFixedThreadPool(4);
    private static final Map<String, Bitmap> ICON_CACHE = new HashMap<>();
    private static final Handler UI = new Handler(Looper.getMainLooper());

    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final ScrollView scroll;
    private final LinearLayout content;
    private EditText query;
    private String region = "Все";
    private boolean wiki;
    private int animIndex;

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
        animIndex = 0;

        // ===== HEADER =====
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(dp(20), dp(32), dp(20), dp(24));
        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{HEADER, HEADER_DARK});
        header.setBackground(headerBg);

        LinearLayout logoRow = new LinearLayout(activity);
        logoRow.setOrientation(LinearLayout.HORIZONTAL);
        logoRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView logoQ = text("Q", 22, Color.WHITE);
        logoQ.setTypeface(Typeface.DEFAULT_BOLD);
        logoQ.setGravity(Gravity.CENTER);
        logoQ.setBackground(shape(Color.parseColor("#42A5F5"), 22));
        logoQ.setPadding(dp(12), dp(6), dp(12), dp(6));
        logoRow.addView(logoQ);

        TextView brand = text("  Open ru Search", 22, Color.WHITE);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        logoRow.addView(brand);
        header.addView(logoRow);

        // Search bar
        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(0, dp(20), 0, 0);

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
        GradientDrawable searchBg = shape(SURFACE, 16);
        searchBg.setStroke(dp(1), CHIP_BORDER);
        query.setBackground(searchBg);
        searchRow.addView(query, new LinearLayout.LayoutParams(0, dp(50), 1f));

        TextView findBtn = text("Найти", 15, Color.WHITE);
        findBtn.setTypeface(Typeface.DEFAULT_BOLD);
        findBtn.setGravity(Gravity.CENTER);
        findBtn.setPadding(dp(20), dp(12), dp(20), dp(12));
        findBtn.setBackground(shape(SEARCH_BTN, 16));
        findBtn.setOnClickListener(v -> {
            pulse(findBtn);
            search();
        });
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(50));
        btnLp.leftMargin = dp(10);
        searchRow.addView(findBtn, btnLp);
        header.addView(searchRow);

        content.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        // Header entrance
        header.setAlpha(0f);
        header.setTranslationY(-dp(24));
        header.animate()
                .alpha(1f)
                .translationY(0)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(18), dp(16), dp(32));

        // Modes
        LinearLayout modes = new LinearLayout(activity);
        modes.setGravity(Gravity.CENTER);
        modes.addView(modeChip("Поиск", !wiki, v -> setWiki(false)), spaced());
        modes.addView(modeChip("Википоиск", wiki, v -> setWiki(true)), spaced());
        body.addView(modes);
        staggerIn(modes);
        spacer(body, 14);

        buildRegions(body);
        spacer(body, 12);

        sectionTitle(body, "В ПОИСКОВИКАХ");
        buildEngineChips(body);
        spacer(body, 20);

        sectionTitle(body, "ИСКАТЬ В ИИ");
        buildAiChips(body);
        spacer(body, 20);

        sectionTitle(body, "ЗАКРЕПЛЁННЫЕ");
        buildPinned(body);
        spacer(body, 16);

        buildHistory(body);

        TextView note = text(
                "Введите запрос сверху. Нажмите чип — запрос уйдёт в выбранный сервис.",
                12, MUTED);
        note.setPadding(dp(4), dp(14), dp(4), 0);
        body.addView(note);
        staggerIn(note);

        content.addView(body);
        body.setAlpha(0f);
        body.animate().alpha(1f).setStartDelay(120).setDuration(380).start();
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
            shake(query);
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
            shake(query);
            return;
        }
        remember(text);
        open(engine.template.replace("${q}", Uri.encode(text)));
    }

    private void searchAi(String template) {
        String text = typed();
        if (text.isEmpty()) {
            query.requestFocus();
            shake(query);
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

    // ---------- regions ----------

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
        View scrollRow = scrolling(row);
        parent.addView(scrollRow);
        staggerIn(scrollRow);
    }

    // ---------- engines ----------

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
            String domain = DOMAINS.containsKey(engine.name)
                    ? DOMAINS.get(engine.name) : domainFromTemplate(engine.template);
            View chip = makeBrandChip(engine.name, domain, v -> {
                activity.chooseEngine(index);
                searchWith(eng);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(8), dp(8));
            row.addView(chip, lp);
            staggerIn(chip);
            count++;
            if (count % 3 == 0) {
                parent.addView(row);
                row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
            }
        }
        if (row.getChildCount() > 0) parent.addView(row);
    }

    // ---------- AI ----------

    private void buildAiChips(LinearLayout parent) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int count = 0;
        for (String[] ai : AI_SERVICES) {
            final String template = ai[2];
            View chip = makeBrandChip(ai[0], ai[1], v -> searchAi(template));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(8), dp(8));
            row.addView(chip, lp);
            staggerIn(chip);
            count++;
            if (count % 3 == 0) {
                parent.addView(row);
                row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
            }
        }
        if (row.getChildCount() > 0) parent.addView(row);
    }

    // ---------- pinned ----------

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
            View chip = makeBrandChip(site, site, v -> open("https://" + site));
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
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            row.addView(chip, lp);
            staggerIn(chip);
        }
        TextView add = plainChip("+", v -> addPinned());
        row.addView(add, spaced());
        staggerIn(add);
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

    // ---------- history ----------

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
                staggerIn(chip);
            }
            parent.addView(scrolling(row));
        } catch (JSONException ignored) {
        }
    }

    // ---------- brand chip with logo ----------

    private View makeBrandChip(String name, String domain, View.OnClickListener action) {
        LinearLayout chip = new LinearLayout(activity);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(10), dp(8), dp(14), dp(8));

        GradientDrawable bg = shape(CHIP_BG, 22);
        bg.setStroke(dp(1), CHIP_BORDER);
        chip.setBackground(bg);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setOnClickListener(v -> {
            pulse(chip);
            action.onClick(v);
        });
        bindPressScale(chip);

        // Icon: letter placeholder → favicon
        FrameIcon icon = new FrameIcon(activity, name, domain);
        chip.addView(icon.view, new LinearLayout.LayoutParams(dp(22), dp(22)));

        TextView label = text("  " + shortName(name), 13, TEXT);
        chip.addView(label);
        return chip;
    }

    private String shortName(String name) {
        if (name == null) return "";
        // for pinned domains show host without TLD noise if long
        if (name.contains(".") && name.length() > 18) {
            int dot = name.indexOf('.');
            return name.substring(0, Math.min(dot + 4, name.length()));
        }
        return name;
    }

    private String domainFromTemplate(String template) {
        if (template == null) return "google.com";
        try {
            Uri u = Uri.parse(template.replace("${q}", "x"));
            String host = u.getHost();
            return host == null ? "google.com" : host.replace("www.", "");
        } catch (Exception e) {
            return "google.com";
        }
    }

    /** Circular icon: brand letter, then async favicon on top. */
    private final class FrameIcon {
        final android.widget.FrameLayout view;

        FrameIcon(Context ctx, String name, String domain) {
            view = new android.widget.FrameLayout(ctx);
            int size = dp(22);

            TextView letter = text(String.valueOf(Character.toUpperCase(name.charAt(0))), 11, Color.WHITE);
            letter.setTypeface(Typeface.DEFAULT_BOLD);
            letter.setGravity(Gravity.CENTER);
            letter.setBackground(shape(brandColor(name), 11));
            view.addView(letter, new android.widget.FrameLayout.LayoutParams(size, size));

            ImageView icon = new ImageView(ctx);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setVisibility(View.INVISIBLE);
            view.addView(icon, new android.widget.FrameLayout.LayoutParams(size, size));

            if (domain != null && !domain.isEmpty()) {
                loadFavicon(domain, icon, letter);
            }
        }
    }

    private void loadFavicon(String domain, ImageView target, View letter) {
        synchronized (ICON_CACHE) {
            Bitmap cached = ICON_CACHE.get(domain);
            if (cached != null && !cached.isRecycled()) {
                target.setImageBitmap(cached);
                target.setVisibility(View.VISIBLE);
                letter.setVisibility(View.GONE);
                return;
            }
        }
        IO.execute(() -> {
            Bitmap bmp = null;
            try {
                URL url = new URL("https://www.google.com/s2/favicons?sz=64&domain="
                        + Uri.encode(domain));
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(4000);
                c.setReadTimeout(4000);
                c.setRequestProperty("User-Agent", "OpenRuSearch/1.0");
                try (InputStream in = c.getInputStream()) {
                    bmp = BitmapFactory.decodeStream(in);
                }
            } catch (Exception ignored) {
            }
            if (bmp == null) return;
            // skip tiny/placeholder icons (often 16x16 grey)
            if (bmp.getWidth() < 16) return;
            final Bitmap finalBmp = bmp;
            synchronized (ICON_CACHE) {
                ICON_CACHE.put(domain, finalBmp);
            }
            UI.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                target.setImageBitmap(finalBmp);
                target.setVisibility(View.VISIBLE);
                target.setAlpha(0f);
                target.animate().alpha(1f).setDuration(220).start();
                letter.animate().alpha(0f).setDuration(180).withEndAction(() -> letter.setVisibility(View.GONE)).start();
            });
        });
    }

    private int brandColor(String name) {
        Integer c = BRAND.get(name);
        if (c != null) return c;
        for (Map.Entry<String, Integer> e : BRAND.entrySet()) {
            if (name.toLowerCase().contains(e.getKey().toLowerCase())) return e.getValue();
        }
        int hash = name.hashCode();
        float hue = (hash & 0xFF) / 255f * 360f;
        return Color.HSVToColor(new float[]{hue, 0.55f, 0.75f});
    }

    // ---------- animations ----------

    private void staggerIn(View v) {
        int delay = 40 + animIndex * 28;
        animIndex++;
        v.setAlpha(0f);
        v.setTranslationY(dp(14));
        v.setScaleX(0.92f);
        v.setScaleY(0.92f);
        v.animate()
                .alpha(1f)
                .translationY(0)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(delay)
                .setDuration(320)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void pulse(View v) {
        v.animate().cancel();
        AnimatorSet set = new AnimatorSet();
        ObjectAnimator sx = ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 0.92f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 0.92f, 1f);
        set.playTogether(sx, sy);
        set.setDuration(180);
        set.setInterpolator(new OvershootInterpolator());
        set.start();
    }

    private void shake(View v) {
        v.animate().cancel();
        ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, 12, -12, 8, -8, 0)
                .setDuration(360)
                .start();
    }

    private void bindPressScale(View v) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    break;
            }
            return false;
        });
    }

    // ---------- helpers ----------

    private void sectionTitle(LinearLayout parent, String title) {
        TextView t = text(title, 12, MUTED);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(2), 0, 0, dp(10));
        parent.addView(t);
        staggerIn(t);
    }

    private void spacer(LinearLayout parent, int dpVal) {
        View v = new View(activity);
        parent.addView(v, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(dpVal)));
    }

    private TextView modeChip(String label, boolean active, View.OnClickListener action) {
        TextView view = text(label, 13, active ? Color.WHITE : MUTED);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(16), dp(9), dp(16), dp(9));
        GradientDrawable bg = shape(active ? ACCENT : CHIP_BG, 20);
        if (!active) bg.setStroke(dp(1), CHIP_BORDER);
        view.setBackground(bg);
        view.setOnClickListener(v -> {
            pulse(view);
            action.onClick(v);
        });
        bindPressScale(view);
        return view;
    }

    private TextView plainChip(String label, View.OnClickListener action) {
        TextView view = text(label, 13, TEXT);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable bg = shape(CHIP_BG, 16);
        bg.setStroke(dp(1), CHIP_BORDER);
        view.setBackground(bg);
        view.setOnClickListener(v -> {
            pulse(view);
            action.onClick(v);
        });
        bindPressScale(view);
        return view;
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
