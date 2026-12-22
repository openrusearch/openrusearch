package ru.openru.search;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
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
import android.widget.FrameLayout;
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
 * Polished start screen: blue header, magnifying-glass logo,
 * horizontal chip rows with real favicons, soft animations.
 */
final class HomeScreen {

    private static final int BG = Color.parseColor("#0B0D10");
    private static final int HEADER_TOP = Color.parseColor("#1A73E8");
    private static final int HEADER_BOT = Color.parseColor("#0D47A1");
    private static final int SURFACE = Color.parseColor("#161A20");
    private static final int CHIP = Color.parseColor("#1E2430");
    private static final int CHIP_LINE = Color.parseColor("#2A3140");
    private static final int TEXT = Color.parseColor("#F1F3F7");
    private static final int MUTED = Color.parseColor("#8B95A8");
    private static final int ACCENT = Color.parseColor("#4C8DFF");
    private static final int BTN = Color.parseColor("#1A73E8");

    private static final String[][] AI = {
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

    private static final Map<String, String> DOMAIN = new HashMap<>();
    private static final Map<String, Integer> COLOR = new HashMap<>();
    static {
        put("Google", "google.com", "#4285F4");
        put("Bing", "bing.com", "#00809D");
        put("DuckDuckGo", "duckduckgo.com", "#DE5833");
        put("Brave Search", "search.brave.com", "#FB542B");
        put("Startpage", "startpage.com", "#1B6EF3");
        put("Mojeek", "mojeek.com", "#7BBE31");
        put("Kagi", "kagi.com", "#FFB000");
        put("Yahoo", "search.yahoo.com", "#5F01D1");
        put("Яндекс", "yandex.ru", "#FC3F1D");
        put("Mail.ru", "mail.ru", "#005FF9");
        put("Rambler", "rambler.ru", "#315EFB");
        put("Gogo.ru", "gogo.ru", "#FF6B00");
        put("Qwant", "qwant.com", "#5C6BC0");
        put("Ecosia", "ecosia.org", "#36A874");
        put("Swisscows", "swisscows.com", "#E31C23");
        put("Baidu", "baidu.com", "#2932E1");
        put("Naver", "naver.com", "#03C75A");
        put("Sogou", "sogou.com", "#FB6022");
        put("Coc Coc", "coccoc.com", "#FFCC00");
        put("Seznam", "seznam.cz", "#CC0000");
        put("ChatGPT", "chatgpt.com", "#10A37F");
        put("Claude", "claude.ai", "#D97757");
        put("Gemini", "gemini.google.com", "#8E75B2");
        put("Copilot", "copilot.microsoft.com", "#00A4EF");
        put("Grok", "grok.com", "#1DA1F2");
        put("DeepSeek", "deepseek.com", "#4D6BFE");
        put("Le Chat", "mistral.ai", "#FF7000");
        put("Алиса", "alice.yandex.ru", "#FC3F1D");
        put("GigaChat", "giga.chat", "#00B956");
        put("Google AI", "google.com", "#4285F4");
    }

    private static void put(String name, String domain, String color) {
        DOMAIN.put(name, domain);
        COLOR.put(name, Color.parseColor(color));
    }

    private static final ExecutorService IO = Executors.newFixedThreadPool(4);
    private static final Map<String, Bitmap> CACHE = new HashMap<>();
    private static final Handler UI = new Handler(Looper.getMainLooper());

    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final ScrollView scroll;
    private final LinearLayout root;
    private EditText query;
    private String region = "Все";
    private boolean wiki;
    private int stagger;

    HomeScreen(MainActivity activity) {
        this.activity = activity;
        prefs = activity.getSharedPreferences("home", Context.MODE_PRIVATE);
        scroll = new ScrollView(activity);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        scroll.addView(root, match());
    }

    View view() {
        return scroll;
    }

    void refresh() {
        String keep = query == null ? "" : query.getText().toString();
        root.removeAllViews();
        stagger = 0;

        // ── HEADER ──────────────────────────────────────────
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(36), dp(20), dp(28));
        GradientDrawable hg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{HEADER_TOP, HEADER_BOT});
        header.setBackground(hg);

