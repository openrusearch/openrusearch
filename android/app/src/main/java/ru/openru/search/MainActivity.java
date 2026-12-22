package ru.openru.search;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final String OFFLINE = "file:///android_asset/Nonet.html";
    private static final int PICK_FILE = 1;
    private static final int BAR = Color.parseColor("#0A0E14");
    private static final int SURFACE = Color.parseColor("#121821");
    private static final int TEXT = Color.parseColor("#F2F5F8");

    static class Engine {
        String name;
        String region;
        String template;
    }

    private static class Tab {
        WebView web;
        boolean home = true;
    }

    private final List<Tab> tabs = new ArrayList<>();
    private final List<Engine> engines = new ArrayList<>();
    private Tab current;
    private HomeScreen home;
    private SharedPreferences prefs;

    private LinearLayout root;
    private FrameLayout pages;
    private FrameLayout screen;
    private ProgressBar progress;
    private EditText address;
    private TextView tabsButton;
    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("browser", MODE_PRIVATE);
        CrashReport.install(this);
        loadEngines();
        buildInterface();
        restoreTabs();
        if (state == null) openFromIntent(getIntent());
        CrashReport.showLast(this);
    }

    // ---------- interface: one panel at the top, the page below it ----------

    private void buildInterface() {
        screen = new FrameLayout(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BAR);

        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("Поиск или адрес");
        address.setTextSize(15);
        address.setTextColor(TEXT);
        address.setHintTextColor(Color.parseColor("#8A93A3"));
        address.setSelectAllOnFocus(true);
        address.setPadding(dp(16), 0, dp(16), 0);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setInputType(EditorInfo.TYPE_CLASS_TEXT | EditorInfo.TYPE_TEXT_VARIATION_URI);
        GradientDrawable round = new GradientDrawable();
        round.setColor(SURFACE);
        round.setCornerRadius(dp(22));
        address.setBackground(round);
        address.setOnEditorActionListener((view, action, event) -> {
            open(resolve(address.getText().toString()));
            return true;
        });

        LinearLayout panel = new LinearLayout(this);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(2), dp(6), dp(2), dp(6));
        panel.addView(button("‹", "Назад", v -> back()), new LinearLayout.LayoutParams(dp(38), -1));
        panel.addView(address, new LinearLayout.LayoutParams(0, dp(44), 1));
        panel.addView(button("⌂", "Домой", v -> showHome()),
                new LinearLayout.LayoutParams(dp(40), -1));
        tabsButton = button("1", "Вкладки", v -> showTabs());
        panel.addView(tabsButton, new LinearLayout.LayoutParams(dp(46), -1));
        panel.addView(button("⋮", "Меню", v -> showMenu()),
                new LinearLayout.LayoutParams(dp(36), -1));
        root.addView(panel, new LinearLayout.LayoutParams(-1, dp(56)));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        pages = new FrameLayout(this);
        root.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1));
        home = new HomeScreen(this);
        pages.addView(home.view(), new FrameLayout.LayoutParams(-1, -1));

        screen.addView(root);
        setContentView(screen);
    }

    private TextView button(String label, String description, View.OnClickListener action) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setContentDescription(description);
        view.setTextSize(24);
        view.setTextColor(TEXT);
        view.setGravity(Gravity.CENTER);
        view.setOnClickListener(action);
        return view;
    }

    int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    void hideKeyboard() {
        View focused = getCurrentFocus();
        if (focused == null) focused = address;
        getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(focused.getWindowToken(), 0);
        focused.clearFocus();
    }

    // ---------- tabs ----------

    private Tab newTab(String url) {
        Tab tab = new Tab();
        WebView web = new WebView(this);
        tab.web = web;
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setSupportMultipleWindows(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        web.setWebViewClient(client());
        web.setWebChromeClient(chrome());
        web.setDownloadListener((link, agent, disposition, mime, length) ->
                download(link, agent, disposition, mime));
        tabs.add(tab);
        pages.addView(web, new FrameLayout.LayoutParams(-1, -1));
        if (url != null && !url.isEmpty()) {
            tab.home = false;
            web.loadUrl(url);
        }
        select(tab);
        return tab;
    }

    private void select(Tab tab) {
        current = tab;
        for (Tab other : tabs) {
            other.web.setVisibility(other == tab && !tab.home ? View.VISIBLE : View.GONE);
        }
        home.view().setVisibility(tab.home ? View.VISIBLE : View.GONE);
        if (tab.home) home.refresh();
        tabsButton.setText("❐" + tabs.size());
        progress.setVisibility(View.INVISIBLE);
        address.clearFocus();
        showAddress(tab.home ? null : tab.web.getUrl());
    }

    /** Loads a page in the current tab. */
    void open(String url) {
        hideKeyboard();
        if (url == null || url.isEmpty()) {
            showHome();
            return;
        }
        current.web.loadUrl(url);
        current.home = false;
        select(current);
        showAddress(url);
    }

    private void showHome() {
        hideKeyboard();
        current.web.stopLoading();
        current.home = true;
        select(current);
    }

    private void back() {
        if (current.home) return;
        if (current.web.canGoBack()) current.web.goBack();
        else showHome();
    }

    private void close(Tab tab) {
        int index = tabs.indexOf(tab);
        if (index < 0) return;
        tabs.remove(index);
        pages.removeView(tab.web);
        tab.web.destroy();
        if (tabs.isEmpty()) newTab(null);
        else select(tab == current ? tabs.get(Math.max(0, index - 1)) : current);
    }

    private void showTabs() {
        String[] names = new String[tabs.size()];
        for (int i = 0; i < names.length; i++) {
            Tab tab = tabs.get(i);
            String title = tab.home || tab.web.getTitle() == null
                    ? "Главная" : tab.web.getTitle();
            names[i] = (tab == current ? "● " : "") + title;
        }
        new AlertDialog.Builder(this)
                .setTitle("Вкладки")
                .setItems(names, (d, i) -> select(tabs.get(i)))
                .setPositiveButton("Новая", (d, i) -> newTab(null))
                .setNegativeButton("Закрыть текущую", (d, i) -> close(current))
                .show();
    }

    private void restoreTabs() {
        try {
            JSONArray saved = new JSONArray(prefs.getString("tabs", "[]"));
            for (int i = 0; i < saved.length(); i++) newTab(saved.getString(i));
        } catch (JSONException ignored) {
            // damaged data: start with a clean tab
        }
        if (tabs.isEmpty()) newTab(null);
    }

    @Override
    protected void onPause() {
        JSONArray urls = new JSONArray();
        for (Tab tab : tabs) {
            String url = tab.home ? "" : tab.web.getUrl();
            if (url != null && !url.startsWith("file:")) urls.put(url);
        }
        prefs.edit().putString("tabs", urls.toString()).apply();
        super.onPause();
    }

    // ---------- navigation ----------

    private void showAddress(String url) {
        if (address.hasFocus()) return;
        if (url == null) {
            address.setText("");
        } else if (url.startsWith(OFFLINE)) {
            String target = Uri.parse(url).getQueryParameter("u");
            address.setText(target == null ? "" : target);
        } else {
            address.setText(url);
        }
    }

    private String resolve(String input) {
        String text = input.trim();
        if (text.isEmpty()) return "";
        if (text.matches("(?i)^https?://.*")) return text;
        if (text.matches("(?iu)^[a-zа-я0-9-]+(\\.[a-zа-я0-9-]+)+(/\\S*)?$")) {
            return "https://" + text;
        }
        return searchUrl(text);
    }

    String searchUrl(String query) {
        Engine engine = engine();
        String template = engine == null
                ? "https://www.google.com/search?q=${q}" : engine.template;
        return template.replace("${q}", Uri.encode(query));
    }

    Engine engine() {
        if (engines.isEmpty()) return null;
        return engines.get(Math.min(prefs.getInt("engine", 0), engines.size() - 1));
    }

    List<Engine> engines() {
        return engines;
    }

    void chooseEngine(int index) {
        prefs.edit().putInt("engine", index).apply();
    }

    // reads the same engines.js the desktop browser uses
    private void loadEngines() {
        try (InputStream in = getAssets().open("engines.js");
             Scanner scanner = new Scanner(in, StandardCharsets.UTF_8.name())) {
            String source = scanner.useDelimiter("\\A").next();
            Pattern line = Pattern.compile(
                    "name:'([^']+)',\\s*region:'([^']+)'.*url:q => `([^`]+)`");
            Matcher matcher = line.matcher(source);
            while (matcher.find()) {
                Engine engine = new Engine();
                engine.name = matcher.group(1);
                engine.region = matcher.group(2);
                engine.template = matcher.group(3);
                engines.add(engine);
            }
        } catch (IOException ignored) {
            // resolve() falls back to Google
        }
    }

    private WebViewClient client() {
        return new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme() == null ? "" : uri.getScheme();
                if (scheme.equals("http") || scheme.equals("https") || scheme.equals("file")) {
                    return false;
                }
                if (request.hasGesture()) openExternal(uri);
                return true;
            }

            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean reload) {
                if (view == current.web && !current.home) showAddress(url);
                if (!reload && url.startsWith("http")) remember("history", view.getTitle(), url);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        WebResourceError error) {
                if (!request.isForMainFrame()) return;
                boolean offline = false;
                try {
                    ConnectivityManager network = getSystemService(ConnectivityManager.class);
                    offline = network == null || network.getActiveNetwork() == null;
                } catch (SecurityException ignored) {
                    // ACCESS_NETWORK_STATE missing — still show offline page on main-frame error
                    offline = true;
                }
                if (offline) {
                    view.loadUrl(OFFLINE + "?u=" + Uri.encode(request.getUrl().toString()));
                }
            }
        };
    }

    private WebChromeClient chrome() {
        return new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int value) {
                if (view != current.web || current.home) return;
                progress.setProgress(value);
                progress.setVisibility(value < 100 ? View.VISIBLE : View.INVISIBLE);
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean dialog, boolean gesture,
                                          Message result) {
                if (!gesture) return false;
                Tab tab = newTab(null);
                tab.home = false;
                select(tab);
                ((WebView.WebViewTransport) result.obj).setWebView(tab.web);
                result.sendToTarget();
                return true;
            }

            @Override
            public void onCloseWindow(WebView window) {
                for (Tab tab : new ArrayList<>(tabs)) {
                    if (tab.web == window) close(tab);
                }
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreenView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullscreenView = view;
                fullscreenCallback = callback;
                root.setVisibility(View.GONE);
                view.setBackgroundColor(Color.BLACK);
                screen.addView(view, new ViewGroup.LayoutParams(-1, -1));
                getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }

            @Override
            public void onHideCustomView() {
                leaveFullscreen();
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), PICK_FILE);
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        };
    }

    private void leaveFullscreen() {
        if (fullscreenView == null) return;
        screen.removeView(fullscreenView);
        fullscreenView = null;
        root.setVisibility(View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(0);
        fullscreenCallback.onCustomViewHidden();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request == PICK_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(
                    WebChromeClient.FileChooserParams.parseResult(result, data));
            fileCallback = null;
        }
    }

    private void openExternal(Uri uri) {
        try {
            Intent intent;
            if ("intent".equals(uri.getScheme())) {
                intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
                intent.addCategory(Intent.CATEGORY_BROWSABLE);
                intent.setComponent(null);
                intent.setSelector(null);
            } else {
                intent = new Intent(Intent.ACTION_VIEW, uri);
            }
            startActivity(intent);
        } catch (Exception e) {
            toast("Нет приложения для этой ссылки");
        }
    }

    private void download(String url, String agent, String disposition, String mime) {
        if (!url.startsWith("http")) {
            toast("Этот файл скачать нельзя");
            return;
        }
        String name = URLUtil.guessFileName(url, disposition, mime);
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
        String cookies = CookieManager.getInstance().getCookie(url);
        if (cookies != null) request.addRequestHeader("Cookie", cookies);
        request.addRequestHeader("User-Agent", agent);
        request.setMimeType(mime);
        request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
        getSystemService(DownloadManager.class).enqueue(request);
        toast("Скачивается: " + name);
    }

    // ---------- menu, bookmarks, history ----------

    private void showMenu() {
        String[] items = {"Вперёд", "Обновить", "Новая вкладка", "Добавить в закладки",
                "Закладки", "История", "Версия для ПК", "Поделиться", "Загрузки", "Настройки"};
        new AlertDialog.Builder(this).setItems(items, (dialog, which) -> {
            String url = current.home ? null : current.web.getUrl();
            boolean page = url != null && url.startsWith("http");
            switch (which) {
                case 0:
                    if (current.home && current.web.getUrl() != null) {
                        current.home = false;
                        select(current);
                    } else if (current.web.canGoForward()) {
                        current.web.goForward();
                    }
                    break;
                case 1:
                    if (current.home) home.refresh();
                    else current.web.reload();
                    break;
                case 2: newTab(null); break;
                case 3:
                    if (page) {
                        remember("bookmarks", current.web.getTitle(), url);
                        toast("Добавлено");
                    }
                    break;
                case 4: showList("bookmarks", "Закладки"); break;
                case 5: showList("history", "История"); break;
                case 6: toggleDesktop(); break;
                case 7:
                    if (page) {
                        Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, url);
                        startActivity(Intent.createChooser(share, null));
                    }
                    break;
                case 8:
                    startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
                    break;
                case 9:
                    if (home != null) home.openSettings();
                    break;
            }
        }).show();
    }

    private void toggleDesktop() {
        WebSettings settings = current.web.getSettings();
        String normal = WebSettings.getDefaultUserAgent(this);
        boolean desktop = !normal.equals(settings.getUserAgentString());
        settings.setUserAgentString(desktop ? normal
                : normal.replaceAll("\\(Linux;[^)]*\\)", "(X11; Linux x86_64)")
                        .replace(" Mobile", ""));
        if (!current.home) current.web.reload();
        toast(desktop ? "Мобильная версия" : "Версия для ПК");
    }

    private JSONArray saved(String key) {
        try {
            return new JSONArray(prefs.getString(key, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void remember(String key, String title, String url) {
        try {
            JSONArray old = saved(key);
            JSONArray updated = new JSONArray();
            updated.put(new JSONObject().put("t", title == null ? url : title).put("u", url));
            for (int i = 0; i < old.length() && updated.length() < 200; i++) {
                JSONObject item = old.getJSONObject(i);
                if (!url.equals(item.getString("u"))) updated.put(item);
            }
            prefs.edit().putString(key, updated.toString()).apply();
        } catch (JSONException ignored) {
            // skip a damaged entry
        }
    }

    private void showList(String key, String title) {
        JSONArray list = saved(key);
        String[] names = new String[list.length()];
        String[] urls = new String[list.length()];
        for (int i = 0; i < names.length; i++) {
            JSONObject item = list.optJSONObject(i);
            names[i] = item.optString("t");
            urls[i] = item.optString("u");
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setNegativeButton("Очистить всё", (d, i) -> prefs.edit().remove(key).apply())
                .setPositiveButton("Закрыть", null);
        if (names.length == 0) dialog.setMessage("Пока пусто");
        else dialog.setItems(names, (d, i) -> open(urls[i]));
        dialog.show();
    }

    void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    // ---------- system ----------

    private void openFromIntent(Intent intent) {
        Uri data = intent.getData();
        if (Intent.ACTION_VIEW.equals(intent.getAction()) && data != null
                && data.toString().startsWith("http")) {
            newTab(data.toString());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        openFromIntent(intent);
    }

    @Override
    public void onBackPressed() {
        if (fullscreenView != null) leaveFullscreen();
        else if (!current.home) back();
        else if (tabs.size() > 1) close(current);
        else super.onBackPressed();
    }
}
