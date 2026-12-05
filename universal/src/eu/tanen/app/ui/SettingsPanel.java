package eu.tanen.app.ui;

import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import eu.tanen.app.MainActivity;
import eu.tanen.app.i18n.I18n;
import eu.tanen.app.model.Models;
import eu.tanen.app.net.TlsEngine;

public final class SettingsPanel {
    private final MainActivity host;
    private final ScrollView root;
    private final PullToRefreshLayout refreshLayout;
    private final LinearLayout container;

    private TextView accountTv;
    private EditText serverEt;
    private TextView cacheStatusTv;
    private TextView tlsHeaderTv;
    private TextView tlsResultTv;
    private Button syncOfflineBtn;
    private Button prefetchBtn;
    private LinearLayout offlineBtnRow;

    public SettingsPanel(MainActivity host) {
        this.host = host;

        root = new ScrollView(host);
        root.setFillViewport(true);
        root.setBackgroundColor(Theme.BG);

        refreshLayout = new PullToRefreshLayout(host, root);
        refreshLayout.setOnRefreshListener(new PullToRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                SettingsPanel.this.host.onPullRefresh(3);
            }
        });

        container = new LinearLayout(host);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(host, 10);
        container.setPadding(pad, pad, pad, pad);
        root.addView(container, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        build();
    }

    public View getView() {
        return refreshLayout;
    }

    public void setRefreshing(boolean refreshing) {
        refreshLayout.setRefreshing(refreshing);
    }

    private void build() {
        int btnH = Theme.dp(host, 45);

        // Column 1: Account, Server URL, Language, Sign out
        LinearLayout col1 = Theme.compactCard(host);
        accountTv = Theme.label(host, "", 18, Theme.TEXT, true);
        col1.addView(accountTv, Theme.lpMatchWrap(host, 0));

        serverEt = Theme.input(host, "https://api.tanen.eu", true, false);
        serverEt.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        serverEt.setText(host.getStore().getServerUrl());
        serverEt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Theme.attachHint(serverEt, I18n.t("server_url"), I18n.t("hint_server"));

        Button saveServerBtn = Theme.outlineBtn(host, "OK");
        saveServerBtn.setFilterTouchesWhenObscured(true);
        saveServerBtn.setMinHeight(btnH);
        saveServerBtn.setMinimumHeight(btnH);
        saveServerBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.updateServerUrl(serverEt.getText().toString());
            }
        });
        col1.addView(Theme.row(host, 8, serverEt, saveServerBtn), Theme.lpMatchWrap(host, 10));

        Button bAr = I18n.getLang().equals("ar") ? Theme.activeBtn(host, "العربية") : Theme.outlineBtn(host, "العربية");
        Button bDe = I18n.getLang().equals("de") ? Theme.activeBtn(host, "DE") : Theme.outlineBtn(host, "DE");
        Button bEn = I18n.getLang().equals("en") ? Theme.activeBtn(host, "EN") : Theme.outlineBtn(host, "EN");
        bAr.setMinHeight(btnH); bAr.setMinimumHeight(btnH);
        bDe.setMinHeight(btnH); bDe.setMinimumHeight(btnH);
        bEn.setMinHeight(btnH); bEn.setMinimumHeight(btnH);
        bAr.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bDe.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
        bEn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
        bAr.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { host.switchLanguage("ar"); } });
        bDe.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { host.switchLanguage("de"); } });
        bEn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { host.switchLanguage("en"); } });
        col1.addView(Theme.row(host, 8, bAr, bDe, bEn), Theme.lpMatchWrap(host, 10));

        Button signOutBtn = Theme.dangerBtn(host, I18n.t("sign_out"), false);
        signOutBtn.setFilterTouchesWhenObscured(true);
        signOutBtn.setMinHeight(btnH);
        signOutBtn.setMinimumHeight(btnH);
        signOutBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.signOut();
            }
        });
        col1.addView(signOutBtn, Theme.lpMatchWrap(host, 12));

        // Column 2: Offline cache, Sync, TLS 1.3 test, About popup button
        LinearLayout col2 = Theme.compactCard(host);
        cacheStatusTv = Theme.label(host, "", 17, Theme.TEXT, true);
        col2.addView(cacheStatusTv, Theme.lpMatchWrap(host, 0));

        prefetchBtn = Theme.primaryPill(host, I18n.t("prefetch_btn"));
        prefetchBtn.setMinHeight(btnH);
        prefetchBtn.setMinimumHeight(btnH);
        prefetchBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        prefetchBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.prefetchAllOffline();
            }
        });

        syncOfflineBtn = Theme.savePill(host, I18n.t("sync_pending_btn"));
        syncOfflineBtn.setMinHeight(btnH);
        syncOfflineBtn.setMinimumHeight(btnH);
        syncOfflineBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
        syncOfflineBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.syncPendingInspections();
            }
        });
        offlineBtnRow = Theme.row(host, 8, prefetchBtn, syncOfflineBtn);
        col2.addView(offlineBtnRow, Theme.lpMatchWrap(host, 10));

        Button tlsBtn = Theme.outlineBtn(host, I18n.t("test_tls"));
        tlsBtn.setMinHeight(btnH);
        tlsBtn.setMinimumHeight(btnH);
        tlsBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tlsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                tlsHeaderTv.setVisibility(View.VISIBLE);
                tlsHeaderTv.setTextColor(Theme.DIM);
                tlsHeaderTv.setText(I18n.t("testing_tls"));
                tlsResultTv.setText("");
                host.runTlsCheck(new MainActivity.TlsResultCallback() {
                    @Override public void onResult(Models.TlsDiagnostic d) {
                        tlsHeaderTv.setVisibility(View.VISIBLE);
                        if (d.success) {
                            tlsHeaderTv.setTextColor(Theme.GREEN_INK);
                            tlsHeaderTv.setText(I18n.t("tls_ok"));
                            tlsResultTv.setTextColor(Theme.GREEN_INK);
                            tlsResultTv.setText(Theme.ltr(d.protocol + " · " + d.cipherSuite
                                    + "\nHTTP: " + d.httpCode + " · " + d.elapsedMs + " ms · " + d.peerIssuer));
                        } else {
                            tlsHeaderTv.setTextColor(Theme.RED_INK);
                            tlsHeaderTv.setText(I18n.t("tls_fail"));
                            tlsResultTv.setTextColor(Theme.RED_INK);
                            tlsResultTv.setText(Theme.ltr(d.error));
                        }
                    }
                });
            }
        });

        Button aboutBtn = Theme.outlineBtn(host, I18n.t("about_btn"));
        aboutBtn.setMinHeight(btnH);
        aboutBtn.setMinimumHeight(btnH);
        aboutBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
        aboutBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Theme.showHint(I18n.t("about_card"), I18n.t("about_text"));
            }
        });
        col2.addView(Theme.row(host, 8, tlsBtn, aboutBtn), Theme.lpMatchWrap(host, 10));

        tlsHeaderTv = Theme.label(host, "", 16, Theme.GREEN_INK, true);
        tlsHeaderTv.setVisibility(View.GONE);
        col2.addView(tlsHeaderTv, Theme.lpMatchWrap(host, 8));

        tlsResultTv = Theme.mono(host, TlsEngine.getInitStatus(), 14, Theme.DIM, false);
        tlsResultTv.setGravity(Gravity.LEFT);
        col2.addView(tlsResultTv, Theme.lpMatchWrap(host, 6));

        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        if (widthDp >= 800) {
            col1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            col2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f));
            container.addView(Theme.row(host, 10, col1, col2), Theme.lpMatchWrap(host, 0));
        } else {
            container.addView(col1, Theme.lpMatchWrap(host, 0));
            container.addView(col2, Theme.lpMatchWrap(host, 10));
        }
    }

    public void render() {
        Models.UserProfile u = host.getStore().getUser();
        if (host.isPublicDashboardMode()) {
            accountTv.setText(I18n.t("public_mode_lbl") + " " + Theme.ltr(host.getStore().getPublicDashboardCode()));
        } else if (u != null) {
            accountTv.setText(u.name + " · " + Theme.ltr(u.email));
        } else {
            accountTv.setText("");
        }
        serverEt.setText(host.getStore().getServerUrl());

        int pend = host.getStore().getPendingCount();
        int hivesCount = host.getHives() != null ? host.getHives().size() : 0;
        int devsCount = host.getDevices() != null ? host.getDevices().size() : 0;
        cacheStatusTv.setText(I18n.t("cache_summary_hives") + " " + Theme.ltr(String.valueOf(hivesCount))
                + "  ·  " + I18n.t("cache_summary_scales") + " " + Theme.ltr(String.valueOf(devsCount))
                + "  ·  " + I18n.t("cache_summary_pending") + " " + Theme.ltr(String.valueOf(pend)));

        if (pend > 0) {
            syncOfflineBtn.setText(I18n.t("sync_pending_btn") + " (" + pend + ")");
            syncOfflineBtn.setVisibility(View.VISIBLE);
        } else {
            syncOfflineBtn.setVisibility(View.GONE);
        }
        Theme.updateRowGaps(offlineBtnRow, 8);
    }
}