        // Logo: magnifying glass + title
        LinearLayout logo = new LinearLayout(activity);
        logo.setOrientation(LinearLayout.HORIZONTAL);
        logo.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams logoWrap = new LinearLayout.LayoutParams(-2, -2);
        logoWrap.gravity = Gravity.CENTER_HORIZONTAL;

        ImageView glass = magnifierIcon(dp(36));
        logo.addView(glass, new LinearLayout.LayoutParams(dp(36), dp(36)));

        TextView title = label("Open ru Search", 24, Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setPadding(dp(12), 0, 0, 0);
        logo.addView(title);
        header.addView(logo, logoWrap);

        // Search field
        LinearLayout search = new LinearLayout(activity);
        search.setOrientation(LinearLayout.HORIZONTAL);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(0, dp(22), 0, 0);

        query = new EditText(activity);
        query.setSingleLine(true);
        query.setHint("Введите запрос для поиска…");
        query.setTextSize(15.5f);
        query.setTextColor(TEXT);
        query.setHintTextColor(Color.parseColor("#7A8499"));
        query.setText(keep);
        query.setPadding(dp(18), dp(14), dp(14), dp(14));
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v, a, e) -> { search(); return true; });
        GradientDrawable sb = round(SURFACE, 18);
        sb.setStroke(dp(1), Color.parseColor("#2C3545"));
        query.setBackground(sb);
        search.addView(query, new LinearLayout.LayoutParams(0, dp(52), 1f));

        TextView go = label("Найти", 15, Color.WHITE);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        go.setGravity(Gravity.CENTER);
        go.setPadding(dp(22), 0, dp(22), 0);
        go.setBackground(round(BTN, 18));
        go.setOnClickListener(v -> { pulse(go); search(); });
        press(go);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, dp(52));
        gl.leftMargin = dp(10);
        search.addView(go, gl);
        header.addView(search);

        root.addView(header, match());
        header.setAlpha(0f);
        header.setTranslationY(-dp(20));
        header.animate().alpha(1f).translationY(0).setDuration(400)
                .setInterpolator(new DecelerateInterpolator()).start();

        // ── BODY ────────────────────────────────────────────
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(18), dp(16), dp(36));

        // Mode tabs
        LinearLayout modes = new LinearLayout(activity);
        modes.setGravity(Gravity.CENTER);
        modes.addView(tab("Поиск", !wiki, v -> setWiki(false)));
        modes.addView(gap(8));
        modes.addView(tab("Википоиск", wiki, v -> setWiki(true)));
        body.addView(modes);
        enter(modes);
        space(body, 16);

        // Regions — horizontal scroll
        buildRegions(body);
        space(body, 18);

        // Engines — horizontal scrolling rows (like the designer mock)
        section(body, "В ПОИСКОВИКАХ");
        buildEngineRows(body);
        space(body, 22);

        // AI — horizontal scrolling rows
        section(body, "ИСКАТЬ В ИИ");
        buildAiRows(body);
        space(body, 22);

        // Pinned
        section(body, "ЗАКРЕПЛЁННЫЕ");
        buildPinned(body);
        space(body, 18);

        buildHistory(body);

        TextView tip = label(
                "Введите запрос сверху, затем нажмите сервис — запрос откроется там.",
                12, MUTED);
        tip.setPadding(dp(4), dp(16), dp(4), 0);
        body.addView(tip);
        enter(tip);

        root.addView(body, match());
        body.setAlpha(0f);
        body.animate().alpha(1f).setStartDelay(100).setDuration(360).start();
    }

    // ── magnifying glass logo (drawn, not letter Q) ─────────

    private ImageView magnifierIcon(int size) {
        ImageView iv = new ImageView(activity);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float s = size;
        // soft circle background
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor("#42A5F5"));
        c.drawCircle(s / 2f, s / 2f, s / 2f, bg);
        // glass ring
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(s * 0.09f);
        ring.setColor(Color.WHITE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        float cx = s * 0.42f;
        float cy = s * 0.42f;
        float r = s * 0.22f;
        c.drawCircle(cx, cy, r, ring);
        // handle
        Paint handle = new Paint(Paint.ANTI_ALIAS_FLAG);
        handle.setStyle(Paint.Style.STROKE);
        handle.setStrokeWidth(s * 0.11f);
        handle.setColor(Color.WHITE);
        handle.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(cx + r * 0.72f, cy + r * 0.72f, s * 0.72f, s * 0.72f, handle);
        iv.setImageBitmap(bmp);
        return iv;
    }

    // ── layout builders ─────────────────────────────────────

    private void buildRegions(LinearLayout parent) {
        Set<String> regions = new LinkedHashSet<>();
        regions.add("Все");
        for (MainActivity.Engine e : activity.engines()) {
            if (e.region != null && !e.region.isEmpty()) regions.add(e.region);
        }
        LinearLayout row = new LinearLayout(activity);
        for (String r : regions) {
            boolean on = r.equals(region);
            TextView chip = tab(r, on, v -> { region = r; refresh(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            row.addView(chip, lp);
        }
        View sc = hscroll(row);
        parent.addView(sc);
        enter(sc);
    }

    private void buildEngineRows(LinearLayout parent) {
        List<MainActivity.Engine> list = new ArrayList<>();
        for (int i = 0; i < activity.engines().size(); i++) {
            MainActivity.Engine e = activity.engines().get(i);
            if (!"Все".equals(region) && !region.equals(e.region)) continue;
            list.add(e);
        }
        // one continuous horizontal scroll of chips (designer style)
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(2), 0, dp(2), 0);
        for (int i = 0; i < activity.engines().size(); i++) {
            MainActivity.Engine e = activity.engines().get(i);
            if (!"Все".equals(region) && !region.equals(e.region)) continue;
            final MainActivity.Engine eng = e;
            final int idx = i;
            String domain = DOMAIN.containsKey(e.name) ? DOMAIN.get(e.name) : host(e.template);
            View chip = serviceChip(e.name, domain, v -> {
                activity.chooseEngine(idx);
                searchWith(eng);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            row.addView(chip, lp);
        }
        View sc = hscroll(row);
        parent.addView(sc);
        enter(sc);

        // second row if many — wrap remaining in another horizontal strip for density
        // (already all in one scroll; good for designer "in a row")
    }

    private void buildAiRows(LinearLayout parent) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] a : AI) {
            View chip = serviceChip(a[0], a[1], v -> searchAi(a[2]));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            row.addView(chip, lp);
        }
        View sc = hscroll(row);
        parent.addView(sc);
        enter(sc);
    }

    private void buildPinned(LinearLayout parent) {
        LinearLayout row = new LinearLayout(activity);
        JSONArray sites = pinned();
        for (int i = 0; i < sites.length(); i++) {
            int index = i;
            String site = sites.optString(i);
            View chip = serviceChip(site, site, v -> open("https://" + site));
            chip.setOnLongClickListener(v -> {
                new AlertDialog.Builder(activity)
                        .setMessage("Открепить " + site + "?")
                        .setPositiveButton("Открепить", (d, w) -> {
                            JSONArray u = pinned();
                            u.remove(index);
                            prefs.edit().putString("pinned", u.toString()).apply();
                            refresh();
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            row.addView(chip, lp);
        }
        TextView add = miniChip("+", v -> addPinned());
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        row.addView(add, alp);
        View sc = hscroll(row);
        parent.addView(sc);
        enter(sc);
    }

    private void buildHistory(LinearLayout parent) {
        try {
            JSONArray h = new JSONArray(prefs.getString("history", "[]"));
            if (h.length() == 0) return;
            section(parent, "ИСТОРИЯ");
            LinearLayout row = new LinearLayout(activity);
            for (int i = 0; i < Math.min(h.length(), 10); i++) {
                String item = h.optString(i);
                TextView chip = miniChip(item, v -> {
                    query.setText(item);
                    query.setSelection(item.length());
                    search();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.rightMargin = dp(8);
                row.addView(chip, lp);
            }
            parent.addView(hscroll(row));
        } catch (JSONException ignored) {
        }
    }

    // ── service chip: logo + name ───────────────────────────

    private View serviceChip(String name, String domain, View.OnClickListener action) {
        LinearLayout chip = new LinearLayout(activity);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(10), dp(9), dp(14), dp(9));
        GradientDrawable bg = round(CHIP, 24);
        bg.setStroke(dp(1), CHIP_LINE);
        chip.setBackground(bg);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setOnClickListener(v -> { pulse(chip); action.onClick(v); });
        press(chip);

        FrameLayout iconBox = new FrameLayout(activity);
        int sz = dp(24);

        TextView letter = label(String.valueOf(Character.toUpperCase(name.charAt(0))), 12, Color.WHITE);
        letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setGravity(Gravity.CENTER);
        letter.setBackground(round(colorOf(name), 12));
        iconBox.addView(letter, new FrameLayout.LayoutParams(sz, sz));

        ImageView icon = new ImageView(activity);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setVisibility(View.INVISIBLE);
        iconBox.addView(icon, new FrameLayout.LayoutParams(sz, sz));
        chip.addView(iconBox, new LinearLayout.LayoutParams(sz, sz));

        if (domain != null && !domain.isEmpty()) loadIcon(domain, icon, letter);

        TextView txt = label("  " + display(name), 13.5f, TEXT);
        chip.addView(txt);
        return chip;
    }

    private String display(String name) {
        if (name == null) return "";
        if (name.contains(".") && name.length() > 16) {
            int d = name.indexOf('.');
            return name.substring(0, Math.min(d + 4, name.length()));
        }
        return name;
    }

    private void loadIcon(String domain, ImageView target, View letter) {
        synchronized (CACHE) {
            Bitmap c = CACHE.get(domain);
            if (c != null && !c.isRecycled()) {
                applyIcon(target, letter, c);
                return;
            }
        }
        IO.execute(() -> {
            Bitmap bmp = null;
            try {
                URL url = new URL("https://www.google.com/s2/favicons?sz=64&domain="
                        + Uri.encode(domain));
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(4000);
                conn.setRequestProperty("User-Agent", "OpenRuSearch/1.1");
                try (InputStream in = conn.getInputStream()) {
                    bmp = BitmapFactory.decodeStream(in);
                }
            } catch (Exception ignored) {
            }
            if (bmp == null || bmp.getWidth() < 16) return;
            final Bitmap ready = bmp;
            synchronized (CACHE) { CACHE.put(domain, ready); }
            UI.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                applyIcon(target, letter, ready);
            });
        });
    }

    private void applyIcon(ImageView target, View letter, Bitmap bmp) {
        target.setImageBitmap(bmp);
        target.setVisibility(View.VISIBLE);
        target.setAlpha(0f);
        target.animate().alpha(1f).setDuration(200).start();
        letter.animate().alpha(0f).setDuration(160)
                .withEndAction(() -> letter.setVisibility(View.GONE)).start();
    }

    // ── search logic ────────────────────────────────────────

    private void setWiki(boolean v) { wiki = v; refresh(); }

    private String typed() { return query.getText().toString().trim(); }

    private void search() {
        String text = typed();
        if (text.isEmpty()) { query.requestFocus(); shake(query); return; }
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
        if (text.isEmpty()) { query.requestFocus(); shake(query); return; }
        remember(text);
        open(engine.template.replace("${q}", Uri.encode(text)));
    }

    private void searchAi(String template) {
        String text = typed();
        if (text.isEmpty()) { query.requestFocus(); shake(query); return; }
        remember(text);
        open(template.contains("${q}") ? template.replace("${q}", Uri.encode(text)) : template);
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
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                c.setRequestProperty("User-Agent", "OpenRuSearch/1.1");
                try (InputStream in = c.getInputStream();
                     Scanner sc = new Scanner(in, StandardCharsets.UTF_8.name())) {
                    org.json.JSONArray found = new org.json.JSONObject(sc.useDelimiter("\\A").next())
                            .getJSONObject("query").getJSONArray("search");
                    for (int i = 0; i < found.length(); i++)
                        titles.add(found.getJSONObject(i).getString("title"));
                }
            } catch (Exception e) { failed = true; }
            boolean err = failed;
            activity.runOnUiThread(() -> showWikipedia(titles, err));
        }).start();
    }

    private void showWikipedia(List<String> titles, boolean error) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        AlertDialog.Builder d = new AlertDialog.Builder(activity)
                .setTitle("Википедия").setNegativeButton("Закрыть", null);
        if (error) d.setMessage("Не получилось связаться с Википедией");
        else if (titles.isEmpty()) d.setMessage("Ничего не найдено");
        else d.setItems(titles.toArray(new String[0]), (x, i) -> open(
                "https://ru.wikipedia.org/wiki/" + Uri.encode(titles.get(i).replace(' ', '_'))));
        d.show();
    }

    private JSONArray pinned() {
        try {
            return new JSONArray(prefs.getString("pinned",
                    "[\"youtube.com\",\"tiktok.com\",\"web.telegram.org\",\"bing.com\"]"));
        } catch (JSONException e) { return new JSONArray(); }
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
            JSONArray old = new JSONArray(prefs.getString("history", "[]"));
            JSONArray next = new JSONArray();
            next.put(text);
            for (int i = 0; i < old.length() && next.length() < 20; i++) {
                String item = old.optString(i);
                if (!item.equals(text)) next.put(item);
            }
            prefs.edit().putString("history", next.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    // ── UI helpers ──────────────────────────────────────────

    private TextView tab(String text, boolean on, View.OnClickListener a) {
        TextView v = label(text, 13.5f, on ? Color.WHITE : MUTED);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(16), dp(9), dp(16), dp(9));
        GradientDrawable bg = round(on ? ACCENT : CHIP, 22);
        if (!on) bg.setStroke(dp(1), CHIP_LINE);
        v.setBackground(bg);
        v.setOnClickListener(x -> { pulse(v); a.onClick(x); });
        press(v);
        return v;
    }

    private TextView miniChip(String text, View.OnClickListener a) {
        TextView v = label(text, 13, TEXT);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable bg = round(CHIP, 18);
        bg.setStroke(dp(1), CHIP_LINE);
        v.setBackground(bg);
        v.setOnClickListener(x -> { pulse(v); a.onClick(x); });
        press(v);
        return v;
    }

    private void section(LinearLayout parent, String title) {
        TextView t = label(title, 11.5f, MUTED);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.1f);
        t.setPadding(dp(2), 0, 0, dp(10));
        parent.addView(t);
        enter(t);
    }

    private void space(LinearLayout p, int d) {
        p.addView(new View(activity), new LinearLayout.LayoutParams(-1, dp(d)));
    }

    private View gap(int d) {
        View v = new View(activity);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(d), 1));
        return v;
    }

    private TextView label(String t, float size, int color) {
        TextView v = new TextView(activity);
        v.setText(t);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private HorizontalScrollView hscroll(View row) {
        HorizontalScrollView s = new HorizontalScrollView(activity);
        s.setHorizontalScrollBarEnabled(false);
        s.setOverScrollMode(View.OVER_SCROLL_NEVER);
        s.addView(row);
        return s;
    }

    private ViewGroup.LayoutParams match() {
        return new ViewGroup.LayoutParams(-1, -2);
    }

    private String host(String template) {
        try {
            String h = Uri.parse(template.replace("${q}", "x")).getHost();
            return h == null ? "google.com" : h.replace("www.", "");
        } catch (Exception e) { return "google.com"; }
    }

    private int colorOf(String name) {
        Integer c = COLOR.get(name);
        if (c != null) return c;
        for (Map.Entry<String, Integer> e : COLOR.entrySet())
            if (name.toLowerCase().contains(e.getKey().toLowerCase())) return e.getValue();
        float hue = (name.hashCode() & 0xFF) / 255f * 360f;
        return Color.HSVToColor(new float[]{hue, 0.55f, 0.72f});
    }

    private void enter(View v) {
        int delay = 50 + stagger * 30;
        stagger++;
        v.setAlpha(0f);
        v.setTranslationY(dp(12));
        v.animate().alpha(1f).translationY(0).setStartDelay(delay)
                .setDuration(300).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void pulse(View v) {
        v.animate().cancel();
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 0.94f, 1f),
                ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 0.94f, 1f));
        set.setDuration(160);
        set.setInterpolator(new OvershootInterpolator());
        set.start();
    }

    private void shake(View v) {
        ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, 10, -10, 6, -6, 0)
                .setDuration(340).start();
    }

    private void press(View v) {
        v.setOnTouchListener((view, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN)
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70).start();
            else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL)
                view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
            return false;
        });
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
