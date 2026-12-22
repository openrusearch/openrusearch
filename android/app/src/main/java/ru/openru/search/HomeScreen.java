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
 * Home screen matching the designer mock:
 * blue header, magnifier logo, search, pinned under search,
 * wrapping chip rows for engines & AI, favicons, soft motion.
 */
final class HomeScreen {

    private static final int BG = Color.parseColor("#0E1013");
    private static final int HEADER_A = Color.parseColor("#1A73E8");
    private static final int HEADER_B = Color.parseColor("#0D47A1");
    private static final int SURFACE = Color.parseColor("#1A1F28");
    private static final int CHIP = Color.parseColor("#222833");
    private static final int CHIP_LINE = Color.parseColor("#2E3542");
    private static final int TEXT = Color.parseColor("#EEF1F6");
    private static final int MUTED = Color.parseColor("#8A93A3");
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
        put("youtube.com", "youtube.com", "#FF0000");
        put("tiktok.com", "tiktok.com", "#000000");
        put("web.telegram.org", "web.telegram.org", "#229ED9");
        put("bing.com", "bing.com", "#00809D");
    }

    private static void put(String n, String d, String c) {
        DOMAIN.put(n, d);
        COLOR.put(n, Color.parseColor(c));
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
        scroll.addView(root, new ViewGroup.LayoutParams(-1, -2));
    }

    View view() { return scroll; }

    void refresh() {
        String keep = query == null ? "" : query.getText().toString();
        root.removeAllViews();

        // ════════════ HEADER ════════════
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(18), dp(28), dp(18), dp(20));
        header.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{HEADER_A, HEADER_B}));

        // Logo row: magnifier + title
        LinearLayout logo = new LinearLayout(activity);
        logo.setOrientation(LinearLayout.HORIZONTAL);
        logo.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(-2, -2);
        logoLp.gravity = Gravity.CENTER_HORIZONTAL;

        logo.addView(drawMagnifier(dp(40)), new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView brand = txt("Open ru Search", 23, Color.WHITE);
        brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        brand.setPadding(dp(12), 0, 0, 0);
        logo.addView(brand);
        header.addView(logo, logoLp);

        // Search row
        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(0, dp(18), 0, 0);

        query = new EditText(activity);
        query.setSingleLine(true);
        query.setHint("Введите запрос для поиска…");
        query.setTextSize(15);
        query.setTextColor(TEXT);
        query.setHintTextColor(Color.parseColor("#7A8499"));
        query.setText(keep);
        query.setPadding(dp(16), dp(13), dp(12), dp(13));
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v, a, e) -> { search(); return true; });
        GradientDrawable qBg = round(Color.parseColor("#12151C"), 16);
        qBg.setStroke(dp(1), Color.parseColor("#2A3140"));
        query.setBackground(qBg);
        searchRow.addView(query, new LinearLayout.LayoutParams(0, dp(50), 1f));

        TextView go = txt("Найти", 15, Color.WHITE);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        go.setGravity(Gravity.CENTER);
        go.setPadding(dp(20), 0, dp(20), 0);
        go.setBackground(round(Color.parseColor("#2196F3"), 16));
        go.setOnClickListener(v -> { pulse(go); search(); });
        press(go);
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(-2, dp(50));
        goLp.leftMargin = dp(10);
        searchRow.addView(go, goLp);
        header.addView(searchRow);

        // Pinned — right under the search field (as requested)
        LinearLayout pinRow = new LinearLayout(activity);
        pinRow.setOrientation(LinearLayout.HORIZONTAL);
        pinRow.setGravity(Gravity.CENTER_VERTICAL);
        pinRow.setPadding(0, dp(12), 0, 0);
        JSONArray pins = pinned();
        for (int i = 0; i < pins.length(); i++) {
            int index = i;
            String site = pins.optString(i);
            View chip = serviceChip(shortHost(site), site, v -> open("https://" + site));
            chip.setOnLongClickListener(v -> {
                new AlertDialog.Builder(activity)
                        .setMessage("Открепить " + site + "?")
                        .setPositiveButton("Открепить", (d, w) -> {
                            JSONArray u = pinned();
                            u.remove(index);
                            prefs.edit().putString("pinned", u.toString()).apply();
                            refresh();
                        })
                        .setNegativeButton("Отмена", null).show();
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            pinRow.addView(chip, lp);
        }
        TextView addPin = pill("+", false, v -> addPinned());
        pinRow.addView(addPin);
        HorizontalScrollView pinScroll = new HorizontalScrollView(activity);
        pinScroll.setHorizontalScrollBarEnabled(false);
        pinScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        pinScroll.addView(pinRow);
        header.addView(pinScroll);

        root.addView(header, new ViewGroup.LayoutParams(-1, -2));
        header.setAlpha(0f);
        header.setTranslationY(-dp(16));
        header.animate().alpha(1f).translationY(0).setDuration(380)
                .setInterpolator(new DecelerateInterpolator()).start();

        // ════════════ BODY ════════════
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(36));

        // Modes
        LinearLayout modes = new LinearLayout(activity);
        modes.setGravity(Gravity.CENTER);
        modes.addView(pill("Поиск", !wiki, v -> setWiki(false)));
        View gap = new View(activity);
        gap.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
        modes.addView(gap);
        modes.addView(pill("Википоиск", wiki, v -> setWiki(true)));
        body.addView(modes);
        space(body, 14);

        // Regions
        buildRegions(body);
        space(body, 16);

        // Engines — WRAP rows like the mock
        section(body, "В ПОИСКОВИКАХ");
        FlowLayout enginesFlow = new FlowLayout(activity);
        for (int i = 0; i < activity.engines().size(); i++) {
            MainActivity.Engine e = activity.engines().get(i);
            if (!"Все".equals(region) && !region.equals(e.region)) continue;
            final MainActivity.Engine eng = e;
            final int idx = i;
            String domain = DOMAIN.containsKey(e.name) ? DOMAIN.get(e.name) : host(e.template);
            enginesFlow.addView(serviceChip(e.name, domain, v -> {
                activity.chooseEngine(idx);
                searchWith(eng);
            }));
        }
        body.addView(enginesFlow, new LinearLayout.LayoutParams(-1, -2));
        space(body, 20);

        // AI — WRAP
        section(body, "ИСКАТЬ В ИИ");
        FlowLayout aiFlow = new FlowLayout(activity);
        for (String[] a : AI) {
            aiFlow.addView(serviceChip(a[0], a[1], v -> searchAi(a[2])));
        }
        body.addView(aiFlow, new LinearLayout.LayoutParams(-1, -2));
        space(body, 18);

        buildHistory(body);

        TextView tip = txt(
                "Введите запрос сверху, где есть. Нажмите чип — запрос уйдёт в выбранный сервис.",
                12, MUTED);
        tip.setPadding(dp(2), dp(14), dp(2), 0);
        body.addView(tip);

        root.addView(body, new ViewGroup.LayoutParams(-1, -2));
        body.setAlpha(0f);
        body.animate().alpha(1f).setStartDelay(80).setDuration(340).start();
    }

    // ── magnifier logo ──────────────────────────────────────

    private ImageView drawMagnifier(int size) {
        ImageView iv = new ImageView(activity);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float s = size;
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor("#42A5F5"));
        c.drawCircle(s / 2f, s / 2f, s / 2f, bg);
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(s * 0.085f);
        ring.setColor(Color.WHITE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        float cx = s * 0.42f, cy = s * 0.42f, r = s * 0.22f;
        c.drawCircle(cx, cy, r, ring);
        Paint handle = new Paint(Paint.ANTI_ALIAS_FLAG);
        handle.setStyle(Paint.Style.STROKE);
        handle.setStrokeWidth(s * 0.1f);
        handle.setColor(Color.WHITE);
        handle.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(cx + r * 0.7f, cy + r * 0.7f, s * 0.72f, s * 0.72f, handle);
        iv.setImageBitmap(bmp);
        return iv;
    }

    // ── FlowLayout: wraps chips like the designer mock ──────

    private static final class FlowLayout extends ViewGroup {
        private final int gapX;
        private final int gapY;

        FlowLayout(Context ctx) {
            super(ctx);
            float d = ctx.getResources().getDisplayMetrics().density;
            gapX = Math.round(8 * d);
            gapY = Math.round(8 * d);
            setClipToPadding(false);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int x = 0, y = 0, rowH = 0;
            int count = getChildCount();
            for (int i = 0; i < count; i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) continue;
                measureChild(child, widthMeasureSpec, heightMeasureSpec);
                int cw = child.getMeasuredWidth();
                int ch = child.getMeasuredHeight();
                if (x > 0 && x + cw > width) {
                    x = 0;
                    y += rowH + gapY;
                    rowH = 0;
                }
                x += cw + gapX;
                rowH = Math.max(rowH, ch);
            }
            int h = y + rowH;
            setMeasuredDimension(width, resolveSize(h, heightMeasureSpec));
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int width = r - l;
            int x = 0, y = 0, rowH = 0;
            int count = getChildCount();
            for (int i = 0; i < count; i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) continue;
                int cw = child.getMeasuredWidth();
                int ch = child.getMeasuredHeight();
                if (x > 0 && x + cw > width) {
                    x = 0;
                    y += rowH + gapY;
                    rowH = 0;
                }
                child.layout(x, y, x + cw, y + ch);
                x += cw + gapX;
                rowH = Math.max(rowH, ch);
            }
        }
    }

    // ── chips ───────────────────────────────────────────────

    private View serviceChip(String name, String domain, View.OnClickListener action) {
        LinearLayout chip = new LinearLayout(activity);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(10), dp(8), dp(14), dp(8));
        GradientDrawable bg = round(CHIP, 22);
        bg.setStroke(dp(1), CHIP_LINE);
        chip.setBackground(bg);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setOnClickListener(v -> { pulse(chip); action.onClick(v); });
        press(chip);

        FrameLayout box = new FrameLayout(activity);
        int sz = dp(22);
        TextView letter = txt(String.valueOf(Character.toUpperCase(name.charAt(0))), 11, Color.WHITE);
        letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setGravity(Gravity.CENTER);
        letter.setBackground(round(colorOf(name), 11));
        box.addView(letter, new FrameLayout.LayoutParams(sz, sz));
        ImageView icon = new ImageView(activity);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setVisibility(View.INVISIBLE);
        box.addView(icon, new FrameLayout.LayoutParams(sz, sz));
        chip.addView(box, new LinearLayout.LayoutParams(sz, sz));
        if (domain != null && !domain.isEmpty()) loadIcon(domain, icon, letter);

        TextView label = txt("  " + name, 13, TEXT);
        chip.addView(label);
        return chip;
    }

    private TextView pill(String text, boolean on, View.OnClickListener a) {
        TextView v = txt(text, 13.5f, on ? Color.WHITE : MUTED);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(16), dp(9), dp(16), dp(9));
        GradientDrawable bg = round(on ? ACCENT : CHIP, 22);
        if (!on) bg.setStroke(dp(1), CHIP_LINE);
        v.setBackground(bg);
        v.setOnClickListener(x -> { pulse(v); a.onClick(x); });
        press(v);
        return v;
    }

    private void buildRegions(LinearLayout parent) {
        Set<String> regions = new LinkedHashSet<>();
        regions.add("Все");
        for (MainActivity.Engine e : activity.engines()) {
            if (e.region != null && !e.region.isEmpty()) regions.add(e.region);
        }
        LinearLayout row = new LinearLayout(activity);
        for (String r : regions) {
            TextView chip = pill(r, r.equals(region), v -> { region = r; refresh(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            row.addView(chip, lp);
        }
        HorizontalScrollView sc = new HorizontalScrollView(activity);
        sc.setHorizontalScrollBarEnabled(false);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sc.addView(row);
        parent.addView(sc);
    }

    private void buildHistory(LinearLayout parent) {
        try {
            JSONArray h = new JSONArray(prefs.getString("history", "[]"));
            if (h.length() == 0) return;
            section(parent, "ИСТОРИЯ");
            FlowLayout flow = new FlowLayout(activity);
            for (int i = 0; i < Math.min(h.length(), 12); i++) {
                String item = h.optString(i);
                flow.addView(pill(item, false, v -> {
                    query.setText(item);
                    query.setSelection(item.length());
                    search();
                }));
            }
            parent.addView(flow, new LinearLayout.LayoutParams(-1, -2));
        } catch (JSONException ignored) {
        }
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
        target.animate().alpha(1f).setDuration(180).start();
        letter.animate().alpha(0f).setDuration(140)
                .withEndAction(() -> letter.setVisibility(View.GONE)).start();
    }

    // ── search ──────────────────────────────────────────────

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
        } else open(activity.searchUrl(text));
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
                .setNegativeButton("Отмена", null).show();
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

    // ── helpers ─────────────────────────────────────────────

    private void section(LinearLayout p, String title) {
        TextView t = txt(title, 11.5f, MUTED);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(2), 0, 0, dp(10));
        p.addView(t);
    }

    private void space(LinearLayout p, int d) {
        p.addView(new View(activity), new LinearLayout.LayoutParams(-1, dp(d)));
    }

    private TextView txt(String t, float size, int color) {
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

    private String host(String template) {
        try {
            String h = Uri.parse(template.replace("${q}", "x")).getHost();
            return h == null ? "google.com" : h.replace("www.", "");
        } catch (Exception e) { return "google.com"; }
    }

    private String shortHost(String site) {
        if (site == null) return "";
        return site.replaceFirst("(?i)^www\\.", "");
    }

    private int colorOf(String name) {
        Integer c = COLOR.get(name);
        if (c != null) return c;
        for (Map.Entry<String, Integer> e : COLOR.entrySet())
            if (name.toLowerCase().contains(e.getKey().toLowerCase())) return e.getValue();
        float hue = (name.hashCode() & 0xFF) / 255f * 360f;
        return Color.HSVToColor(new float[]{hue, 0.55f, 0.72f});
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
