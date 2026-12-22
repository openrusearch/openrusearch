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
    private static final String HOME = "file:///android_asset/start.html";
    private static final String OFFLINE = "file:///android_asset/Nonet.html";
    private static final int PICK_FILE = 1;
    private static final int BAR = Color.parseColor("#14171C");
    private static final int SURFACE = Color.parseColor("#1B1F26");
    private static final int TEXT = Color.parseColor("#E8EBF0");

    private static class Engine {
        String name;
        String template;
    }

    private final List<WebView> tabs = new ArrayList<>();
    private final List<Engine> engines = new ArrayList<>();
    private WebView current;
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
        loadEngines();
        buildInterface();
        restoreTabs();
        if (state == null) openFromIntent(getIntent());
    }

    // ---------- interface: everything sits at the bottom, under the thumb ----------

    private void buildInterface() {
        screen = new FrameLayout(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BAR);

        pages = new FrameLayout(this);
        root.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("Поиск или адрес");
        address.setTextSize(15);
        address.setTextColor(TEXT);
        address.setHintTextColor(Color.parseColor("#8A93A3"));
        address.setSelectAllOnFocus(true);
        address.setPadding(dp(18), 0, dp(18), 0);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setInputType(EditorInfo.TYPE_CLASS_TEXT | EditorInfo.TYPE_TEXT_VARIATION_URI);
        GradientDrawable round = new GradientDrawable();
        round.setColor(SURFACE);
        round.setCornerRadius(dp(22));
        address.setBackground(round);
        address.setOnEditorActionListener((view, action, event) -> {
            current.loadUrl(resolve(address.getText().toString()));
            hideKeyboard();
            return true;
        });
        LinearLayout.LayoutParams addressParams = new LinearLayout.LayoutParams(-1, dp(44));
        addressParams.setMargins(dp(10), dp(6), dp(10), 0);
        root.addView(address, addressParams);

        LinearLayout buttons = new LinearLayout(this);
        buttons.addView(button("‹", "Назад", v -> {
            if (current.canGoBack()) current.goBack();
        }), weight());
        buttons.addView(button("›", "Вперёд", v -> {
            if (current.canGoForward()) current.goForward();
        }), weight());
        buttons.addView(button("⌂", "Домой", v -> current.loadUrl(HOME)), weight());
        tabsButton = button("1", "Вкладки", v -> showTabs());
        buttons.addView(tabsButton, weight());
        buttons.addView(button("⋮", "Меню", v -> showMenu()), weight());
        root.addView(buttons, new LinearLayout.LayoutParams(-1, dp(52)));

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

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, -1, 1);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideKeyboard() {
        address.clearFocus();
        getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(address.getWindowToken(), 0);
    }

    // ---------- tabs ----------

    private WebView newTab(String url) {
        WebView web = new WebView(this);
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
        tabs.add(web);
        pages.addView(web, new FrameLayout.LayoutParams(-1, -1));
        if (url != null) web.loadUrl(url);
        select(web);
        return web;
    }

    private void select(WebView web) {
        current = web;
        for (WebView tab : tabs) tab.setVisibility(tab == web ? View.VISIBLE : View.GONE);
        tabsButton.setText("❐ " + tabs.size());
        progress.setVisibility(View.INVISIBLE);
        showAddress(web.getUrl());
    }

    private void close(WebView web) {
        int index = tabs.indexOf(web);
        if (index < 0) return;
        tabs.remove(index);
        pages.removeView(web);
        web.destroy();
        if (tabs.isEmpty()) newTab(HOME);
        else select(web == current ? tabs.get(Math.max(0, index - 1)) : current);
    }

    private void showTabs() {
        String[] names = new String[tabs.size()];
        for (int i = 0; i < names.length; i++) {
            WebView tab = tabs.get(i);
            String title = tab.getTitle() == null ? "Новая вкладка" : tab.getTitle();
            names[i] = (tab == current ? "● " : "") + title;
        }
        new AlertDialog.Builder(this)
                .setTitle("Вкладки")
                .setItems(names, (d, i) -> select(tabs.get(i)))
                .setPositiveButton("Новая", (d, i) -> newTab(HOME))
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
        if (tabs.isEmpty()) newTab(HOME);
    }

    @Override
    protected void onPause() {
        JSONArray urls = new JSONArray();
        for (WebView tab : tabs) if (tab.getUrl() != null) urls.put(tab.getUrl());
        prefs.edit().putString("tabs", urls.toString()).apply();
        super.onPause();
    }

    // ---------- navigation ----------

    private void showAddress(String url) {
        if (address.hasFocus()) return;
        if (url == null || url.startsWith(HOME)) {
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
        if (text.isEmpty()) return HOME;
        if (text.matches("(?i)^https?://.*")) return text;
        if (text.matches("(?iu)^[a-zа-я0-9-]+(\\.[a-zа-я0-9-]+)+(/\\S*)?$")) {
            return "https://" + text;
        }
        if (engines.isEmpty()) return "https://www.google.com/search?q=" + Uri.encode(text);
        int chosen = Math.min(prefs.getInt("engine", 0), engines.size() - 1);
        return engines.get(chosen).template.replace("${q}", Uri.encode(text));
    }

    // reads the same engines.js the desktop browser uses
    private void loadEngines() {
        try (InputStream in = getAssets().open("engines.js");
             Scanner scanner = new Scanner(in, StandardCharsets.UTF_8.name())) {
            String source = scanner.useDelimiter("\\A").next();
            Pattern line = Pattern.compile("name:'([^']+)'.*url:q => `([^`]+)`");
            Matcher matcher = line.matcher(source);
            while (matcher.find()) {
                Engine engine = new Engine();
                engine.name = matcher.group(1);
                engine.template = matcher.group(2);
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
                if (view == current) showAddress(url);
                if (!reload && url.startsWith("http")) remember("history", view.getTitle(), url);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        WebResourceError error) {
                ConnectivityManager network = getSystemService(ConnectivityManager.class);
                if (request.isForMainFrame() && network.getActiveNetwork() == null) {
                    view.loadUrl(OFFLINE + "?u=" + Uri.encode(request.getUrl().toString()));
                }
            }
        };
    }

    private WebChromeClient chrome() {
        return new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int value) {
                if (view != current) return;
                progress.setProgress(value);
                progress.setVisibility(value < 100 ? View.VISIBLE : View.INVISIBLE);
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean dialog, boolean gesture,
                                          Message result) {
                if (!gesture) return false;
                WebView tab = newTab(null);
                ((WebView.WebViewTransport) result.obj).setWebView(tab);
                result.sendToTarget();
                return true;
            }

            @Override
            public void onCloseWindow(WebView window) {
                close(window);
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
        String[] items = {"Обновить", "Новая вкладка", "Добавить в закладки", "Закладки",
                "История", "Поисковик", "Версия для ПК", "Поделиться", "Загрузки"};
        new AlertDialog.Builder(this).setItems(items, (dialog, which) -> {
            String url = current.getUrl();
            boolean page = url != null && url.startsWith("http");
            switch (which) {
                case 0: current.reload(); break;
                case 1: newTab(HOME); break;
                case 2:
                    if (page) {
                        remember("bookmarks", current.getTitle(), url);
                        toast("Добавлено");
                    }
                    break;
                case 3: showList("bookmarks", "Закладки"); break;
                case 4: showList("history", "История"); break;
                case 5: chooseEngine(); break;
                case 6: toggleDesktop(); break;
                case 7:
                    if (page) {
                        Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, url);
                        startActivity(Intent.createChooser(share, null));
                    }
                    break;
                default:
                    startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
            }
        }).show();
    }

    private void chooseEngine() {
        String[] names = new String[engines.size()];
        for (int i = 0; i < names.length; i++) names[i] = engines.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("Поиск в адресной строке")
                .setSingleChoiceItems(names, prefs.getInt("engine", 0), (dialog, which) -> {
                    prefs.edit().putInt("engine", which).apply();
                    dialog.dismiss();
                })
                .show();
    }

    private void toggleDesktop() {
        WebSettings settings = current.getSettings();
        String normal = WebSettings.getDefaultUserAgent(this);
        boolean desktop = !normal.equals(settings.getUserAgentString());
        settings.setUserAgentString(desktop ? normal
                : normal.replaceAll("\\(Linux;[^)]*\\)", "(X11; Linux x86_64)")
                        .replace(" Mobile", ""));
        current.reload();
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
        else dialog.setItems(names, (d, i) -> current.loadUrl(urls[i]));
        dialog.show();
    }

    private void toast(String message) {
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
        else if (current.canGoBack()) current.goBack();
        else if (tabs.size() > 1) close(current);
        else super.onBackPressed();
    }
}
