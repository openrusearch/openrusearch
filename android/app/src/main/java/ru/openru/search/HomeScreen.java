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
import android.widget.GridLayout;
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

/**
 * Fully redesigned start screen — teal accent, grid of mono icons,
 * white-circle blue magnifier logo, custom assets, motion.
 */
final class HomeScreen {

    private static final int BG = Color.parseColor("#07090C");
    private static final int CARD = Color.parseColor("#12161C");
    private static final int ELEV = Color.parseColor("#1A2029");
    private static final int LINE = Color.parseColor("#2A3340");
    private static final int TEXT = Color.parseColor("#F2F5F8");
    private static final int MUTED = Color.parseColor("#7E8A9A");
    private static final int ACCENT = Color.parseColor("#00C9A7");
    private static final int ACCENT_DIM = Color.parseColor("#009E84");

    private static final String[][] AI = {
            {"ChatGPT", "ic_chatgpt", "https://chatgpt.com/?q=${q}"},
            {"Google AI", "ic_googleai", "https://www.google.com/search?udm=50&q=${q}"},
            {"Claude", "ic_claude", "https://claude.ai/new?q=${q}"},
            {"Gemini", "ic_gemini", "https://gemini.google.com/app"},
            {"Copilot", "ic_copilot", "https://copilot.microsoft.com/?q=${q}"},
            {"Grok", "ic_grok", "https://grok.com/?q=${q}"},
            {"DeepSeek", "ic_deepseek", "https://chat.deepseek.com/"},
            {"Le Chat", "ic_lechat", "https://chat.mistral.ai/chat?q=${q}"},
            {"Алиса", "ic_alice", "https://alice.yandex.ru/"},
            {"GigaChat", "ic_gigachat", "https://giga.chat/"},
    };

    private static final Map<String, String> ICON = new HashMap<>();
    static {
        ICON.put("Google", "ic_google");
        ICON.put("Bing", "ic_bing");
        ICON.put("DuckDuckGo", "ic_duck");
        ICON.put("Brave Search", "ic_brave");
        ICON.put("Startpage", "ic_startpage");
        ICON.put("Mojeek", "ic_mojeek");
        ICON.put("Kagi", "ic_kagi");
        ICON.put("Yahoo", "ic_yahoo");
        ICON.put("Яндекс", "ic_yandex");
        ICON.put("Mail.ru", "ic_mailru");
        ICON.put("Rambler", "ic_rambler");
        ICON.put("Gogo.ru", "ic_gogo");
        ICON.put("Qwant", "ic_qwant");
        ICON.put("Ecosia", "ic_ecosia");
        ICON.put("Swisscows", "ic_swisscows");
        ICON.put("Baidu", "ic_baidu");
        ICON.put("Naver", "ic_naver");
        ICON.put("Sogou", "ic_sogou");
        ICON.put("Coc Coc", "ic_coccoc");
    }

