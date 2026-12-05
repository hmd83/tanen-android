package eu.tanen.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import eu.tanen.app.i18n.I18n;
import eu.tanen.app.model.Models;
import eu.tanen.app.net.TanenApiClient;
import eu.tanen.app.net.TlsEngine;
import eu.tanen.app.store.LocalStore;
import eu.tanen.app.ui.BrandMarkView;
import eu.tanen.app.ui.HivesPanel;
import eu.tanen.app.ui.InspectPanel;
import eu.tanen.app.ui.SettingsPanel;
import eu.tanen.app.ui.Theme;
import eu.tanen.app.ui.WeightPanel;

public class MainActivity extends Activity {

    public interface TlsResultCallback {
        void onResult(Models.TlsDiagnostic diag);
    }

    private LocalStore store;
    private TanenApiClient api;
    private final ExecutorService bg = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // App state
    private int activeTab = 0; // 0=hives, 1=weight, 2=inspect, 3=settings
    private int refreshSeq = 0;
    private boolean refreshingUi = false;
    private boolean lastNetworkOnline = false;
    private List<Models.Apiary> apiaries = new ArrayList<Models.Apiary>();
    private List<Models.HiveItem> hives = new ArrayList<Models.HiveItem>();
    private List<Models.DeviceItem> devices = new ArrayList<Models.DeviceItem>();
    private Models.ChecklistSpec checklist;
    private Models.HiveItem selectedHive;
    private Models.DeviceItem selectedDevice;
    private Models.SensorSnapshot currentSnapshot;
    private Models.SensorSeries currentSeries;
    private List<Models.InspectionSummary> hiveInspections = new ArrayList<Models.InspectionSummary>();

    // Views
    private FrameLayout windowFrame;
    private LinearLayout rootLayout;
    private LinearLayout appBar;
    private LinearLayout loginOuter;
    private int insetTop = 0;
    private int insetBottom = 0;
    private int insetLeft = 0;
    private int insetRight = 0;
    private int insetImeBottom = 0;
    private TextView statusPillTv;
    private Button refreshAppBtn;
    private TextView bannerTv;
    private FrameLayout contentFrame;
    private LinearLayout tabBarLayout;
    private View[] tabContainers = new View[4];
    private Button[] tabButtons = new Button[4];
    private View[] tabIndicators = new View[4];

    // Zero-animation instant hint popup overlay
    private FrameLayout hintOverlay;
    private TextView hintTitleTv;
    private TextView hintBodyTv;

    // Panels
    private HivesPanel hivesPanel;
    private WeightPanel weightPanel;
    private InspectPanel inspectPanel;
    private SettingsPanel settingsPanel;

    // Login screen widgets
    private ScrollView loginScroll;
    private EditText loginServerEt;
    private EditText loginEmailEt;
    private EditText loginPassEt;
    private Button loginSubmitBtn;
    private EditText loginPubCodeEt;
    private LinearLayout loginTlsDiagBox;
    private TextView loginTlsDiagHeaderTv;
    private TextView loginTlsDiagTv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = TanenApp.getStore();
        api = new TanenApiClient(store);
        I18n.setLang(store.getLang());

        // Load cached data immediately for instant first frame
        apiaries = api.getCachedLocations();
        hives = api.getCachedHives();
        devices = api.getCachedDevices();
        checklist = api.getCachedChecklist();
        reconcileLocationNames();
        for (Models.HiveItem h : hives) {
            Models.DeviceItem dev = findDeviceForHive(h);
            if (dev != null) h.snapshot = api.getCachedLastValues(dev.id);
        }
        restoreSelection();

