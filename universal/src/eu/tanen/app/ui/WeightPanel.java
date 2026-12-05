package eu.tanen.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import eu.tanen.app.MainActivity;
import eu.tanen.app.i18n.I18n;
import eu.tanen.app.model.Models;

public final class WeightPanel {
    private static final String[] INTERVALS = {"hour", "day", "week", "month", "year"};
    private static final String[] INTERVAL_KEYS = {"int_hour", "int_day", "int_week", "int_month", "int_year"};

    private final MainActivity host;
    private final ScrollView root;
    private final PullToRefreshLayout refreshLayout;
    private final LinearLayout container;

    private Button selectorBtn;

    private LinearLayout gaugeCard;
    private LinearLayout heroRow;
    private int heroGapDp;
    private TextView heroWeightTv;
    private TextView heroUnitTv;
    private TextView heroDeltaTv;

    private View broodCard, ambientCard, humidityCard, batteryCard;
    private TextView broodTempTv;
    private TextView ambientTempTv;
    private TextView humidityTv;
    private TextView batteryTv;

    private LinearLayout controlsRow;
    private Button tempToggleBtn;
    private boolean showTempOverlay = false;
    private boolean shortLandscape = false;

    private TextView chartReadoutTv;
    private WeightChartView chartView;

    private String currentInterval = "day";
    private int currentIndex = 0;

