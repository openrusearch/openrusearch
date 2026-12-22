package ru.openru.search;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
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

import java.io.IOException;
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

final class HomeScreen {

    private static final int BG = Color.parseColor("#0A0E14");
    private static final int CARD = Color.parseColor("#121821");
    private static final int ELEV = Color.parseColor("#1A2230");
    private static final int LINE = Color.parseColor("#2A3548");
    private static final int TEXT = Color.parseColor("#F0F4FA");
    private static final int MUTED = Color.parseColor("#8B9BB0");
    private static final int BLUE = Color.parseColor("#1A73E8");
    private static final int BLUE_SOFT = Color.parseColor("#3D8BFF");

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
    static {
        DOMAIN.put("Google", "google.com");
        DOMAIN.put("Bing", "bing.com");
        DOMAIN.put("DuckDuckGo", "duckduckgo.com");
        DOMAIN.put("Brave Search", "search.brave.com");
        DOMAIN.put("Startpage", "startpage.com");
        DOMAIN.put("Mojeek", "mojeek.com");
        DOMAIN.put("Kagi", "kagi.com");
        DOMAIN.put("Yahoo", "search.yahoo.com");
        DOMAIN.put("Яндекс", "yandex.ru");
        DOMAIN.put("Mail.ru", "mail.ru");
        DOMAIN.put("Rambler", "rambler.ru");
        DOMAIN.put("Gogo.ru", "gogo.ru");
        DOMAIN.put("Qwant", "qwant.com");
        DOMAIN.put("Ecosia", "ecosia.org");
        DOMAIN.put("Swisscows", "swisscows.com");
        DOMAIN.put("Baidu", "baidu.com");
        DOMAIN.put("Naver", "naver.com");
        DOMAIN.put("Sogou", "sogou.com");
        DOMAIN.put("Coc Coc", "coccoc.com");
        DOMAIN.put("Seznam", "seznam.cz");
    }

    private static final ExecutorService IO = Executors.newFixedThreadPool(4);
    private static final Map<String, Bitmap> CACHE = new HashMap<>();
    private static final Handler UI = new Handler(Looper.getMainLooper());

    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final FrameLayout host;
    private EditText query;
    private String region = "Все";
    private boolean wiki;
    private boolean chatMode;

    HomeScreen(MainActivity activity) {
        this.activity = activity;
        prefs = activity.getSharedPreferences("home", Context.MODE_PRIVATE);
        chatMode = prefs.getBoolean("chat_mode", false);
        host = new FrameLayout(activity);
        host.setBackgroundColor(BG);
    }

    View view() { return host; }

    void refresh() {
        chatMode = prefs.getBoolean("chat_mode", false);
        String keep = query == null ? "" : query.getText().toString();
        host.removeAllViews();
        if (chatMode) buildChat(keep);
        else buildClassic(keep);
    }

    // ── CLASSIC ─────────────────────────────────────────────

    private void buildClassic(String keep) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout root = col();
        root.setBackgroundColor(BG);
        scroll.addView(root, lp(-1, -2));
        host.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = row();
        top.setPadding(dp(16), dp(18), dp(16), dp(8));
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(logoView(dp(36)), lp(dp(36), dp(36)));
        TextView brand = label("Open Ru Search", 18, TEXT);
        brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        brand.setPadding(dp(10), 0, 0, 0);
        top.addView(brand, weight(1));
        top.addView(textBtn("⚙", v -> openSettings()));
        root.addView(top);

        LinearLayout card = col();
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable cbg = round(CARD, 20);
        cbg.setStroke(dp(1), LINE);
        card.setBackground(cbg);
        LinearLayout.LayoutParams clp = lp(-1, -2);
        clp.setMargins(dp(16), dp(8), dp(16), 0);
        root.addView(card, clp);

        LinearLayout srow = row();
        srow.setGravity(Gravity.CENTER_VERTICAL);
        query = field(keep);
        srow.addView(query, weight(1));
        srow.addView(pill("Найти", true, v -> search()));
        card.addView(srow);
        card.addView(pinnedRow());

        LinearLayout body = col();
        body.setPadding(dp(16), dp(16), dp(16), dp(40));
        root.addView(body);