        rebuildRootUi();
        if (isSignedInOrPublic()) {
            showWorkspace();
            refreshAllData(false);
        } else {
            showLogin();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        // Preserve live panel & form state across Fire HD 8 Portrait <-> Landscape rotation
        String loginSrv = loginServerEt != null ? loginServerEt.getText().toString() : "";
        String loginEm = loginEmailEt != null ? loginEmailEt.getText().toString() : "";
        String loginPw = loginPassEt != null ? loginPassEt.getText().toString() : "";
        String loginPub = loginPubCodeEt != null ? loginPubCodeEt.getText().toString() : "";

        String wInterval = weightPanel != null ? weightPanel.getCurrentInterval() : "day";
        int wIndex = weightPanel != null ? weightPanel.getCurrentIndex() : 0;
        boolean wTemp = weightPanel != null && weightPanel.isShowTemp();
        InspectPanel.FormState iState = inspectPanel != null ? inspectPanel.saveState() : null;

        rebuildRootUi();

        if (loginServerEt != null && loginSrv.length() > 0) loginServerEt.setText(loginSrv);
        if (loginEmailEt != null && loginEm.length() > 0) loginEmailEt.setText(loginEm);
        if (loginPassEt != null && loginPw.length() > 0) loginPassEt.setText(loginPw);
        if (loginPubCodeEt != null && loginPub.length() > 0) loginPubCodeEt.setText(loginPub);
        if (weightPanel != null) weightPanel.restoreState(wInterval, wIndex, wTemp);
        if (inspectPanel != null && iState != null) inspectPanel.restoreState(iState);

        if (isSignedInOrPublic()) {
            showWorkspace();
        } else {
            showLogin();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isSignedInOrPublic() && activeTab == 0 && hivesPanel != null) {
            rerenderHives();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Theme.setHintHandler(null);
        bg.shutdownNow();
    }

    @Override
    public void onBackPressed() {
        if (hintOverlay != null && hintOverlay.getVisibility() == View.VISIBLE) {
            hintOverlay.setVisibility(View.GONE);
            return;
        }
        super.onBackPressed();
    }

    public LocalStore getStore() {
        return store;
    }

    public List<Models.HiveItem> getHives() {
        return hives;
    }

    public List<Models.DeviceItem> getDevices() {
        return devices;
    }

    public Models.HiveItem getSelectedHive() {
        return selectedHive;
    }

    public Models.ChecklistSpec getChecklist() {
        return checklist;
    }

    public List<Models.InspectionSummary> getHiveInspections() {
        return hiveInspections;
    }

    public boolean isPublicDashboardMode() {
        return store.getUser() == null && store.getPublicDashboardCode().length() > 0;
    }

    private boolean isSignedInOrPublic() {
        return store.getUser() != null || store.getPublicDashboardCode().length() > 0;
    }

    private void rebuildRootUi() {
        rootLayout = new LinearLayout(this);
        rootLayout.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Theme.BG);

        DisplayMetrics dmUi = getResources().getDisplayMetrics();
        int screenWidthDp = Math.round(dmUi.widthPixels / dmUi.density);
        boolean compactPhone = screenWidthDp < 480;

        // --- Compact AppBar calibrated for Phones & Tablets (API 21-36) ---
        appBar = new LinearLayout(this);
        appBar.setOrientation(LinearLayout.VERTICAL);
        appBar.setBackgroundColor(Theme.SURFACE);
        int ph = Theme.dp(this, compactPhone ? 8 : 10);
        int pv = Theme.dp(this, 6);
        appBar.setPadding(ph, pv + insetTop, ph, pv);

        BrandMarkView mark = new BrandMarkView(this);
        mark.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(this, 36), Theme.dp(this, 36)));

        TextView brandTv = Theme.label(this, I18n.t("app_title"), compactPhone ? 19 : 21, Theme.TEXT, true);
        brandTv.setSingleLine(true);
        brandTv.setEllipsize(TextUtils.TruncateAt.END);
        brandTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        int barBtnH = Theme.dp(this, 42);
        statusPillTv = Theme.label(this, "", compactPhone ? 13 : 15, Theme.DIM, true);
        statusPillTv.setSingleLine(true);
        statusPillTv.setPadding(Theme.dp(this, compactPhone ? 8 : 10), Theme.dp(this, 4), Theme.dp(this, compactPhone ? 8 : 10), Theme.dp(this, 4));
        statusPillTv.setMinHeight(barBtnH);
        statusPillTv.setGravity(Gravity.CENTER);
        statusPillTv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (store.getPendingCount() > 0) syncPendingInspections();
                else if (isSignedInOrPublic()) refreshAllData(true);
            }
        });

        refreshAppBtn = Theme.softBtn(this, compactPhone ? "↻" : I18n.t("refresh"));
        refreshAppBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, compactPhone ? 18 : 15);
        refreshAppBtn.setMinHeight(barBtnH);
        refreshAppBtn.setMinimumHeight(barBtnH);
        if (compactPhone) {
            refreshAppBtn.setMinWidth(barBtnH);
            refreshAppBtn.setMinimumWidth(barBtnH);
            refreshAppBtn.setPadding(0, 0, 0, 0);
            refreshAppBtn.setLayoutParams(new LinearLayout.LayoutParams(barBtnH, barBtnH));
            Theme.attachHint(refreshAppBtn, I18n.t("refresh"), I18n.t("refresh"));
        } else {
            refreshAppBtn.setPadding(Theme.dp(this, 10), Theme.dp(this, 4), Theme.dp(this, 10), Theme.dp(this, 4));
        }
        refreshAppBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (isSignedInOrPublic()) refreshAllData(true);
            }
        });

        Button appHelpBtn = Theme.helpBtn(this, I18n.t("app_title"), "");
        appHelpBtn.setMinHeight(barBtnH);
        appHelpBtn.setMinimumHeight(barBtnH);
        appHelpBtn.setMinWidth(barBtnH);
        appHelpBtn.setMinimumWidth(barBtnH);
        appHelpBtn.setLayoutParams(new LinearLayout.LayoutParams(barBtnH, barBtnH));
        appHelpBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showCurrentScreenHelp();
            }
        });

        Button langBtn = Theme.outlineBtn(this, I18n.getLang().toUpperCase(java.util.Locale.US) + " ▼");
        langBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        langBtn.setMinHeight(barBtnH);
        langBtn.setMinimumHeight(barBtnH);
        langBtn.setPadding(Theme.dp(this, 8), Theme.dp(this, 4), Theme.dp(this, 8), Theme.dp(this, 4));
        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openLangPicker();
            }
        });

        appBar.addView(Theme.row(this, compactPhone ? 5 : 8, mark, brandTv, statusPillTv, refreshAppBtn, appHelpBtn, langBtn));

        View appBarBorder = new View(this);
        appBarBorder.setBackgroundColor(Theme.BORDER_STRONG);

        // --- Inline Banner ---
        bannerTv = Theme.label(this, "", 17, Theme.TEXT, true);
        int bp = Theme.dp(this, 12);
        bannerTv.setPadding(bp, Theme.dp(this, 8), bp, Theme.dp(this, 8));
        bannerTv.setVisibility(View.GONE);
        bannerTv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                bannerTv.setVisibility(View.GONE);
            }
        });

        // --- Content Frame ---
        contentFrame = new FrameLayout(this);
        contentFrame.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // --- Bottom TabBar (>= 50dp = 67px touch target at tvdpi) ---
        tabBarLayout = new LinearLayout(this);
        tabBarLayout.setOrientation(LinearLayout.VERTICAL);
        tabBarLayout.setBackgroundColor(Theme.SURFACE);

        View tabBorder = new View(this);
        tabBorder.setBackgroundColor(Theme.BORDER_STRONG);
        tabBarLayout.addView(tabBorder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 2)));

        DisplayMetrics dmTabs = getResources().getDisplayMetrics();
        int tabWidthDp = Math.round(dmTabs.widthPixels / dmTabs.density);
        int tabSp = tabWidthDp < 440 ? 12 : (tabWidthDp < 720 ? 15 : 18);
        float[] compactTabWeights = {0.86f, 0.96f, 1.08f, 1.26f};
        String[] tabKeys = {"tab_hives", "tab_weight", "tab_inspect", "tab_settings"};
        View[] tabCols = new View[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            float colW = tabWidthDp < 480 ? compactTabWeights[i] : 1f;
            col.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 50), colW));

            View ind = new View(this);
            ind.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 4)));
            tabIndicators[i] = ind;

            Button b = new Button(this);
            Theme.flatBtn(b);
            b.setText(I18n.t(tabKeys[i]));
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, tabSp);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setSingleLine(true);
            b.setMaxLines(1);
            b.setIncludeFontPadding(false);
            b.setEllipsize(TextUtils.TruncateAt.END);
            b.setBackgroundColor(Color.TRANSPARENT);
            b.setGravity(Gravity.CENTER);
            b.setPadding(Theme.dp(this, 2), 0, Theme.dp(this, 2), 0);
            b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    switchTab(idx);
                }
            });
            tabButtons[i] = b;

            col.addView(ind);
            col.addView(b);
            tabContainers[i] = col;
            tabCols[i] = col;
        }
        tabBarLayout.addView(Theme.row(this, 0, tabCols));

        rootLayout.addView(appBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rootLayout.addView(appBarBorder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 2)));
        rootLayout.addView(bannerTv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rootLayout.addView(contentFrame);
        rootLayout.addView(tabBarLayout, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // --- Window Frame + Instant Zero-Animation Hint Overlay ---
        windowFrame = new FrameLayout(this);
        windowFrame.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        windowFrame.addView(rootLayout, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (Build.VERSION.SDK_INT >= 21) {
            windowFrame.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    if (Build.VERSION.SDK_INT >= 30) {
                        Api30InsetsHelper.extract(insets, MainActivity.this);
                    } else {
                        insetTop = insets.getSystemWindowInsetTop();
                        insetBottom = insets.getSystemWindowInsetBottom();
                        insetLeft = insets.getSystemWindowInsetLeft();
                        insetRight = insets.getSystemWindowInsetRight();
                        insetImeBottom = 0;
                    }
                    applyInsetsToViews();
                    return insets;
                }
            });
        }

        hintOverlay = new FrameLayout(this);
        hintOverlay.setBackgroundColor(0x660C1017);
        hintOverlay.setVisibility(View.GONE);
        hintOverlay.setClickable(true);
        hintOverlay.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                hintOverlay.setVisibility(View.GONE);
            }
        });

        LinearLayout hintCard = Theme.card(this);
        hintCard.setBackgroundDrawable(Theme.box(this, Theme.SURFACE, Theme.BLUE, 3, 18));
        hintCard.setClickable(true);
        hintTitleTv = Theme.label(this, "", 20, Theme.BLUE_INK, true);
        hintCard.addView(hintTitleTv);

        hintBodyTv = Theme.label(this, "", 18, Theme.TEXT, false);
        hintCard.addView(hintBodyTv, Theme.lpMatchWrap(this, 10));

        Button closeHintBtn = Theme.outlineBtn(this, I18n.t("close_hint"));
        closeHintBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                hintOverlay.setVisibility(View.GONE);
            }
        });
        hintCard.addView(closeHintBtn, Theme.lpMatchWrap(this, 14));

        int maxCardW = Math.min(Theme.dp(this, 560), getResources().getDisplayMetrics().widthPixels - Theme.dp(this, 32));
        FrameLayout.LayoutParams cardCenterLp = new FrameLayout.LayoutParams(maxCardW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        hintOverlay.addView(hintCard, cardCenterLp);
        windowFrame.addView(hintOverlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        Theme.setHintHandler(new Theme.HintHandler() {
            @Override public void onShowHint(String title, String body) {
                if (hintOverlay == null) return;
                hintTitleTv.setText(title);
                hintBodyTv.setText(body);
                hintOverlay.setVisibility(View.VISIBLE);
            }
        });

        setContentView(windowFrame);
        configureSystemBars();
        buildPanels();
        buildLoginView();
        applyInsetsToViews();
        if (Build.VERSION.SDK_INT >= 21) {
            windowFrame.requestApplyInsets();
        }
        updateStatusPill();
    }

    @SuppressWarnings("deprecation")
    private void configureSystemBars() {
        Window w = getWindow();
        if (w == null) return;
        if (Build.VERSION.SDK_INT >= 30) {
            Api30InsetsHelper.configure(w);
        } else if (Build.VERSION.SDK_INT >= 21) {
            w.setStatusBarColor(Theme.SURFACE);
            w.setNavigationBarColor(Theme.SURFACE);
            int flags = 0;
            if (Build.VERSION.SDK_INT >= 23) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            if (flags != 0) {
                w.getDecorView().setSystemUiVisibility(flags);
            }
        }
    }

    private void applyInsetsToViews() {
        if (rootLayout != null) {
            rootLayout.setPadding(insetLeft, 0, insetRight, insetImeBottom);
        }
        if (appBar != null) {
            DisplayMetrics dmUi = getResources().getDisplayMetrics();
            boolean compactPhone = Math.round(dmUi.widthPixels / dmUi.density) < 480;
            int ph = Theme.dp(this, compactPhone ? 8 : 10);
            int pv = Theme.dp(this, 6);
            appBar.setPadding(ph, pv + insetTop, ph, pv);
        }
        if (tabBarLayout != null) {
            tabBarLayout.setPadding(0, 0, 0, insetImeBottom > 0 ? 0 : insetBottom);
        }
        if (loginOuter != null) {
            int pad = Theme.dp(this, 12);
            loginOuter.setPadding(pad, pad, pad, pad + insetBottom);
        }
    }

    private static final class Api30InsetsHelper {
        static void configure(Window w) {
            w.getDecorView();
            w.setDecorFitsSystemWindows(false);
            if (Build.VERSION.SDK_INT < 35) {
                w.setStatusBarColor(Color.TRANSPARENT);
                w.setNavigationBarColor(Color.TRANSPARENT);
            }
            WindowInsetsController ctrl = w.getInsetsController();
            if (ctrl != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ctrl.setSystemBarsAppearance(mask, mask);
            }
        }

        static void extract(WindowInsets insets, MainActivity act) {
            Insets sys = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsets.Type.ime());
            act.insetTop = sys.top;
            act.insetBottom = sys.bottom;
            act.insetLeft = sys.left;
            act.insetRight = sys.right;
            act.insetImeBottom = Math.max(0, ime.bottom - sys.bottom);
        }
    }

    private void showCurrentScreenHelp() {
        String tipSuffix = I18n.t("hint_hold_tip");
        if (tabBarLayout == null || tabBarLayout.getVisibility() != View.VISIBLE) {
            Theme.showHint(I18n.t("login_title"), I18n.t("hint_login") + tipSuffix);
            return;
        }
        if (activeTab == 0) Theme.showHint(I18n.t("hives_title"), I18n.t("hint_hives") + tipSuffix);
        else if (activeTab == 1) Theme.showHint(I18n.t("weight_title"), I18n.t("hint_weight") + tipSuffix);
        else if (activeTab == 2) Theme.showHint(I18n.t("tab_inspect"), I18n.t("hint_inspect") + tipSuffix);
        else Theme.showHint(I18n.t("settings_title"), I18n.t("hint_settings") + tipSuffix);
    }

    private void buildPanels() {
        hivesPanel = new HivesPanel(this);
        weightPanel = new WeightPanel(this);
        inspectPanel = new InspectPanel(this);
        settingsPanel = new SettingsPanel(this);
    }

    private void buildLoginView() {
        loginScroll = new ScrollView(this);
        loginScroll.setFillViewport(true);
        loginScroll.setBackgroundColor(Theme.BG);

        loginOuter = new LinearLayout(this);
        loginOuter.setOrientation(LinearLayout.VERTICAL);
        loginOuter.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Theme.dp(this, 12);
        loginOuter.setPadding(pad, pad, pad, pad + insetBottom);

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        int cardW = Math.min(Theme.dp(this, 680), dm.widthPixels - Theme.dp(this, 24));
        LinearLayout card = Theme.compactCard(this);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(cardW, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.gravity = Gravity.CENTER_HORIZONTAL;

        // Row 1: Server URL + TLS 1.3 test button (stacked on <500dp portrait phones so full HTTPS URL shows clearly)
        loginServerEt = Theme.input(this, LocalStore.DEFAULT_SERVER, true, false);
        if (widthDp < 500) loginServerEt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        loginServerEt.setText(store.getServerUrl());
        Theme.attachHint(loginServerEt, I18n.t("server_url"), I18n.t("hint_server"));

        Button tlsTestBtn = Theme.softBtn(this, I18n.t("test_tls"));
        tlsTestBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, widthDp < 480 ? 15 : 17);
        tlsTestBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!store.setServerUrl(loginServerEt.getText().toString())) {
                    loginTlsDiagBox.setVisibility(View.VISIBLE);
                    loginTlsDiagBox.setBackgroundDrawable(Theme.box(MainActivity.this, Theme.RED_SOFT, Theme.RED, 2, 12));
                    loginTlsDiagHeaderTv.setTextColor(Theme.RED_INK);
                    loginTlsDiagHeaderTv.setText(I18n.t("tls_fail"));
                    loginTlsDiagTv.setTextColor(Theme.RED_INK);
                    loginTlsDiagTv.setText(I18n.t("err_https_required"));
                    return;
                }
                loginTlsDiagBox.setVisibility(View.VISIBLE);
                loginTlsDiagBox.setBackgroundDrawable(Theme.box(MainActivity.this, Theme.SURFACE_2, Theme.BORDER, 2, 12));
                loginTlsDiagHeaderTv.setTextColor(Theme.DIM);
                loginTlsDiagHeaderTv.setText(I18n.t("testing_tls"));
                loginTlsDiagTv.setText("");
                runTlsCheck(new TlsResultCallback() {
                    @Override public void onResult(Models.TlsDiagnostic d) {
                        if (d.success) {
                            loginTlsDiagBox.setBackgroundDrawable(Theme.box(MainActivity.this, Theme.GREEN_SOFT, Theme.GREEN, 2, 12));
                            loginTlsDiagHeaderTv.setTextColor(Theme.GREEN_INK);
                            loginTlsDiagHeaderTv.setText(I18n.t("tls_ok"));
                            loginTlsDiagTv.setTextColor(Theme.GREEN_INK);
                            loginTlsDiagTv.setText(Theme.ltr("URL: " + d.url + "\nProtocol: " + d.protocol
                                    + "\nCipher: " + d.cipherSuite + "\nHTTP: " + d.httpCode
                                    + " · " + d.elapsedMs + " ms\nIssuer: " + d.peerIssuer));
                        } else {
                            loginTlsDiagBox.setBackgroundDrawable(Theme.box(MainActivity.this, Theme.RED_SOFT, Theme.RED, 2, 12));
                            loginTlsDiagHeaderTv.setTextColor(Theme.RED_INK);
                            loginTlsDiagHeaderTv.setText(I18n.t("tls_fail"));
                            loginTlsDiagTv.setTextColor(Theme.RED_INK);
                            loginTlsDiagTv.setText(Theme.ltr(d.error));
                        }
                    }
                });
            }
        });
        if (widthDp < 500) {
            card.addView(loginServerEt, Theme.lpMatchWrap(this, 0));
            card.addView(tlsTestBtn, Theme.lpMatchWrap(this, 8));
        } else {
            loginServerEt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(Theme.row(this, 8, loginServerEt, tlsTestBtn), Theme.lpMatchWrap(this, 0));
        }

        // Row 2: Email + Password
        loginEmailEt = Theme.input(this, I18n.t("email"), true, false);
        loginEmailEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        loginEmailEt.setText(store.getLastEmail());

        loginPassEt = Theme.input(this, I18n.t("password"), true, false);
        loginPassEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        if (widthDp >= 560) {
            loginEmailEt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
            loginPassEt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(Theme.row(this, 8, loginEmailEt, loginPassEt), Theme.lpMatchWrap(this, 10));
        } else {
            card.addView(loginEmailEt, Theme.lpMatchWrap(this, 10));
            card.addView(loginPassEt, Theme.lpMatchWrap(this, 10));
        }

        // Row 3: Sign in button (anti-tapjacking protected)
        loginSubmitBtn = Theme.primaryPill(this, I18n.t("sign_in"));
        loginSubmitBtn.setFilterTouchesWhenObscured(true);
        loginSubmitBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                attemptLogin();
            }
        });
        card.addView(loginSubmitBtn, Theme.lpMatchWrap(this, 10));

        // Row 4: Public code + open button + help button
        loginPubCodeEt = Theme.input(this, I18n.t("public_code_hint"), true, false);
        loginPubCodeEt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Theme.attachHint(loginPubCodeEt, I18n.t("public_code_title"), I18n.t("hint_public_code"));

        Button pubBtn = Theme.outlineBtn(this, I18n.t("open_public_dashboard"));
        pubBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, widthDp < 480 ? 15 : 17);
        pubBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                attemptPublicDashboard();
            }
        });

        Button loginHelpBtn = Theme.helpBtn(this, I18n.t("login_title"), I18n.t("hint_login") + I18n.t("hint_hold_tip"));
        card.addView(Theme.row(this, 8, loginPubCodeEt, pubBtn, loginHelpBtn), Theme.lpMatchWrap(this, 10));

        loginTlsDiagBox = Theme.softBox(this, Theme.SURFACE_2, Theme.BORDER);
        loginTlsDiagBox.setVisibility(View.GONE);
        loginTlsDiagHeaderTv = Theme.label(this, "", 17, Theme.GREEN_INK, true);
        loginTlsDiagTv = Theme.mono(this, "", 15, Theme.DIM, false);
        loginTlsDiagTv.setGravity(Gravity.LEFT);
        loginTlsDiagBox.addView(loginTlsDiagHeaderTv);
        loginTlsDiagBox.addView(loginTlsDiagTv, Theme.lpMatchWrap(this, 4));
        card.addView(loginTlsDiagBox, Theme.lpMatchWrap(this, 10));

        loginOuter.addView(card, cardLp);
        loginScroll.addView(loginOuter, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void clearAllRefreshing() {
        refreshingUi = false;
        if (hivesPanel != null) hivesPanel.setRefreshing(false);
        if (weightPanel != null) weightPanel.setRefreshing(false);
        if (inspectPanel != null) inspectPanel.setRefreshing(false);
        if (settingsPanel != null) settingsPanel.setRefreshing(false);
    }

    private void syncActiveTabRefreshing(boolean active) {
        refreshingUi = active;
        if (hivesPanel != null) hivesPanel.setRefreshing(active && activeTab == 0);
        if (weightPanel != null) weightPanel.setRefreshing(active && activeTab == 1);
        if (inspectPanel != null) inspectPanel.setRefreshing(active && activeTab == 2);
        if (settingsPanel != null) settingsPanel.setRefreshing(active && activeTab == 3);
    }

    private void showLogin() {
        clearAllRefreshing();
        refreshAppBtn.setVisibility(View.GONE);
        tabBarLayout.setVisibility(View.GONE);
        contentFrame.removeAllViews();
        contentFrame.addView(loginScroll);
    }

    private void showWorkspace() {
        refreshAppBtn.setVisibility(View.VISIBLE);
        tabBarLayout.setVisibility(View.VISIBLE);
        switchTab(activeTab);
    }

    private void switchTab(int tab) {
        activeTab = tab;
        contentFrame.removeAllViews();
        View target = tab == 0 ? hivesPanel.getView()
                : (tab == 1 ? weightPanel.getView()
                : (tab == 2 ? inspectPanel.getView() : settingsPanel.getView()));
        contentFrame.addView(target);

        for (int i = 0; i < 4; i++) {
            boolean active = (i == tab);
            tabContainers[i].setBackgroundColor(active ? Theme.ACCENT_SOFT : Theme.SURFACE);
            tabIndicators[i].setBackgroundColor(active ? Theme.ACCENT_EDGE : Theme.SURFACE);
            tabButtons[i].setTextColor(active ? Theme.TEXT : Theme.DIM);
        }

        if (tab == 0) rerenderHives();
        else if (tab == 1) rerenderWeight();
        else if (tab == 2) inspectPanel.render();
        else if (tab == 3) settingsPanel.render();

        if (refreshingUi) {
            syncActiveTabRefreshing(true);
        }
    }

    private void updateStatusPill() {
        int pend = store.getPendingCount();
        if (pend > 0) {
            statusPillTv.setText(I18n.t("pending_sync_pill") + pend);
            statusPillTv.setTextColor(Theme.ACCENT_INK);
            Theme.setBgKeepPadding(statusPillTv, Theme.box(this, Theme.ACCENT_SOFT, Theme.ACCENT_EDGE, 2, 999));
            Theme.attachHint(statusPillTv, I18n.t("pending_badge"), I18n.t("saved_offline"));
        } else if (lastNetworkOnline) {
            boolean https = store.getServerUrl().startsWith("https://");
            statusPillTv.setText(I18n.t(https ? "online_tls" : "online_http"));
            statusPillTv.setTextColor(Theme.GREEN_INK);
            Theme.setBgKeepPadding(statusPillTv, Theme.box(this, Theme.GREEN_SOFT, Theme.GREEN, 2, 999));
            Theme.attachHint(statusPillTv, statusPillTv.getText().toString(), I18n.t("hint_status_online") + "\n" + store.getServerUrl());
        } else {
            statusPillTv.setText(I18n.t("offline_mode"));
            statusPillTv.setTextColor(Theme.DIM);
            Theme.setBgKeepPadding(statusPillTv, Theme.box(this, Theme.SURFACE_2, Theme.BORDER, 2, 999));
            Theme.attachHint(statusPillTv, I18n.t("offline_mode"), I18n.t("hint_status_offline"));
        }
    }

    public void showBanner(final String msg, final int bg, final int fg, final int border) {
        mainHandler.post(new Runnable() {
            @Override public void run() {
                bannerTv.setText(msg);
                bannerTv.setTextColor(fg);
                Theme.setBgKeepPadding(bannerTv, Theme.box(MainActivity.this, bg, border, 2, 0));
                bannerTv.setVisibility(View.VISIBLE);
            }
        });
    }

    public void hideBanner() {
        bannerTv.setVisibility(View.GONE);
    }

    // --- Language Switching ---

    private void openLangPicker() {
        final String[] codes = {"ar", "de", "en"};
        final String[] labels = {"العربية (RTL)", "Deutsch", "English"};
        new AlertDialog.Builder(this)
                .setTitle("Language / اللغة")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        switchLanguage(codes[which]);
                    }
                }).show();
    }

    public void switchLanguage(String lang) {
        I18n.setLang(lang);
        store.setLang(lang);
        String wInterval = weightPanel != null ? weightPanel.getCurrentInterval() : "day";
        int wIndex = weightPanel != null ? weightPanel.getCurrentIndex() : 0;
        boolean wTemp = weightPanel != null && weightPanel.isShowTemp();
        InspectPanel.FormState iState = inspectPanel != null ? inspectPanel.saveState() : null;

        rebuildRootUi();
        if (weightPanel != null) weightPanel.restoreState(wInterval, wIndex, wTemp);
        if (inspectPanel != null && iState != null) inspectPanel.restoreState(iState);

        if (isSignedInOrPublic()) {
            showWorkspace();
            refreshAllData(false);
        } else {
            showLogin();
        }
    }

    public void updateServerUrl(String url) {
        if (!store.setServerUrl(url)) {
            showBanner(I18n.t("err_https_required"), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
            return;
        }
        updateStatusPill();
        showBanner("OK: " + store.getServerUrl(), Theme.GREEN_SOFT, Theme.GREEN_INK, Theme.GREEN);
    }

    public void signOut() {
        clearAllRefreshing();
        store.clearSession();
        store.clearAllCaches();
        apiaries.clear();
        hives.clear();
        devices.clear();
        checklist = null;
        selectedHive = null;
        selectedDevice = null;
        currentSnapshot = null;
        currentSeries = null;
        hiveInspections.clear();
        lastNetworkOnline = false;
        activeTab = 0;
        rebuildRootUi();
        showLogin();
    }

    // --- Authentication & Public Dashboard ---

    private void attemptLogin() {
        final String srv = loginServerEt.getText().toString().trim();
        final String em = loginEmailEt.getText().toString().trim();
        final String pw = loginPassEt.getText().toString();
        if (em.length() == 0 || pw.length() == 0) {
            showBanner(I18n.t("err_empty_credentials"), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
            return;
        }
        if (!store.setServerUrl(srv)) {
            showBanner(I18n.t("err_https_required"), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
            return;
        }
        loginSubmitBtn.setEnabled(false);
        loginSubmitBtn.setText(I18n.t("signing_in"));
        hideBanner();

        bg.execute(new Runnable() {
            @Override public void run() {
                try {
                    api.login(em, pw);
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            lastNetworkOnline = true;
                            loginSubmitBtn.setEnabled(true);
                            loginSubmitBtn.setText(I18n.t("sign_in"));
                            activeTab = 0;
                            showWorkspace();
                            refreshAllData(true);
                        }
                    });
                } catch (final TanenApiClient.ApiException e) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            loginSubmitBtn.setEnabled(true);
                            loginSubmitBtn.setText(I18n.t("sign_in"));
                            showBanner(e.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                        }
                    });
                }
            }
        });
    }

    private void attemptPublicDashboard() {
        final String srv = loginServerEt.getText().toString().trim();
        final String code = loginPubCodeEt.getText().toString().trim();
        if (code.length() < 4) return;
        if (!store.setServerUrl(srv)) {
            showBanner(I18n.t("err_https_required"), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
            return;
        }
        store.setPublicDashboardCode(code);
        hideBanner();
        activeTab = 0;
        showWorkspace();
        refreshAllData(true);
    }

    public void runTlsCheck(final TlsResultCallback cb) {
        final String url = store.getServerUrl() + "/api/sensors/measurement_types";
        bg.execute(new Runnable() {
            @Override public void run() {
                final Models.TlsDiagnostic d = TlsEngine.testConnection(url);
                mainHandler.post(new Runnable() {
                    @Override public void run() {
                        if (d.success) lastNetworkOnline = true;
                        updateStatusPill();
                        cb.onResult(d);
                    }
                });
            }
        });
    }

    // --- Data Syncing ---

    public void onPullRefresh(int tab) {
        if (!isSignedInOrPublic()) {
            clearAllRefreshing();
            return;
        }
        if (tab == 1 && (selectedDevice != null || (isPublicDashboardMode() && selectedHive != null))) {
            final int seq = ++refreshSeq;
            syncActiveTabRefreshing(true);
            loadWeightMeasurements(weightPanel.getCurrentInterval(), weightPanel.getCurrentIndex(), true, new Runnable() {
                @Override public void run() {
                    if (seq == refreshSeq) clearAllRefreshing();
                }
            });
        } else if (tab == 2 && inspectPanel != null && inspectPanel.isShowingHistory()
                && selectedHive != null && !isPublicDashboardMode()) {
            final int seq = ++refreshSeq;
            syncActiveTabRefreshing(true);
            loadHiveInspections(true, new Runnable() {
                @Override public void run() {
                    if (seq == refreshSeq) clearAllRefreshing();
                }
            });
        } else {
            refreshAllData(true);
        }
    }

    public void refreshAllData(final boolean notifyOnSuccess) {
        final int seq = notifyOnSuccess ? ++refreshSeq : refreshSeq;
        if (notifyOnSuccess) {
            syncActiveTabRefreshing(true);
        }
        final Runnable finishSpinner = notifyOnSuccess ? new Runnable() {
            @Override public void run() {
                if (seq == refreshSeq) clearAllRefreshing();
            }
        } : null;

        bg.execute(new Runnable() {
            @Override public void run() {
                try {
                    if (isPublicDashboardMode()) {
                        try {
                            List<Models.HiveItem> pubHives = api.fetchPublicDashboardHives(store.getPublicDashboardCode());
                            hives = pubHives;
                            apiaries.clear();
                            devices.clear();
                            lastNetworkOnline = true;
                            ensureSelectedTarget();
                            mainHandler.post(new Runnable() {
                                @Override public void run() {
                                    updateStatusPill();
                                    rerenderAllVisible();
                                    if (notifyOnSuccess) hideBanner();
                                    boolean chainedWeight = selectedHive != null && activeTab == 1;
                                    if (selectedHive != null) {
                                        loadWeightMeasurements(weightPanel.getCurrentInterval(),
                                                weightPanel.getCurrentIndex(), false,
                                                chainedWeight ? finishSpinner : null);
                                    }
                                    if (!chainedWeight && finishSpinner != null) {
                                        finishSpinner.run();
                                    }
                                }
                            });
                        } catch (final TanenApiClient.ApiException e) {
                            lastNetworkOnline = false;
                            mainHandler.post(new Runnable() {
                                @Override public void run() {
                                    updateStatusPill();
                                    showBanner(e.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                                    if (finishSpinner != null) finishSpinner.run();
                                }
                            });
                        }
                        return;
                    }

                    boolean anyNetError = false;
                    try {
                        apiaries = api.fetchLocations(true);
                        hives = api.fetchHives(true);
                        devices = api.fetchDevices(true);
                        checklist = api.fetchDefaultChecklist(true);
                        lastNetworkOnline = true;

                        for (Models.HiveItem h : hives) {
                            Models.DeviceItem dev = findDeviceForHive(h);
                            if (dev != null) {
                                try {
                                    h.snapshot = api.fetchLastValues(dev.id, true);
                                } catch (Throwable ignored) {
                                    h.snapshot = api.getCachedLastValues(dev.id);
                                }
                            }
                        }
                    } catch (TanenApiClient.ApiException e) {
                        anyNetError = e.networkError;
                        lastNetworkOnline = false;
                        apiaries = api.getCachedLocations();
                        hives = api.getCachedHives();
                        devices = api.getCachedDevices();
                        checklist = api.getCachedChecklist();
                        for (Models.HiveItem h : hives) {
                            Models.DeviceItem dev = findDeviceForHive(h);
                            if (dev != null) h.snapshot = api.getCachedLastValues(dev.id);
                        }
                    }

                    reconcileLocationNames();
                    ensureSelectedTarget();

                    final boolean offlineNotice = anyNetError;
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            updateStatusPill();
                            rerenderAllVisible();
                            if (offlineNotice) {
                                showBanner(I18n.t("err_network"), Theme.ACCENT_SOFT, Theme.ACCENT_INK, Theme.ACCENT_EDGE);
                            } else if (notifyOnSuccess) {
                                hideBanner();
                            }
                            boolean chainedWeight = (selectedDevice != null && activeTab == 1);
                            boolean chainedInspections = (!chainedWeight && selectedHive != null
                                    && activeTab == 2 && inspectPanel != null && inspectPanel.isShowingHistory());
                            if (selectedDevice != null) {
                                loadWeightMeasurements(weightPanel.getCurrentInterval(), weightPanel.getCurrentIndex(),
                                        false, chainedWeight ? finishSpinner : null);
                            }
                            if (selectedHive != null) {
                                loadHiveInspections(false, chainedInspections ? finishSpinner : null);
                            }
                            if (!chainedWeight && !chainedInspections && finishSpinner != null) {
                                finishSpinner.run();
                            }
                        }
                    });
                } catch (final Throwable t) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            updateStatusPill();
                            if (finishSpinner != null) finishSpinner.run();
                        }
                    });
                }
            }
        });
    }

    public void prefetchAllOffline() {
        bg.execute(new Runnable() {
            @Override public void run() {
                try {
                    apiaries = api.fetchLocations(false);
                    hives = api.fetchHives(false);
                    devices = api.fetchDevices(false);
                    checklist = api.fetchDefaultChecklist(false);
                    reconcileLocationNames();
                    for (Models.DeviceItem d : devices) {
                        try {
                            api.fetchLastValues(d.id, false);
                            api.fetchMeasurements(d.id, "day", 0, false);
                            api.fetchMeasurements(d.id, "week", 0, false);
                        } catch (Throwable ignored) {}
                    }
                    for (Models.HiveItem h : hives) {
                        try { api.fetchHiveInspections(h.id, false); } catch (Throwable ignored) {}
                    }
                    lastNetworkOnline = true;
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            updateStatusPill();
                            rerenderAllVisible();
                            showBanner(I18n.t("prefetch_ok"), Theme.GREEN_SOFT, Theme.GREEN_INK, Theme.GREEN);
                        }
                    });
                } catch (final TanenApiClient.ApiException e) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            showBanner(e.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                        }
                    });
                }
            }
        });
    }

    private void reconcileLocationNames() {
        if (apiaries == null || apiaries.isEmpty()) return;
        Map<Integer, String> locById = new HashMap<Integer, String>();
        for (Models.Apiary a : apiaries) {
            if (a != null && a.name != null && a.name.length() > 0) {
                locById.put(a.id, a.name);
            }
        }
        Map<Integer, String> hiveLocById = new HashMap<Integer, String>();
        if (hives != null) {
            for (Models.HiveItem h : hives) {
                if (h == null) continue;
                String fresh = locById.get(h.locationId);
                if (fresh != null) {
                    h.locationName = fresh;
                }
                if (h.locationName != null && h.locationName.length() > 0) {
                    hiveLocById.put(h.id, h.locationName);
                }
            }
        }
        if (devices != null) {
            for (Models.DeviceItem d : devices) {
                if (d == null) continue;
                String fresh = hiveLocById.get(d.hiveId);
                if (fresh != null) {
                    d.locationName = fresh;
                }
            }
        }
    }

    private void restoreSelection() {
        int hid = store.getSelectedHiveId();
        int did = store.getSelectedDeviceId();
        for (Models.HiveItem h : hives) {
            if (h.id == hid) { selectedHive = h; break; }
        }
        for (Models.DeviceItem d : devices) {
            if (d.id == did) { selectedDevice = d; break; }
        }
        ensureSelectedTarget();
    }

    private void ensureSelectedTarget() {
        if (selectedHive == null && !hives.isEmpty()) {
            selectedHive = hives.get(0);
        } else if (selectedHive != null) {
            for (Models.HiveItem h : hives) {
                if (h.id == selectedHive.id) { selectedHive = h; break; }
            }
        }
        if (selectedDevice == null && selectedHive != null) {
            selectedDevice = findDeviceForHive(selectedHive);
        }
        if (selectedDevice == null && !devices.isEmpty()) {
            selectedDevice = devices.get(0);
        }
        if (selectedHive != null) store.setSelectedHiveId(selectedHive.id);
        if (selectedDevice != null) store.setSelectedDeviceId(selectedDevice.id);
    }

    private Models.DeviceItem findDeviceForHive(Models.HiveItem h) {
        if (h == null) return null;
        for (Models.DeviceItem d : devices) {
            if (d.hiveId == h.id || h.deviceIds.contains(d.id)) return d;
        }
        return null;
    }

    public void rerenderHives() {
        hivesPanel.render(apiaries, hives, devices);
    }

    public void rerenderWeight() {
        weightPanel.renderData(selectedHive, selectedDevice, currentSnapshot, currentSeries);
    }

    private void rerenderAllVisible() {
        if (activeTab == 0) rerenderHives();
        else if (activeTab == 1) rerenderWeight();
        else if (activeTab == 2) inspectPanel.render();
        else if (activeTab == 3) settingsPanel.render();
    }

    // --- Navigation Hooks from Panels ---

    public void openWeightForHive(Models.HiveItem h) {
        selectedHive = h;
        selectedDevice = findDeviceForHive(h);
        if (selectedHive != null) store.setSelectedHiveId(selectedHive.id);
        if (selectedDevice != null) store.setSelectedDeviceId(selectedDevice.id);
        switchTab(1);
        loadWeightMeasurements(weightPanel.getCurrentInterval(), 0);
    }

    public void openInspectForHive(Models.HiveItem h) {
        selectedHive = h;
        if (selectedHive != null) store.setSelectedHiveId(selectedHive.id);
        switchTab(2);
        loadHiveInspections();
    }

    public void selectWeightTarget(Models.HiveItem h, Models.DeviceItem d) {
        if (h != null) selectedHive = h;
        selectedDevice = d != null ? d : findDeviceForHive(h);
        if (selectedHive != null) store.setSelectedHiveId(selectedHive.id);
        if (selectedDevice != null) store.setSelectedDeviceId(selectedDevice.id);
        loadWeightMeasurements(weightPanel.getCurrentInterval(), 0);
    }

    public void selectInspectHive(Models.HiveItem h) {
        selectedHive = h;
        if (selectedHive != null) store.setSelectedHiveId(selectedHive.id);
        inspectPanel.render();
        loadHiveInspections();
    }

    // --- Weight & Measurement Loading ---

    public void loadWeightMeasurements(final String interval, final int index) {
        loadWeightMeasurements(interval, index, false, null);
    }

    public void loadWeightMeasurements(final String interval, final int index, final boolean notifyNetwork, final Runnable onComplete) {
        weightPanel.showLoading();
        bg.execute(new Runnable() {
            @Override public void run() {
                try {
                    if (isPublicDashboardMode() && selectedHive != null) {
                        try {
                            currentSeries = api.fetchPublicDashboardHiveSeries(store.getPublicDashboardCode(), selectedHive.id);
                            currentSnapshot = null;
                            lastNetworkOnline = true;
                            mainHandler.post(new Runnable() {
                                @Override public void run() {
                                    if (selectedHive != null && currentSeries != null
                                            && currentSeries.latestTime != null && currentSeries.latestTime.length() > 0) {
                                        Models.SensorSnapshot snap = new Models.SensorSnapshot();
                                        snap.deviceId = selectedHive.id;
                                        snap.weightKg = currentSeries.latestWeight;
                                        snap.tempIn = currentSeries.latestTempIn;
                                        snap.tempOut = currentSeries.latestTempOut;
                                        snap.humidity = currentSeries.latestHumidity;
                                        snap.batteryV = currentSeries.latestBatteryV;
                                        snap.time = currentSeries.latestTime;
                                        selectedHive.snapshot = snap;
                                    }
                                    updateStatusPill();
                                    rerenderWeight();
                                    if (notifyNetwork) hideBanner();
                                    if (onComplete != null) onComplete.run();
                                }
                            });
                        } catch (final TanenApiClient.ApiException e) {
                            lastNetworkOnline = false;
                            mainHandler.post(new Runnable() {
                                @Override public void run() {
                                    updateStatusPill();
                                    rerenderWeight();
                                    showBanner(e.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                                    if (onComplete != null) onComplete.run();
                                }
                            });
                        }
                        return;
                    }

                    if (selectedDevice == null) {
                        mainHandler.post(new Runnable() {
                            @Override public void run() {
                                currentSnapshot = null;
                                currentSeries = null;
                                rerenderWeight();
                                if (onComplete != null) onComplete.run();
                            }
                        });
                        return;
                    }

                    final int devId = selectedDevice.id;
                    boolean netErr = false;
                    String errMsg = null;
                    try {
                        currentSnapshot = api.fetchLastValues(devId, true);
                        currentSeries = api.fetchMeasurements(devId, interval, index, true);
                        lastNetworkOnline = true;
                        if (selectedHive != null && currentSnapshot != null) {
                            selectedHive.snapshot = currentSnapshot;
                        }
                    } catch (TanenApiClient.ApiException e) {
                        lastNetworkOnline = false;
                        netErr = e.networkError;
                        if (!netErr) errMsg = e.getMessage();
                        currentSnapshot = api.getCachedLastValues(devId);
                        try { currentSeries = api.fetchMeasurements(devId, interval, index, true); }
                        catch (Throwable ignored) {}
                    }

                    final boolean finalNetErr = netErr;
                    final String finalErrMsg = errMsg;
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            updateStatusPill();
                            rerenderWeight();
                            if (notifyNetwork) {
                                if (finalNetErr) {
                                    showBanner(I18n.t("err_network"), Theme.ACCENT_SOFT, Theme.ACCENT_INK, Theme.ACCENT_EDGE);
                                } else if (finalErrMsg != null && finalErrMsg.length() > 0) {
                                    showBanner(finalErrMsg, Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                                } else {
                                    hideBanner();
                                }
                            }
                            if (onComplete != null) onComplete.run();
                        }
                    });
                } catch (final Throwable t) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            updateStatusPill();
                            rerenderWeight();
                            if (onComplete != null) onComplete.run();
                        }
                    });
                }
            }
        });
    }

    // --- Inspections CRUD & Offline Sync ---

    public void loadHiveInspections() {
        loadHiveInspections(false, null);
    }

    public void loadHiveInspections(final boolean notifyNetwork, final Runnable onComplete) {
        if (selectedHive == null || isPublicDashboardMode()) {
            if (onComplete != null) mainHandler.post(onComplete);
            return;
        }
        final int hiveId = selectedHive.id;
        bg.execute(new Runnable() {
            @Override public void run() {
                boolean netErr = false;
                String errMsg = null;
                try {
                    hiveInspections = api.fetchHiveInspections(hiveId, true);
                    lastNetworkOnline = true;
                } catch (TanenApiClient.ApiException e) {
                    lastNetworkOnline = false;
                    netErr = e.networkError;
                    if (!netErr) errMsg = e.getMessage();
                } catch (Throwable t) {
                    errMsg = t.getMessage();
                } finally {
                    final boolean finalNetErr = netErr;
                    final String finalErrMsg = errMsg;
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            updateStatusPill();
                            if (activeTab == 2) inspectPanel.render();
                            if (notifyNetwork) {
                                if (finalNetErr) {
                                    showBanner(I18n.t("err_network"), Theme.ACCENT_SOFT, Theme.ACCENT_INK, Theme.ACCENT_EDGE);
                                } else if (finalErrMsg != null && finalErrMsg.length() > 0) {
                                    showBanner(finalErrMsg, Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                                } else {
                                    hideBanner();
                                }
                            }
                            if (onComplete != null) onComplete.run();
                        }
                    });
                }
            }
        });
    }

    public void submitInspectionPayload(final JSONObject payload, final Models.HiveItem hive) {
        bg.execute(new Runnable() {
            @Override public void run() {
                try {
                    api.storeInspection(payload);
                    lastNetworkOnline = true;
                    try {
                        hiveInspections = api.fetchHiveInspections(hive.id, true);
                    } catch (Throwable ignored) {}
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            updateStatusPill();
                            inspectPanel.onSubmitFinished(true);
                            showBanner(I18n.t("saved_online"), Theme.GREEN_SOFT, Theme.GREEN_INK, Theme.GREEN);
                        }
                    });
                } catch (final TanenApiClient.ApiException e) {
                    if (e.networkError) {
                        store.enqueuePendingInspection(payload, hive.id, hive.name);
                        lastNetworkOnline = false;
                        mainHandler.post(new Runnable() {
                            @Override public void run() {
                                updateStatusPill();
                                inspectPanel.onSubmitFinished(true);
                                showBanner(I18n.t("saved_offline"), Theme.ACCENT_SOFT, Theme.ACCENT_INK, Theme.ACCENT_EDGE);
                            }
                        });
                    } else {
                        mainHandler.post(new Runnable() {
                            @Override public void run() {
                                inspectPanel.onSubmitFinished(false);
                                showBanner(e.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                            }
                        });
                    }
                }
            }
        });
    }

    public void editInspectionById(final int id) {
        bg.execute(new Runnable() {
            @Override public void run() {
                try {
                    final JSONObject detail = api.fetchInspectionDetail(id);
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            inspectPanel.loadInspectionForEdit(detail);
                        }
                    });
                } catch (final TanenApiClient.ApiException e) {
                    showBanner(e.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                }
            }
        });
    }

    public void deleteInspectionById(final int id) {
        bg.execute(new Runnable() {
            @Override public void run() {
                try {
                    api.deleteInspection(id);
                    if (selectedHive != null) {
                        hiveInspections = api.fetchHiveInspections(selectedHive.id, true);
                    }
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            inspectPanel.render();
                        }
                    });
                } catch (final TanenApiClient.ApiException e) {
                    showBanner(e.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                }
            }
        });
    }

    public void syncPendingInspections() {
        final JSONArray arr = store.getPendingInspections();
        if (arr.length() == 0) return;

        bg.execute(new Runnable() {
            @Override public void run() {
                int synced = 0;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject entry = arr.optJSONObject(i);
                    if (entry == null) continue;
                    String localId = entry.optString("local_id", "");
                    JSONObject payload = entry.optJSONObject("payload");
                    if (payload == null) continue;
                    try {
                        api.storeInspection(payload);
                        store.removePendingInspection(localId);
                        synced++;
                        lastNetworkOnline = true;
                    } catch (TanenApiClient.ApiException e) {
                        if (e.networkError) {
                            lastNetworkOnline = false;
                            break;
                        }
                    }
                }
                if (synced > 0 && selectedHive != null) {
                    try { hiveInspections = api.fetchHiveInspections(selectedHive.id, true); }
                    catch (Throwable ignored) {}
                }
                final int countSynced = synced;
                mainHandler.post(new Runnable() {
                    @Override public void run() {
                        updateStatusPill();
                        rerenderAllVisible();
                        if (countSynced > 0) {
                            showBanner(I18n.t("sync_done") + countSynced, Theme.GREEN_SOFT, Theme.GREEN_INK, Theme.GREEN);
                        } else {
                            showBanner(I18n.t("err_network"), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
                        }
                    }
                });
            }
        });
    }
}