    private static final Map<String, Bitmap> MEM = new HashMap<>();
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
        scroll.addView(root, new ViewGroup.LayoutParams(-1, -2));
        // warm icon cache on background
        new Thread(this::preloadIcons).start();
    }

    View view() { return scroll; }

    void refresh() {
        String keep = query == null ? "" : query.getText().toString();
        root.removeAllViews();
        stagger = 0;

        // ── top brand block ─────────────────────────────────
        LinearLayout hero = new LinearLayout(activity);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(24), dp(36), dp(24), dp(8));

        ImageView logo = new ImageView(activity);
        logo.setAdjustViewBounds(true);
        Bitmap logoBmp = assetBitmap("branding/logo.png");
        if (logoBmp != null) logo.setImageBitmap(logoBmp);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(72), dp(72));
        logoLp.gravity = Gravity.CENTER_HORIZONTAL;
        hero.addView(logo, logoLp);

        TextView title = label("Open Ru Search", 26, TEXT);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(14), 0, 0);
        hero.addView(title);

        TextView sub = label("Один запрос — любой поисковик или ИИ", 13, MUTED);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(4), 0, 0);
        hero.addView(sub);

        root.addView(hero);
        popIn(logo, 0);
        popIn(title, 40);
        popIn(sub, 70);

        // ── floating search card ────────────────────────────
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable cardBg = round(CARD, 22);
        cardBg.setStroke(dp(1), LINE);
        card.setBackground(cardBg);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.setMargins(dp(16), dp(18), dp(16), 0);
        root.addView(card, cardLp);
        slideUp(card, 60);

        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);

        query = new EditText(activity);
        query.setSingleLine(true);
        query.setHint("Что ищем?");
        query.setTextSize(16);
        query.setTextColor(TEXT);
        query.setHintTextColor(MUTED);
        query.setText(keep);
        query.setBackgroundColor(Color.TRANSPARENT);
        query.setPadding(dp(8), dp(10), dp(8), dp(10));
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v, a, e) -> { search(); return true; });
        searchRow.addView(query, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView go = label("→", 20, Color.BLACK);
        go.setGravity(Gravity.CENTER);
        go.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable goBg = round(ACCENT, 16);
        go.setBackground(goBg);
        go.setOnClickListener(v -> { pulse(go); search(); });
        press(go);
        searchRow.addView(go);
        card.addView(searchRow);

        // pinned under search inside same card
        LinearLayout pins = new LinearLayout(activity);
        pins.setOrientation(LinearLayout.HORIZONTAL);
        pins.setPadding(0, dp(10), 0, 0);
        JSONArray list = pinned();
        for (int i = 0; i < list.length(); i++) {
            int idx = i;
            String site = list.optString(i);
            TextView p = smallChip(shortHost(site), v -> open("https://" + site));
            p.setOnLongClickListener(v -> {
                new AlertDialog.Builder(activity)
                        .setMessage("Открепить " + site + "?")
                        .setPositiveButton("Открепить", (d, w) -> {
                            JSONArray u = pinned();
                            u.remove(idx);
                            prefs.edit().putString("pinned", u.toString()).apply();
                            refresh();
                        })
                        .setNegativeButton("Отмена", null).show();
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(6);
            pins.addView(p, lp);
        }
        pins.addView(smallChip("+", v -> addPinned()));
        HorizontalScrollView pinScroll = new HorizontalScrollView(activity);
        pinScroll.setHorizontalScrollBarEnabled(false);
        pinScroll.addView(pins);
        card.addView(pinScroll);

        // ── modes + regions ─────────────────────────────────
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(20), dp(16), dp(40));
        root.addView(body);

        LinearLayout modes = new LinearLayout(activity);
        modes.setGravity(Gravity.CENTER);
        modes.addView(seg("Поиск", !wiki, v -> setWiki(false)));
        View sp = new View(activity);
        sp.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
        modes.addView(sp);
        modes.addView(seg("Википоиск", wiki, v -> setWiki(true)));
        body.addView(modes);
        slideUp(modes, 100);

        space(body, 14);
        buildRegions(body);
        space(body, 22);

        // ── engines grid ────────────────────────────────────
        section(body, "ПОИСКОВИКИ");
        GridLayout engGrid = grid(4);
        int n = 0;
        for (int i = 0; i < activity.engines().size(); i++) {
            MainActivity.Engine e = activity.engines().get(i);
            if (!"Все".equals(region) && !region.equals(e.region)) continue;
            final MainActivity.Engine eng = e;
            final int index = i;
            String ic = ICON.containsKey(e.name) ? ICON.get(e.name) : "ic_bing";
            View cell = iconCell(e.name, ic, v -> {
                activity.chooseEngine(index);
                searchWith(eng);
            });
            engGrid.addView(cell, cellParams());
            staggerIn(cell, n++);
        }
        body.addView(engGrid);
        space(body, 24);

        // ── AI grid ─────────────────────────────────────────
        section(body, "НЕЙРОСЕТИ");
        GridLayout aiGrid = grid(4);
        n = 0;
        for (String[] a : AI) {
            View cell = iconCell(a[0], a[1], v -> searchAi(a[2]));
            aiGrid.addView(cell, cellParams());
            staggerIn(cell, n++);
        }
        body.addView(aiGrid);
        space(body, 22);

        buildHistory(body);

        TextView tip = label("Вкладки · загрузки · меню — в панели сверху", 12, MUTED);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, dp(20), 0, 0);
        body.addView(tip);
    }

    // ── icon cell (app-launcher style) ──────────────────────

    private View iconCell(String name, String iconKey, View.OnClickListener action) {
        LinearLayout cell = new LinearLayout(activity);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(6), dp(10), dp(6), dp(10));
        cell.setClickable(true);
        cell.setFocusable(true);
        cell.setOnClickListener(v -> { pulse(cell); action.onClick(v); });
        press(cell);

        ImageView icon = new ImageView(activity);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap bmp = assetBitmap("icons/" + iconKey + ".png");
        if (bmp != null) icon.setImageBitmap(bmp);
        else {
            GradientDrawable ph = round(ELEV, 16);
            icon.setBackground(ph);
        }
        cell.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView label = label(trim(name, 10), 11, MUTED);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, dp(6), 0, 0);
        cell.addView(label);
        return cell;
    }

    private GridLayout grid(int cols) {
        GridLayout g = new GridLayout(activity);
        g.setColumnCount(cols);
        g.setUseDefaultMargins(false);
        return g;
    }

    private GridLayout.LayoutParams cellParams() {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = 0;
        p.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        return p;
    }

    // ── assets ──────────────────────────────────────────────

    private Bitmap assetBitmap(String path) {
        synchronized (MEM) {
            if (MEM.containsKey(path)) return MEM.get(path);
        }
        try (InputStream in = activity.getAssets().open(path)) {
            Bitmap b = BitmapFactory.decodeStream(in);
            synchronized (MEM) { MEM.put(path, b); }
            return b;
        } catch (IOException e) {
            return null;
        }
    }

    private void preloadIcons() {
        try {
            String[] files = activity.getAssets().list("icons");
            if (files == null) return;
            for (String f : files) {
                assetBitmap("icons/" + f);
            }
            assetBitmap("branding/logo.png");
        } catch (IOException ignored) {
        }
    }

    // ── regions / history ───────────────────────────────────

    private void buildRegions(LinearLayout parent) {
        Set<String> regions = new LinkedHashSet<>();
        regions.add("Все");
        for (MainActivity.Engine e : activity.engines()) {
            if (e.region != null && !e.region.isEmpty()) regions.add(e.region);
        }
        LinearLayout row = new LinearLayout(activity);
        for (String r : regions) {
            TextView chip = seg(r, r.equals(region), v -> { region = r; refresh(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            row.addView(chip, lp);
        }
        HorizontalScrollView sc = new HorizontalScrollView(activity);
        sc.setHorizontalScrollBarEnabled(false);
        sc.addView(row);
        parent.addView(sc);
        slideUp(sc, 120);
    }

    private void buildHistory(LinearLayout parent) {
        try {
            JSONArray h = new JSONArray(prefs.getString("history", "[]"));
            if (h.length() == 0) return;
            section(parent, "ИСТОРИЯ");
            LinearLayout row = new LinearLayout(activity);
            for (int i = 0; i < Math.min(h.length(), 10); i++) {
                String item = h.optString(i);
                TextView chip = smallChip(item, v -> {
                    query.setText(item);
                    query.setSelection(item.length());
                    search();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.rightMargin = dp(6);
                row.addView(chip, lp);
            }
            HorizontalScrollView sc = new HorizontalScrollView(activity);
            sc.setHorizontalScrollBarEnabled(false);
            sc.addView(row);
            parent.addView(sc);
        } catch (JSONException ignored) {
        }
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
                c.setRequestProperty("User-Agent", "OpenRuSearch/1.2");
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

    // ── UI helpers + animations ─────────────────────────────

    private TextView seg(String text, boolean on, View.OnClickListener a) {
        TextView v = label(text, 13.5f, on ? Color.BLACK : MUTED);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(18), dp(10), dp(18), dp(10));
        v.setBackground(round(on ? ACCENT : ELEV, 20));
        if (!on) {
            GradientDrawable g = round(ELEV, 20);
            g.setStroke(dp(1), LINE);
            v.setBackground(g);
        }
        v.setOnClickListener(x -> { pulse(v); a.onClick(x); });
        press(v);
        return v;
    }

    private TextView smallChip(String text, View.OnClickListener a) {
        TextView v = label(text, 12, TEXT);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(12), dp(7), dp(12), dp(7));
        GradientDrawable g = round(ELEV, 14);
        g.setStroke(dp(1), LINE);
        v.setBackground(g);
        v.setOnClickListener(x -> { pulse(v); a.onClick(x); });
        press(v);
        return v;
    }

    private void section(LinearLayout p, String title) {
        TextView t = label(title, 11, ACCENT);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.12f);
        t.setPadding(dp(2), 0, 0, dp(10));
        p.addView(t);
    }

    private void space(LinearLayout p, int d) {
        p.addView(new View(activity), new LinearLayout.LayoutParams(-1, dp(d)));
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

    private String shortHost(String site) {
        return site == null ? "" : site.replaceFirst("(?i)^www\\.", "");
    }

    private String trim(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private void popIn(View v, int delay) {
        v.setAlpha(0f);
        v.setScaleX(0.85f);
        v.setScaleY(0.85f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(delay)
                .setDuration(380).setInterpolator(new OvershootInterpolator(1.1f)).start();
    }

    private void slideUp(View v, int delay) {
        v.setAlpha(0f);
        v.setTranslationY(dp(18));
        v.animate().alpha(1f).translationY(0).setStartDelay(delay)
                .setDuration(340).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void staggerIn(View v, int i) {
        v.setAlpha(0f);
        v.setTranslationY(dp(16));
        v.setScaleX(0.9f);
        v.setScaleY(0.9f);
        v.animate().alpha(1f).translationY(0).scaleX(1f).scaleY(1f)
                .setStartDelay(140 + i * 35L).setDuration(300)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private void pulse(View v) {
        v.animate().cancel();
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 0.9f, 1f),
                ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 0.9f, 1f));
        set.setDuration(180);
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
                view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(70).start();
            else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL)
                view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
            return false;
        });
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