    public WeightPanel(MainActivity host) {
        this.host = host;

        root = new ScrollView(host);
        root.setFillViewport(true);
        root.setBackgroundColor(Theme.BG);

        refreshLayout = new PullToRefreshLayout(host, root);
        refreshLayout.setOnRefreshListener(new PullToRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                WeightPanel.this.host.onPullRefresh(1);
            }
        });

        container = new LinearLayout(host);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(host, 8);
        container.setPadding(pad, pad, pad, pad);
        root.addView(container, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buildLayout();
    }

    public View getView() {
        return refreshLayout;
    }

    public void setRefreshing(boolean refreshing) {
        refreshLayout.setRefreshing(refreshing);
    }

    public boolean isShowTemp() {
        return showTempOverlay;
    }

    public void restoreState(String interval, int index, boolean showTemp) {
        if (interval != null) this.currentInterval = interval;
        this.currentIndex = index;
        this.showTempOverlay = showTemp;
        if (chartView != null) chartView.setShowTemp(showTemp);
        renderChartControls();
    }

    private void buildLayout() {
        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        int heightDp = Math.round(dm.heightPixels / dm.density);
        boolean landscapeCockpit = widthDp >= 840;
        shortLandscape = landscapeCockpit && heightDp < 480;
        boolean compactPhone = widthDp < 560;
        boolean rtl = I18n.isRtl();

        // Top selector + instant help button (>= 45dp = 60px, 38dp in short phone landscape)
        int selH = Theme.dp(host, shortLandscape ? 38 : 45);
        selectorBtn = Theme.softBtn(host, I18n.t("select_hive_device"));
        selectorBtn.setSingleLine(true);
        selectorBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, shortLandscape ? 15 : 18);
        selectorBtn.setMinHeight(selH);
        selectorBtn.setMinimumHeight(selH);
        selectorBtn.setLayoutParams(new LinearLayout.LayoutParams(0, selH, 1f));
        selectorBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSelectorDialog();
            }
        });

        Button helpB = Theme.helpBtn(host, I18n.t("weight_title"), I18n.t("hint_weight") + I18n.t("hint_hold_tip"));
        if (shortLandscape) {
            helpB.setMinHeight(selH); helpB.setMinimumHeight(selH);
            helpB.setMinWidth(selH); helpB.setMinimumWidth(selH);
            helpB.setLayoutParams(new LinearLayout.LayoutParams(selH, selH));
        }
        LinearLayout selectorRow = Theme.row(host, 8, selectorBtn, helpB);

        // Hero Gauge Card (inline weight + unit on one line + delta pill; hold for full timestamp)
        gaugeCard = Theme.compactCard(host);
        int gp = Theme.dp(host, shortLandscape ? 6 : (compactPhone ? 8 : (landscapeCockpit ? 8 : 10)));
        gaugeCard.setPadding(gp, gp, gp, gp);
        gaugeCard.setGravity(Gravity.CENTER);

        int heroSp = shortLandscape ? 34 : (compactPhone ? 44 : 48);
        heroWeightTv = Theme.mono(host, "—", heroSp, Theme.TEXT, true);
        heroWeightTv.setIncludeFontPadding(false);
        heroWeightTv.setSingleLine(true);

        int unitSp = shortLandscape ? 16 : (compactPhone ? (rtl ? 20 : 22) : 24);
        heroUnitTv = Theme.label(host, I18n.t("unit_kg"), unitSp, Theme.DIM, true);
        heroUnitTv.setIncludeFontPadding(false);
        heroUnitTv.setSingleLine(true);

        heroGapDp = shortLandscape ? 8 : 10;
        heroRow = Theme.row(host, heroGapDp, heroWeightTv, heroUnitTv);
        heroRow.setBaselineAligned(true);
        LinearLayout.LayoutParams heroRowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroRowLp.gravity = Gravity.CENTER_HORIZONTAL;
        gaugeCard.addView(heroRow, heroRowLp);

        heroDeltaTv = Theme.label(host, "", shortLandscape ? (rtl ? 13 : 14) : (rtl ? 16 : 17), Theme.GREEN_INK, true);
        heroDeltaTv.setIncludeFontPadding(false);
        heroDeltaTv.setSingleLine(true);
        heroDeltaTv.setGravity(Gravity.CENTER);
        int dpH = Theme.dp(host, shortLandscape ? 10 : 14);
        int dpV = Theme.dp(host, shortLandscape ? (rtl ? 1 : 3) : (rtl ? 3 : 6));
        heroDeltaTv.setPadding(dpH, dpV, dpH, dpV);
        heroDeltaTv.setMinHeight(Theme.dp(host, shortLandscape ? 22 : (rtl ? 28 : 30)));
        heroDeltaTv.setVisibility(View.GONE);
        LinearLayout.LayoutParams deltaLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        deltaLp.topMargin = Theme.dp(host, shortLandscape ? 4 : (rtl ? 5 : 6));
        deltaLp.gravity = Gravity.CENTER_HORIZONTAL;
        gaugeCard.addView(heroDeltaTv, deltaLp);

        // 2x2 Stat Cards Grid
        int statSp = shortLandscape ? 15 : (compactPhone ? 20 : (landscapeCockpit ? 20 : 23));
        broodTempTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);
        ambientTempTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);
        humidityTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);
        batteryTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);

        boolean compactStat = landscapeCockpit || compactPhone;
        broodCard = makeStatCard(StatIconView.KIND_TEMP, broodTempTv, I18n.t("brood_tag"), compactStat, shortLandscape);
        ambientCard = makeStatCard(StatIconView.KIND_TEMP, ambientTempTv, I18n.t("ambient_tag"), compactStat, shortLandscape);
        humidityCard = makeStatCard(StatIconView.KIND_HUMIDITY, humidityTv, null, compactStat, shortLandscape);
        batteryCard = makeStatCard(StatIconView.KIND_BATTERY, batteryTv, null, compactStat, shortLandscape);

        broodCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        ambientCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        humidityCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        batteryCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        LinearLayout statGrid = new LinearLayout(host);
        statGrid.setOrientation(LinearLayout.VERTICAL);
        int statGap = shortLandscape ? 5 : 8;
        statGrid.addView(Theme.row(host, statGap, broodCard, ambientCard), Theme.lpMatchWrap(host, 0));
        statGrid.addView(Theme.row(host, statGap, humidityCard, batteryCard), Theme.lpMatchWrap(host, statGap));

        // Chart & Single-Row Compact Controls Card
        LinearLayout chartCard = Theme.compactCard(host);
        int cp = Theme.dp(host, shortLandscape ? 6 : 8);
        chartCard.setPadding(cp, cp, cp, cp);

        controlsRow = new LinearLayout(host);
        controlsRow.setOrientation(LinearLayout.VERTICAL);
        renderChartControls();
        chartCard.addView(controlsRow, Theme.lpMatchWrap(host, 0));

        // Single compact stats/scrubber bar
        LinearLayout infoStrip = Theme.softBox(host, Theme.SURFACE_2, Theme.BORDER);
        int stripPadV = Theme.dp(host, shortLandscape ? (rtl ? 1 : 3) : (rtl ? 2 : 5));
        infoStrip.setPadding(Theme.dp(host, 4), stripPadV, Theme.dp(host, 4), stripPadV);
        chartReadoutTv = Theme.label(host, "—", shortLandscape ? (rtl ? 12 : 13) : (compactPhone ? 13 : 15), Theme.TEXT, true);
        chartReadoutTv.setIncludeFontPadding(false);
        chartReadoutTv.setSingleLine(true);
        chartReadoutTv.setEllipsize(TextUtils.TruncateAt.END);
        chartReadoutTv.setGravity(Gravity.CENTER);
        infoStrip.addView(chartReadoutTv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        chartCard.addView(infoStrip, Theme.lpMatchWrap(host, shortLandscape ? 4 : 6));

        chartView = new WeightChartView(host);
        chartView.setShowTemp(showTempOverlay);
        chartView.setOnPointSelectedListener(new WeightChartView.OnPointSelectedListener() {
            @Override
            public void onPointSelected(Models.SensorPoint point) {
                updateScrubber(point);
            }
        });
        int chartH = Theme.dp(host, shortLandscape ? 160 : (landscapeCockpit ? 264 : (widthDp >= 560 ? 385 : 200)));
        LinearLayout.LayoutParams chartLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, chartH);
        chartLp.topMargin = Theme.dp(host, shortLandscape ? 4 : 6);
        chartCard.addView(chartView, chartLp);

        if (landscapeCockpit) {
            // Side-by-side Landscape Cockpit (all Gauges + Chart fit cleanly above the fold)
            LinearLayout startCol = new LinearLayout(host);
            startCol.setOrientation(LinearLayout.VERTICAL);
            int gapV = shortLandscape ? 5 : 8;
            startCol.addView(selectorRow, Theme.lpMatchWrap(host, 0));
            startCol.addView(gaugeCard, Theme.lpMatchWrap(host, gapV));
            startCol.addView(statGrid, Theme.lpMatchWrap(host, gapV));

            startCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, shortLandscape ? 0.82f : 0.92f));
            chartCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, shortLandscape ? 1.58f : 1.48f));
            LinearLayout cockpit = Theme.row(host, 8, startCol, chartCard);
            cockpit.setGravity(Gravity.TOP);
            container.addView(cockpit, Theme.lpMatchWrap(host, 0));
        } else {
            // Portrait (601dp): Stacked — ALSO fits 100% on ONE screen with zero scrolling
            container.addView(selectorRow, Theme.lpMatchWrap(host, 0));
            if (widthDp >= 560) {
                gaugeCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f));
                gaugeCard.setMinimumHeight(Theme.dp(host, 144));
                statGrid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
                LinearLayout topRow = Theme.row(host, 10, gaugeCard, statGrid);
                topRow.setGravity(Gravity.TOP);
                container.addView(topRow, Theme.lpMatchWrap(host, 8));
            } else {
                container.addView(gaugeCard, Theme.lpMatchWrap(host, 8));
                container.addView(statGrid, Theme.lpMatchWrap(host, 8));
            }
            container.addView(chartCard, Theme.lpMatchWrap(host, 8));
        }
    }

    private View makeStatCard(int iconKind, TextView valueTv, String badgeTag, boolean compact, boolean shortLandscape) {
        boolean rtl = I18n.isRtl();
        LinearLayout card = Theme.compactCard(host);
        int p = Theme.dp(host, shortLandscape ? 5 : (compact ? (rtl ? 6 : 8) : 10));
        card.setPadding(p, p, p, p);

        int iconSz = Theme.dp(host, shortLandscape ? 24 : (compact ? (rtl ? 30 : 34) : 40));
        StatIconView icon = new StatIconView(host, iconKind);
        icon.setLayoutParams(new LinearLayout.LayoutParams(iconSz, iconSz));

        LinearLayout valCol = new LinearLayout(host);
        valCol.setOrientation(LinearLayout.VERTICAL);
        valCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        valueTv.setGravity(Theme.startGravity());
        valueTv.setIncludeFontPadding(false);
        valueTv.setSingleLine(true);
        valCol.addView(valueTv);
        if (badgeTag != null && badgeTag.length() > 0) {
            int tagSp = shortLandscape ? 11 : (rtl ? 13 : 14);
            TextView tagTv = Theme.label(host, badgeTag, tagSp, Theme.DIM, true);
            tagTv.setIncludeFontPadding(false);
            tagTv.setSingleLine(true);
            valCol.addView(tagTv);
        }

        card.addView(Theme.row(host, shortLandscape ? 5 : (compact ? (rtl ? 6 : 8) : 10), icon, valCol));
        return card;
    }

    private Button makeChartBarBtn(String text, boolean active, boolean tempActive) {
        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        int heightDp = Math.round(dm.heightPixels / dm.density);
        boolean shortLandscape = widthDp >= 840 && heightDp < 480;
        boolean rtl = I18n.isRtl();
        Button b = new Button(host);
        Theme.flatBtn(b);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, (widthDp < 480 || shortLandscape) ? 13 : 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setSingleLine(true);
        b.setIncludeFontPadding(false);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setGravity(Gravity.CENTER);
        int h = Theme.dp(host, shortLandscape ? 36 : (rtl && widthDp < 520 ? 38 : 42));
        b.setMinHeight(h);
        b.setMinimumHeight(h);
        b.setPadding(Theme.dp(host, shortLandscape ? 2 : 4), Theme.dp(host, 2), Theme.dp(host, shortLandscape ? 2 : 4), Theme.dp(host, 2));
        if (active) {
            b.setTextColor(Theme.ACCENT_INK);
            Theme.setBgKeepPadding(b, Theme.stateBox(host, Theme.ACCENT, Theme.ACCENT_PRESSED, Theme.ACCENT_EDGE, Theme.ACCENT_EDGE, 2, 10));
        } else if (tempActive) {
            b.setTextColor(Theme.RED_INK);
            Theme.setBgKeepPadding(b, Theme.stateBox(host, Theme.RED_SOFT, Theme.RED_SOFT, Theme.RED, Theme.RED_EDGE, 2, 10));
        } else {
            b.setTextColor(Theme.TEXT);
            Theme.setBgKeepPadding(b, Theme.stateBox(host, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.ACCENT_EDGE, 2, 10));
        }
        return b;
    }

    private void renderChartControls() {
        controlsRow.removeAllViews();
        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        int heightDp = Math.round(dm.heightPixels / dm.density);
        boolean shortLandscape = widthDp >= 840 && heightDp < 480;
        boolean rtl = I18n.isRtl();
        boolean wrapTwoRows = rtl ? (widthDp < 350) : (widthDp < 520);

        int btnH = Theme.dp(host, shortLandscape ? 36 : (rtl && widthDp < 520 ? 38 : 42));
        float[] ivWeights = rtl
                ? new float[]{0.95f, 0.85f, 1.08f, 0.90f, 0.85f}
                : new float[]{0.95f, 0.9f, 1.0f, 1.15f, 0.9f};
        List<View> intervalItems = new ArrayList<View>();
        for (int i = 0; i < INTERVALS.length; i++) {
            final String iv = INTERVALS[i];
            Button b = makeChartBarBtn(I18n.t(INTERVAL_KEYS[i]), currentInterval.equals(iv), false);
            b.setLayoutParams(new LinearLayout.LayoutParams(0, btnH, ivWeights[i]));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentInterval = iv;
                    currentIndex = 0;
                    renderChartControls();
                    host.loadWeightMeasurements(currentInterval, currentIndex);
                }
            });
            intervalItems.add(b);
        }

        tempToggleBtn = makeChartBarBtn(I18n.t("toggle_temp_overlay"), false, showTempOverlay);
        float tempWeight = wrapTwoRows ? 1.0f : (rtl ? 0.85f : (shortLandscape ? 1.45f : 1.25f));
        tempToggleBtn.setLayoutParams(new LinearLayout.LayoutParams(0, btnH, tempWeight));
        Theme.attachHint(tempToggleBtn, I18n.t("brood_temp"), I18n.t("hint_chart"));
        tempToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTempOverlay = !showTempOverlay;
                if (chartView != null) chartView.setShowTemp(showTempOverlay);
                renderChartControls();
            }
        });

        Button chartHelpB = Theme.helpBtn(host, I18n.t("weight_title"), I18n.t("hint_chart") + I18n.t("hint_hold_tip"));
        chartHelpB.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        chartHelpB.setMinHeight(btnH);
        chartHelpB.setMinimumHeight(btnH);
        chartHelpB.setMinWidth(btnH);
        chartHelpB.setMinimumWidth(btnH);
        chartHelpB.setLayoutParams(new LinearLayout.LayoutParams(btnH, btnH));

        if (wrapTwoRows) {
            controlsRow.addView(Theme.row(host, 5, intervalItems.toArray(new View[0])), Theme.lpMatchWrap(host, 0));
            controlsRow.addView(Theme.row(host, 5, tempToggleBtn, chartHelpB), Theme.lpMatchWrap(host, 5));
        } else {
            intervalItems.add(tempToggleBtn);
            intervalItems.add(chartHelpB);
            int rowGap = shortLandscape ? 3 : (rtl && widthDp < 520 ? 4 : 5);
            controlsRow.addView(Theme.row(host, rowGap, intervalItems.toArray(new View[0])));
        }
    }

    public String getCurrentInterval() {
        return currentInterval;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public void showLoading() {
        chartReadoutTv.setTextColor(Theme.DIM);
        chartReadoutTv.setText(I18n.t("loading_data"));
    }

    public void renderData(Models.HiveItem selectedHive, Models.DeviceItem selectedDev, Models.SensorSnapshot snap, Models.SensorSeries series) {
        String title = I18n.t("select_hive_device");
        if (selectedHive != null && selectedDev != null) {
            title = selectedHive.name.equalsIgnoreCase(selectedDev.name)
                    ? (selectedHive.name + "  ▼")
                    : (selectedHive.name + " · " + selectedDev.name + "  ▼");
        } else if (selectedHive != null) {
            title = selectedHive.name + "  ▼";
        } else if (selectedDev != null) {
            title = selectedDev.name + "  ▼";
        }
        selectorBtn.setText(title);

        Double w = snap != null && snap.weightKg != null ? snap.weightKg : (series != null ? series.latestWeight : null);
        Double ti = snap != null && snap.tempIn != null ? snap.tempIn : (series != null ? series.latestTempIn : null);
        Double to = snap != null && snap.tempOut != null ? snap.tempOut : (series != null ? series.latestTempOut : null);
        Double hum = snap != null && snap.humidity != null ? snap.humidity : (series != null ? series.latestHumidity : null);
        Double bat = snap != null && snap.batteryV != null ? snap.batteryV
                : (series != null && series.latestBatteryV != null ? series.latestBatteryV
                : (selectedDev != null ? selectedDev.batteryVoltage : null));
        String ts = snap != null && snap.time != null && snap.time.length() > 0 ? snap.time
                : (series != null ? series.latestTime : "");
        String tsLine = ts != null && ts.length() > 0 ? ("\n" + I18n.t("last_reading") + " " + Theme.ltr(formatTs(ts))) : "";

        if (w != null) {
            heroWeightTv.setText(Theme.ltr(I18n.formatDecimal(w, 2)));
            heroUnitTv.setVisibility(View.VISIBLE);
        } else {
            heroWeightTv.setText("—");
            heroUnitTv.setVisibility(View.GONE);
        }
        Theme.updateRowGaps(heroRow, heroGapDp);

        if (series != null && series.deltaWeight != null) {
            boolean gain = series.deltaWeight >= 0;
            String sign = gain ? "+" : "";
            heroDeltaTv.setText(I18n.withUnit(sign + I18n.formatDecimal(series.deltaWeight, 2), I18n.t("unit_kg")));
            heroDeltaTv.setTextColor(gain ? Theme.GREEN_INK : Theme.RED_INK);
            Theme.setBgKeepPadding(heroDeltaTv, Theme.box(host,
                    gain ? Theme.GREEN_SOFT : Theme.RED_SOFT,
                    gain ? Theme.GREEN : Theme.RED, 2, 999));
            heroDeltaTv.setVisibility(View.VISIBLE);
        } else {
            heroDeltaTv.setVisibility(View.GONE);
        }

        Theme.attachHint(gaugeCard, I18n.t("current_weight"), I18n.t("hint_hero_weight") + tsLine);

        String tempUnit = shortLandscape ? "°" : "°C";
        broodTempTv.setText(ti != null ? Theme.ltr(I18n.formatDecimal(ti, 1) + tempUnit) : "—");
        ambientTempTv.setText(to != null ? Theme.ltr(I18n.formatDecimal(to, 1) + tempUnit) : "—");
        humidityTv.setText(hum != null ? Theme.ltr(I18n.formatDecimal(hum, 0) + "%") : "—");
        batteryTv.setText(bat != null ? Theme.ltr(I18n.formatDecimal(bat, 2) + "V") : "—");

        Theme.attachHint(broodCard, I18n.t("brood_temp"), I18n.t("hint_brood_temp") + tsLine);
        Theme.attachHint(ambientCard, I18n.t("ambient_temp"), I18n.t("hint_ambient_temp") + tsLine);
        Theme.attachHint(humidityCard, I18n.t("humidity"), I18n.t("hint_humidity") + tsLine);
        Theme.attachHint(batteryCard, I18n.t("battery"), I18n.t("hint_battery") + tsLine);

        chartReadoutTv.setTextColor(Theme.TEXT);
        if (series != null && series.minWeight != null) {
            String minTok = Theme.ltr(I18n.t("min_lbl") + " " + I18n.formatDecimal(series.minWeight, 2));
            String maxTok = Theme.ltr(I18n.t("max_lbl") + " " + I18n.formatDecimal(series.maxWeight, 2));
            String avgTok = Theme.ltr(I18n.t("avg_lbl") + " " + I18n.formatDecimal(series.avgWeight, 2));
            String sep = I18n.isRtl() ? "\u200F · \u200F" : " · ";
            String sum = (I18n.isRtl() ? "\u200F" : "") + minTok + sep + maxTok + sep + avgTok + " " + I18n.t("unit_kg");
            chartReadoutTv.setText(sum);
        } else {
            chartReadoutTv.setText("—");
        }

        chartView.setSeries(series != null ? series.points : null);
    }

    private void updateScrubber(Models.SensorPoint p) {
        if (p == null) return;
        String sep = I18n.isRtl() ? "\u200F · \u200F" : " · ";
        StringBuilder sb = new StringBuilder();
        if (I18n.isRtl()) sb.append("\u200F");
        sb.append(Theme.ltr(shortTs(p.time)));
        if (p.weightKg != null) {
            sb.append(sep).append(I18n.withUnit(I18n.formatDecimal(p.weightKg, 2), I18n.t("unit_kg")));
        }
        Double tv = p.tempIn != null ? p.tempIn : p.tempOut;
        if (tv != null) {
            sb.append(sep).append(Theme.ltr(I18n.formatDecimal(tv, 1) + "°C"));
        }
        if (p.humidity != null) {
            sb.append(sep).append(Theme.ltr(I18n.formatDecimal(p.humidity, 0) + "%"));
        }
        chartReadoutTv.setTextColor(Theme.BLUE_INK);
        chartReadoutTv.setText(sb.toString());
    }

    private static String shortTs(String ts) {
        String clean = formatTs(ts);
        return clean.length() >= 16 ? clean.substring(5, 16) : clean;
    }

    private void openSelectorDialog() {
        final List<Models.HiveItem> hives = host.getHives();
        final List<Models.DeviceItem> devs = host.getDevices();
        final List<String> labels = new ArrayList<String>();
        final List<Models.HiveItem> mappedHives = new ArrayList<Models.HiveItem>();
        final List<Models.DeviceItem> mappedDevs = new ArrayList<Models.DeviceItem>();

        if (hives != null) {
            for (Models.HiveItem h : hives) {
                Models.DeviceItem d = null;
                if (devs != null) {
                    for (Models.DeviceItem cand : devs) {
                        if (cand.hiveId == h.id || h.deviceIds.contains(cand.id)) {
                            d = cand;
                            break;
                        }
                    }
                }
                if (d != null || !h.deviceIds.isEmpty()) {
                    labels.add(h.name + (d != null ? " (" + d.name + ")" : ""));
                    mappedHives.add(h);
                    mappedDevs.add(d);
                }
            }
        }
        if (devs != null) {
            for (Models.DeviceItem d : devs) {
                boolean already = false;
                for (Models.DeviceItem ex : mappedDevs) {
                    if (ex != null && ex.id == d.id) { already = true; break; }
                }
                if (!already) {
                    labels.add(d.name + (d.hiveName.length() > 0 ? " (" + d.hiveName + ")" : ""));
                    mappedHives.add(null);
                    mappedDevs.add(d);
                }
            }
        }
        if (labels.isEmpty()) return;

        AlertDialog.Builder b = new AlertDialog.Builder(host);
        b.setTitle(I18n.t("select_hive_device"));
        b.setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Models.HiveItem h = mappedHives.get(which);
                Models.DeviceItem d = mappedDevs.get(which);
                currentIndex = 0;
                host.selectWeightTarget(h, d);
            }
        });
        b.show();
    }

    private static String formatTs(String ts) {
        if (ts == null) return "";
        String clean = ts.replace("T", " ").replace("Z", "");
        return clean.length() > 16 ? clean.substring(0, 16) : clean;
    }
}
