package de.adolar.songsterhost;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String PREFS = "adolar-host";
    private static final String LEGACY_PREFS = "songster-host";
    private static final String LEGACY_KEY_SERVER_URL = "server-url";
    private static final String GAME_SONGSTER = "songster";
    private static final String GAME_BLOEKI = "bloeki";
    private static final String KEY_SONGSTER_SERVER_URL = "songster-server-url";
    private static final String KEY_BLOEKI_SERVER_URL = "bloeki-server-url";

    private SharedPreferences prefs;
    private WebView webView;
    private boolean bloekiFullscreen;

    private void updateFullscreen(boolean active) {
        if (!active && !bloekiFullscreen) return;
        bloekiFullscreen = active;
        getWindow().getDecorView().setSystemUiVisibility(active
            ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
              | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
              | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            : View.SYSTEM_UI_FLAG_VISIBLE);
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && bloekiFullscreen) updateFullscreen(true);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        migrateLegacySongsterUrl();
        showGamePicker();
    }

    private void migrateLegacySongsterUrl() {
        SharedPreferences legacyPrefs = getSharedPreferences(LEGACY_PREFS, MODE_PRIVATE);
        String legacyUrl = legacyPrefs.getString(LEGACY_KEY_SERVER_URL, "");
        String existingSongsterUrl = prefs.getString(KEY_SONGSTER_SERVER_URL, "");
        if (legacyUrl != null && !legacyUrl.trim().isEmpty() && (existingSongsterUrl == null || existingSongsterUrl.trim().isEmpty())) {
            prefs.edit().putString(KEY_SONGSTER_SERVER_URL, legacyUrl).apply();
        }
    }

    private String serverUrlKey(String game) {
        return GAME_BLOEKI.equals(game) ? KEY_BLOEKI_SERVER_URL : KEY_SONGSTER_SERVER_URL;
    }

    private String gameTitle(String game) {
        return GAME_BLOEKI.equals(game) ? "blöki" : "Songster";
    }

    private String gameExampleUrl(String game) {
        return GAME_BLOEKI.equals(game) ? "https://bloeki.example.de" : "https://songster.example.de";
    }

    private TextView createText(String text, int color, float textSize) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(textSize);
        return view;
    }

    private Button createButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(20);
        button.setAllCaps(false);
        button.setPadding(16, 12, 16, 12);
        return button;
    }

    private LinearLayout createRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(64, 56, 64, 56);
        root.setBackgroundColor(Color.rgb(9, 13, 31));
        return root;
    }

    private void showGamePicker() {
        updateFullscreen(false);
        webView = null;
        LinearLayout root = createRoot();

        TextView title = createText("Adolar Host", Color.WHITE, 34);
        root.addView(title);

        TextView hint = createText("Was soll dieses Anzeigegerät hosten?", Color.rgb(190, 198, 220), 19);
        hint.setPadding(0, 20, 0, 20);
        root.addView(hint);

        Button songster = createButton("Songster");
        songster.setOnClickListener((View view) -> selectGame(GAME_SONGSTER));
        root.addView(songster);

        Button bloeki = createButton("blöki");
        bloeki.setOnClickListener((View view) -> selectGame(GAME_BLOEKI));
        root.addView(bloeki);

        TextView footer = createText("Menü öffnet diese Auswahl jederzeit erneut.", Color.rgb(150, 160, 185), 14);
        footer.setPadding(0, 24, 0, 0);
        root.addView(footer);

        if (BuildConfig.DEMO_MODE) {
            TextView demoHint = createText(
                    "Demo-Modus: fester Demo-Server, keine eigene URL nötig.",
                    Color.rgb(255, 210, 120), 14);
            demoHint.setPadding(0, 8, 0, 0);
            root.addView(demoHint);
        }

        setContentView(root);
    }

    private void selectGame(String game) {
        if (BuildConfig.DEMO_MODE) {
            // Demo builds never read/write a server URL - the whole point is
            // that a demo device can't be pointed at an arbitrary (or a real
            // production) server. See docs/demo.md.
            showHostApp(game, demoServerUrl(game));
            return;
        }
        String serverUrl = prefs.getString(serverUrlKey(game), "");
        if (serverUrl == null || serverUrl.trim().isEmpty()) {
            showSetup(game, "");
        } else {
            showHostApp(game, serverUrl);
        }
    }

    private String demoServerUrl(String game) {
        return GAME_BLOEKI.equals(game) ? BuildConfig.DEMO_BLOEKI_URL : BuildConfig.DEMO_SONGSTER_URL;
    }

    private void showSetup(String game, String initialUrl) {
        updateFullscreen(false);
        webView = null;
        LinearLayout root = createRoot();

        String titleText = gameTitle(game) + " Host";
        TextView title = createText(titleText, Color.WHITE, 32);
        root.addView(title);

        TextView hint = createText(gameTitle(game) + "-URL eingeben. Die App lädt danach automatisch den Hostmodus.", Color.rgb(190, 198, 220), 18);
        hint.setPadding(0, 20, 0, 20);
        root.addView(hint);

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(initialUrl);
        input.setHint(gameExampleUrl(game));
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.rgb(150, 160, 185));
        input.setTextSize(20);
        input.setSelectAllOnFocus(true);
        root.addView(input);

        Button connect = createButton("Verbinden");
        connect.setOnClickListener((View view) -> {
            String normalized = normalizeServerUrl(input.getText().toString());
            if (!normalized.isEmpty()) {
                prefs.edit().putString(serverUrlKey(game), normalized).apply();
                showHostApp(game, normalized);
            }
        });
        root.addView(connect);

        Button back = createButton("Andere App wählen");
        back.setOnClickListener((View view) -> showGamePicker());
        root.addView(back);

        setContentView(root);
        input.requestFocus();
    }

    private void showHostApp(String game, String serverUrl) {
        updateFullscreen(GAME_BLOEKI.equals(game));
        webView = new WebView(this);
        webView.setBackgroundColor(Color.BLACK);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        setContentView(BuildConfig.DEMO_MODE ? withDemoBadge(webView) : webView);
        webView.requestFocus();
        webView.loadUrl(serverUrl + "/host-app");
    }

    /** Wraps the WebView with a small "DEMO" badge in the corner - the host
     * display has no HTML of its own to inject a banner into (unlike a demo
     * web app), so this is a native overlay instead. */
    private View withDemoBadge(WebView content) {
        FrameLayout frame = new FrameLayout(this);
        frame.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        TextView badge = createText("DEMO", Color.WHITE, 14);
        badge.setBackgroundColor(Color.argb(170, 0, 0, 0));
        badge.setPadding(24, 8, 24, 8);
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        badgeParams.gravity = Gravity.TOP | Gravity.END;
        badgeParams.setMargins(0, 24, 24, 0);
        frame.addView(badge, badgeParams);

        return frame;
    }

    private String normalizeServerUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) return "";
        if (!value.startsWith("http://") && !value.startsWith("https://")) value = "https://" + value;
        while (value.endsWith("/")) value = value.substring(0, value.length() - 1);
        return value;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showGamePicker();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && webView != null && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && webView != null) {
            showGamePicker();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