        LinearLayout modes = row();
        modes.setGravity(Gravity.CENTER);
        modes.addView(pill("Поиск", !wiki, v -> setWiki(false)));
        modes.addView(gap(8));
        modes.addView(pill("Википоиск", wiki, v -> setWiki(true)));
        body.addView(modes);
        space(body, 12);
        regions(body);
        space(body, 18);

        section(body, "В ПОИСКОВИКАХ");
        body.addView(engineFlow());
        space(body, 20);
        section(body, "ИСКАТЬ В ИИ");
        body.addView(aiFlow());
        space(body, 16);
        history(body);
        fade(scroll);
    }

    // ── CHAT MODE ───────────────────────────────────────────

    private void buildChat(String keep) {
        LinearLayout root = col();
        root.setBackgroundColor(BG);
        host.addView(root, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = row();
        top.setPadding(dp(12), dp(12), dp(12), dp(8));
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView burger = label("☰", 22, MUTED);
        burger.setPadding(dp(10), dp(8), dp(10), dp(8));
        burger.setOnClickListener(v -> openSettings());
        top.addView(burger);
        top.addView(new View(activity), weight(1));
        top.addView(textBtn("⚙", v -> openSettings()));
        root.addView(top);

        LinearLayout center = col();
        center.setGravity(Gravity.CENTER);
        center.setPadding(dp(24), 0, dp(24), 0);
        ImageView logo = logoView(dp(68));
        LinearLayout.LayoutParams llp = lp(dp(68), dp(68));
        llp.gravity = Gravity.CENTER_HORIZONTAL;
        center.addView(logo, llp);
        TextView hi = label("Здравствуйте.\nЧем могу помочь?", 24, TEXT);
        hi.setGravity(Gravity.CENTER);
        hi.setPadding(0, dp(22), 0, 0);
        hi.setLineSpacing(dp(4), 1f);
        center.addView(hi);
        TextView sub = label("Выберите поисковик внизу и введите запрос", 13, MUTED);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(12), 0, 0);
        center.addView(sub);
        root.addView(center, weight(1));
        pop(logo);
        pop(hi);

        LinearLayout dock = col();
        dock.setPadding(dp(10), dp(8), dp(10), dp(12));
        GradientDrawable dbg = round(Color.parseColor("#161C26"), 28);
        dbg.setStroke(dp(1), LINE);
        dock.setBackground(dbg);
        LinearLayout.LayoutParams dlp = lp(-1, -2);
        dlp.setMargins(dp(12), 0, dp(12), dp(14));
        root.addView(dock, dlp);

        query = field(keep);
        query.setHint("Напишите запрос для поиска…");
        query.setPadding(dp(16), dp(14), dp(16), dp(8));
        dock.addView(query);

        LinearLayout tools = row();
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(dp(6), dp(4), dp(6), dp(8));

        MainActivity.Engine eng = activity.engine();
        String name = eng == null ? "Google" : eng.name;
        View engChip = makeChip(name + "  ▾", domainOf(name), v -> pickEngine());
        tools.addView(engChip);
        tools.addView(new View(activity), weight(1));

        TextView web = label("Поиск", 13, Color.WHITE);
        web.setGravity(Gravity.CENTER);
        web.setPadding(dp(16), dp(10), dp(16), dp(10));
        web.setBackground(round(BLUE, 20));
        web.setOnClickListener(v -> { pulse(web); search(); });
        press(web);
        tools.addView(web);
        tools.addView(gap(8));

        TextView send = label("➤", 18, Color.WHITE);
        send.setGravity(Gravity.CENTER);
        send.setPadding(dp(14), dp(10), dp(14), dp(10));
        send.setBackground(round(BLUE_SOFT, 20));
        send.setOnClickListener(v -> { pulse(send); search(); });
        press(send);
        tools.addView(send);
        dock.addView(tools);
        slide(dock);
    }

    private void pickEngine() {
        List<MainActivity.Engine> list = activity.engines();
        if (list.isEmpty()) return;
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) names[i] = list.get(i).name;
        new AlertDialog.Builder(activity)
                .setTitle("Поисковик")
                .setItems(names, (d, i) -> {
                    activity.chooseEngine(i);
                    refresh();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ── SETTINGS ────────────────────────────────────────────

    void openSettings() {
        boolean chat = prefs.getBoolean("chat_mode", false);
        new AlertDialog.Builder(activity)
                .setTitle("Настройки")
                .setSingleChoiceItems(
                        new String[]{"Классический интерфейс", "Чат (поиск как диалог)"},
                        chat ? 1 : 0,
                        (d, which) -> prefs.edit().putBoolean("chat_mode", which == 1).apply())
                .setPositiveButton("Готово", (d, w) -> refresh())
                .setNeutralButton("Загрузки", (d, w) -> {
                    try {
                        activity.startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
                    } catch (Exception e) {
                        activity.toast("Нет приложения загрузок");
                    }
                })
                .setNegativeButton("История", (d, w) -> showHistoryDialog())
                .show();
    }

    private void showHistoryDialog() {
        try {
            JSONArray h = new JSONArray(prefs.getString("history", "[]"));
            if (h.length() == 0) {
                activity.toast("История пуста");
                return;
            }
            String[] items = new String[Math.min(h.length(), 20)];
            for (int i = 0; i < items.length; i++) items[i] = h.optString(i);
            new AlertDialog.Builder(activity)
                    .setTitle("История")
                    .setItems(items, (x, i) -> {
                        if (query != null) {
                            query.setText(items[i]);
                            search();
                        }
                    })
                    .setNegativeButton("Очистить", (x, y) -> {
                        prefs.edit().remove("history").apply();
                        refresh();
                    })
                    .show();
        } catch (JSONException ignored) {
        }
    }

    // ── FLOWS ───────────────────────────────────────────────

    private View engineFlow() {
        FlowLayout flow = new FlowLayout(activity);
        for (int i = 0; i < activity.engines().size(); i++) {
            MainActivity.Engine e = activity.engines().get(i);
            if (!"Все".equals(region) && !region.equals(e.region)) continue;
            final MainActivity.Engine eng = e;
            final int idx = i;
            flow.addView(makeChip(e.name, domainOf(e.name, e.template), v -> {
                activity.chooseEngine(idx);
                searchWith(eng);
            }));
        }
        return flow;
    }

    private View aiFlow() {
        FlowLayout flow = new FlowLayout(activity);
        for (String[] a : AI) {
            flow.addView(makeChip(a[0], a[1], v -> searchAi(a[2])));
        }
        return flow;
    }

    private View makeChip(String name, String domain, View.OnClickListener action) {
        LinearLayout chip = row();
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(10), dp(8), dp(14), dp(8));
        GradientDrawable bg = round(ELEV, 22);
        bg.setStroke(dp(1), LINE);
        chip.setBackground(bg);
        chip.setOnClickListener(v -> { pulse(chip); action.onClick(v); });
        press(chip);

        FrameLayout box = new FrameLayout(activity);
        int sz = dp(22);
        TextView letter = label(String.valueOf(Character.toUpperCase(name.charAt(0))), 11, Color.WHITE);
        letter.setGravity(Gravity.CENTER);
        letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setBackground(round(BLUE, 11));
        box.addView(letter, new FrameLayout.LayoutParams(sz, sz));
        ImageView icon = new ImageView(activity);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setVisibility(View.INVISIBLE);
        box.addView(icon, new FrameLayout.LayoutParams(sz, sz));
        chip.addView(box, lp(sz, sz));
        if (domain != null && !domain.isEmpty()) loadFavicon(domain, icon, letter);

        TextView txt = label("  " + name, 13, TEXT);
        chip.addView(txt);
        return chip;
    }

    private View pinnedRow() {
        LinearLayout row = row();
        row.setPadding(0, dp(10), 0, 0);
        JSONArray sites = pinned();
        for (int i = 0; i < sites.length(); i++) {
            int index = i;
            String site = sites.optString(i);
            View chip = makeChip(shortHost(site), site, v -> open("https://" + site));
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
            LinearLayout.LayoutParams p = lp(-2, -2);
            p.rightMargin = dp(8);
            row.addView(chip, p);
        }
        row.addView(pill("+", false, v -> addPinned()));
        HorizontalScrollView sc = new HorizontalScrollView(activity);
        sc.setHorizontalScrollBarEnabled(false);
        sc.addView(row);
        return sc;
    }

    private void regions(LinearLayout parent) {
        Set<String> set = new LinkedHashSet<>();
        set.add("Все");
        for (MainActivity.Engine e : activity.engines()) {
            if (e.region != null && !e.region.isEmpty()) set.add(e.region);
        }
        LinearLayout row = row();
        for (String r : set) {
            TextView chip = pill(r, r.equals(region), v -> { region = r; refresh(); });
            LinearLayout.LayoutParams p = lp(-2, -2);
            p.rightMargin = dp(8);
            row.addView(chip, p);
        }
        HorizontalScrollView sc = new HorizontalScrollView(activity);
        sc.setHorizontalScrollBarEnabled(false);
        sc.addView(row);
        parent.addView(sc);
    }

    private void history(LinearLayout parent) {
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
            parent.addView(flow);
        } catch (JSONException ignored) {
        }
    }

    // ── LOGO / FAVICONS ─────────────────────────────────────

    private ImageView logoView(int size) {
        ImageView iv = new ImageView(activity);
        Bitmap b = assetBitmap("branding/logo.png");
        if (b == null) b = drawLogo(size);
        iv.setImageBitmap(b);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    private Bitmap drawLogo(int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(size * 0.09f);
        p.setColor(BLUE_SOFT);
        p.setStrokeCap(Paint.Cap.ROUND);
        float cx = size * 0.42f, cy = size * 0.42f, r = size * 0.26f;
        c.drawCircle(cx, cy, r, p);
        c.drawLine(cx + r * 0.68f, cy + r * 0.68f, size * 0.82f, size * 0.82f, p);
        return bmp;
    }

    private Bitmap assetBitmap(String path) {
        synchronized (CACHE) {
            if (CACHE.containsKey(path)) return CACHE.get(path);
        }
        try (InputStream in = activity.getAssets().open(path)) {
            Bitmap b = BitmapFactory.decodeStream(in);
            synchronized (CACHE) { CACHE.put(path, b); }
            return b;
        } catch (IOException e) {
            return null;
        }
    }

    private void loadFavicon(String domain, ImageView target, View letter) {
        synchronized (CACHE) {
            Bitmap c = CACHE.get("fav:" + domain);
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
                conn.setRequestProperty("User-Agent", "OpenRuSearch/1.3");
                try (InputStream in = conn.getInputStream()) {
                    bmp = BitmapFactory.decodeStream(in);
                }
            } catch (Exception ignored) {
            }
            if (bmp == null || bmp.getWidth() < 16) return;
            final Bitmap ready = bmp;
            synchronized (CACHE) { CACHE.put("fav:" + domain, ready); }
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

    // ── SEARCH ──────────────────────────────────────────────

    private void setWiki(boolean v) { wiki = v; refresh(); }
    private String typed() { return query.getText().toString().trim(); }

    private void search() {
        String text = typed();
        if (text.isEmpty()) { query.requestFocus(); shake(query); return; }
        remember(text);
        if (wiki && !chatMode) {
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
                c.setRequestProperty("User-Agent", "OpenRuSearch/1.3");
                try (InputStream in = c.getInputStream();
                     Scanner sc = new Scanner(in, StandardCharsets.UTF_8.name())) {
                    org.json.JSONArray found = new org.json.JSONObject(sc.useDelimiter("\\A").next())
                            .getJSONObject("query").getJSONArray("search");
                    for (int i = 0; i < found.length(); i++)
                        titles.add(found.getJSONObject(i).getString("title"));
                }
            } catch (Exception e) { failed = true; }
            boolean err = failed;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                AlertDialog.Builder d = new AlertDialog.Builder(activity)
                        .setTitle("Википедия").setNegativeButton("Закрыть", null);
                if (err) d.setMessage("Не получилось связаться с Википедией");
                else if (titles.isEmpty()) d.setMessage("Ничего не найдено");
                else d.setItems(titles.toArray(new String[0]), (x, i) -> open(
                        "https://ru.wikipedia.org/wiki/"
                                + Uri.encode(titles.get(i).replace(' ', '_'))));
                d.show();
            });
        }).start();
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

    // ── FlowLayout ──────────────────────────────────────────

    private static final class FlowLayout extends ViewGroup {
        private final int gx, gy;
        FlowLayout(Context ctx) {
            super(ctx);
            float d = ctx.getResources().getDisplayMetrics().density;
            gx = Math.round(8 * d);
            gy = Math.round(8 * d);
        }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            int width = MeasureSpec.getSize(wSpec);
            int x = 0, y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                if (c.getVisibility() == GONE) continue;
                measureChild(c, wSpec, hSpec);
                int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
                if (x > 0 && x + cw > width) { x = 0; y += rowH + gy; rowH = 0; }
                x += cw + gx;
                rowH = Math.max(rowH, ch);
            }
            setMeasuredDimension(width, resolveSize(y + rowH, hSpec));
        }
        @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
            int width = r - l, x = 0, y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                if (c.getVisibility() == GONE) continue;
                int cw = c.getMeasuredWidth(), chh = c.getMeasuredHeight();
                if (x > 0 && x + cw > width) { x = 0; y += rowH + gy; rowH = 0; }
                c.layout(x, y, x + cw, y + chh);
                x += cw + gx;
                rowH = Math.max(rowH, chh);
            }
        }
    }

    // ── helpers ─────────────────────────────────────────────

    private TextView pill(String text, boolean on, View.OnClickListener a) {
        TextView v = label(text, 13.5f, on ? Color.WHITE : MUTED);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(16), dp(9), dp(16), dp(9));
        GradientDrawable bg = round(on ? BLUE : ELEV, 20);
        if (!on) bg.setStroke(dp(1), LINE);
        v.setBackground(bg);
        v.setOnClickListener(x -> { pulse(v); a.onClick(x); });
        press(v);
        return v;
    }

    private TextView textBtn(String t, View.OnClickListener a) {
        TextView v = label(t, 20, MUTED);
        v.setPadding(dp(10), dp(8), dp(10), dp(8));
        v.setOnClickListener(a);
        return v;
    }

    private EditText field(String text) {
        EditText e = new EditText(activity);
        e.setSingleLine(true);
        e.setHint("Введите запрос…");
        e.setTextSize(16);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setText(text);
        e.setBackgroundColor(Color.TRANSPARENT);
        e.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        e.setOnEditorActionListener((v, a, ev) -> { search(); return true; });
        return e;
    }

    private void section(LinearLayout p, String t) {
        TextView v = label(t, 11.5f, BLUE_SOFT);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setLetterSpacing(0.08f);
        v.setPadding(dp(2), 0, 0, dp(10));
        p.addView(v);
    }

    private LinearLayout col() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    private View gap(int d) {
        View v = new View(activity);
        v.setLayoutParams(lp(dp(d), 1));
        return v;
    }

    private void space(LinearLayout p, int d) {
        p.addView(new View(activity), lp(-1, dp(d)));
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

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, -2, w);
    }

    private String domainOf(String name) {
        return DOMAIN.containsKey(name) ? DOMAIN.get(name) : name.toLowerCase().replace(" ", "") + ".com";
    }

    private String domainOf(String name, String template) {
        if (DOMAIN.containsKey(name)) return DOMAIN.get(name);
        try {
            String h = Uri.parse(template.replace("${q}", "x")).getHost();
            return h == null ? "google.com" : h.replace("www.", "");
        } catch (Exception e) { return "google.com"; }
    }

    private String shortHost(String site) {
        return site == null ? "" : site.replaceFirst("(?i)^www\\.", "");
    }

    private String host(String template) {
        return domainOf("", template);
    }

    private void pop(View v) {
        v.setAlpha(0f);
        v.setScaleX(0.88f);
        v.setScaleY(0.88f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420)
                .setInterpolator(new OvershootInterpolator(1.05f)).start();
    }

    private void slide(View v) {
        v.setAlpha(0f);
        v.setTranslationY(dp(24));
        v.animate().alpha(1f).translationY(0).setDuration(360)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private void fade(View v) {
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(300).start();
    }

    private void pulse(View v) {
        v.animate().cancel();
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 0.92f, 1f),
                ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 0.92f, 1f));
        set.setDuration(170);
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
                view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70).start();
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
