package eu.tanen.firehd8.ui;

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

import eu.tanen.firehd8.MainActivity;
import eu.tanen.firehd8.i18n.I18n;
import eu.tanen.firehd8.model.Models;

public final class WeightPanel {
    private static final String[] INTERVALS = {"hour", "day", "week", "month", "year"};
    private static final String[] INTERVAL_KEYS = {"int_hour", "int_day", "int_week", "int_month", "int_year"};

    private final MainActivity host;
    private final ScrollView root;
    private final LinearLayout container;

    private Button selectorBtn;

    private LinearLayout gaugeCard;
    private TextView heroWeightTv;
    private TextView heroDeltaTv;

    private View broodCard, ambientCard, humidityCard, batteryCard;
    private TextView broodTempTv;
    private TextView ambientTempTv;
    private TextView humidityTv;
    private TextView batteryTv;

    private LinearLayout controlsRow;
    private Button tempToggleBtn;
    private boolean showTempOverlay = false;

    private TextView chartReadoutTv;
    private WeightChartView chartView;

    private String currentInterval = "day";
    private int currentIndex = 0;

    public WeightPanel(MainActivity host) {
        this.host = host;

        root = new ScrollView(host);
        root.setFillViewport(true);
        root.setBackgroundColor(Theme.BG);

        container = new LinearLayout(host);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(host, 8);
        container.setPadding(pad, pad, pad, pad);
        root.addView(container, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buildLayout();
    }

    public View getView() {
        return root;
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
        boolean landscapeCockpit = widthDp >= 840;

        // Top selector + instant help button (>= 45dp = 60px)
        selectorBtn = Theme.softBtn(host, I18n.t("select_hive_device"));
        selectorBtn.setSingleLine(true);
        selectorBtn.setMinHeight(Theme.dp(host, 45));
        selectorBtn.setMinimumHeight(Theme.dp(host, 45));
        selectorBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        selectorBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSelectorDialog();
            }
        });

        Button helpB = Theme.helpBtn(host, I18n.t("weight_title"), I18n.t("hint_weight") + I18n.t("hint_hold_tip"));
        LinearLayout selectorRow = Theme.row(host, 8, selectorBtn, helpB);

        // Hero Gauge Card (numbers + unit + delta only; hold for full timestamp)
        gaugeCard = Theme.compactCard(host);
        int gp = Theme.dp(host, landscapeCockpit ? 8 : 10);
        gaugeCard.setPadding(gp, gp, gp, gp);
        gaugeCard.setGravity(Gravity.CENTER);

        heroWeightTv = Theme.mono(host, "—", landscapeCockpit ? 44 : 42, Theme.TEXT, true);
        heroWeightTv.setIncludeFontPadding(false);
        heroWeightTv.setSingleLine(true);
        heroWeightTv.setGravity(Gravity.CENTER);
        gaugeCard.addView(heroWeightTv, Theme.lpMatchWrap(host, 0));

        TextView gUnit = Theme.label(host, I18n.t("unit_kg"), 18, Theme.DIM, true);
        gUnit.setIncludeFontPadding(false);
        gUnit.setSingleLine(true);
        gUnit.setGravity(Gravity.CENTER);
        gaugeCard.addView(gUnit, Theme.lpMatchWrap(host, 2));

        heroDeltaTv = Theme.mono(host, "", 17, Theme.GREEN_INK, true);
        heroDeltaTv.setIncludeFontPadding(false);
        heroDeltaTv.setSingleLine(true);
        heroDeltaTv.setGravity(Gravity.CENTER);
        int dpH = Theme.dp(host, 14), dpV = Theme.dp(host, 6);
        heroDeltaTv.setPadding(dpH, dpV, dpH, dpV);
        heroDeltaTv.setMinHeight(Theme.dp(host, 30));
        heroDeltaTv.setVisibility(View.GONE);
        LinearLayout.LayoutParams deltaLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        deltaLp.topMargin = Theme.dp(host, 6);
        deltaLp.gravity = Gravity.CENTER_HORIZONTAL;
        gaugeCard.addView(heroDeltaTv, deltaLp);

        // 2x2 Stat Cards Grid
        int statSp = landscapeCockpit ? 20 : 23;
        broodTempTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);
        ambientTempTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);
        humidityTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);
        batteryTv = Theme.mono(host, "—", statSp, Theme.TEXT, true);

        broodCard = makeStatCard(StatIconView.KIND_TEMP, broodTempTv, I18n.t("brood_tag"), landscapeCockpit);
        ambientCard = makeStatCard(StatIconView.KIND_TEMP, ambientTempTv, I18n.t("ambient_tag"), landscapeCockpit);
        humidityCard = makeStatCard(StatIconView.KIND_HUMIDITY, humidityTv, null, landscapeCockpit);
        batteryCard = makeStatCard(StatIconView.KIND_BATTERY, batteryTv, null, landscapeCockpit);

        broodCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        ambientCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        humidityCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        batteryCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        LinearLayout statGrid = new LinearLayout(host);
        statGrid.setOrientation(LinearLayout.VERTICAL);
        statGrid.addView(Theme.row(host, 8, broodCard, ambientCard), Theme.lpMatchWrap(host, 0));
        statGrid.addView(Theme.row(host, 8, humidityCard, batteryCard), Theme.lpMatchWrap(host, 8));

        // Chart & Single-Row Compact Controls Card
        LinearLayout chartCard = Theme.compactCard(host);
        int cp = Theme.dp(host, 8);
        chartCard.setPadding(cp, cp, cp, cp);

        controlsRow = new LinearLayout(host);
        controlsRow.setOrientation(LinearLayout.VERTICAL);
        renderChartControls();
        chartCard.addView(controlsRow, Theme.lpMatchWrap(host, 0));

        // Single compact stats/scrubber bar
        LinearLayout infoStrip = Theme.softBox(host, Theme.SURFACE_2, Theme.BORDER);
        infoStrip.setPadding(Theme.dp(host, 6), Theme.dp(host, 5), Theme.dp(host, 6), Theme.dp(host, 5));
        chartReadoutTv = Theme.mono(host, "—", 16, Theme.TEXT, true);
        chartReadoutTv.setIncludeFontPadding(false);
        chartReadoutTv.setSingleLine(true);
        chartReadoutTv.setGravity(Gravity.CENTER);
        infoStrip.addView(chartReadoutTv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        chartCard.addView(infoStrip, Theme.lpMatchWrap(host, 6));

        chartView = new WeightChartView(host);
        chartView.setShowTemp(showTempOverlay);
        chartView.setOnPointSelectedListener(new WeightChartView.OnPointSelectedListener() {
            @Override
            public void onPointSelected(Models.SensorPoint point) {
                updateScrubber(point);
            }
        });
        int chartH = Theme.dp(host, landscapeCockpit ? 264 : (widthDp >= 560 ? 385 : 220));
        LinearLayout.LayoutParams chartLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, chartH);
        chartLp.topMargin = Theme.dp(host, 6);
        chartCard.addView(chartView, chartLp);

        if (landscapeCockpit) {
            // Fire HD 8 Landscape (961dp): Zero-Scroll Side-by-Side Cockpit (Gauges + Chart visible together)
            LinearLayout startCol = new LinearLayout(host);
            startCol.setOrientation(LinearLayout.VERTICAL);
            startCol.addView(selectorRow, Theme.lpMatchWrap(host, 0));
            startCol.addView(gaugeCard, Theme.lpMatchWrap(host, 8));
            startCol.addView(statGrid, Theme.lpMatchWrap(host, 8));

            startCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.92f));
            chartCard.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.48f));
            LinearLayout cockpit = Theme.row(host, 10, startCol, chartCard);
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

    private View makeStatCard(int iconKind, TextView valueTv, String badgeTag, boolean compact) {
        LinearLayout card = Theme.compactCard(host);
        int p = Theme.dp(host, compact ? 8 : 10);
        card.setPadding(p, p, p, p);

        int iconSz = Theme.dp(host, compact ? 34 : 40);
        StatIconView icon = new StatIconView(host, iconKind);
        icon.setLayoutParams(new LinearLayout.LayoutParams(iconSz, iconSz));

        LinearLayout valCol = new LinearLayout(host);
        valCol.setOrientation(LinearLayout.VERTICAL);
        valCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        valueTv.setGravity(Theme.startGravity());
        valueTv.setSingleLine(true);
        valCol.addView(valueTv);
        if (badgeTag != null && badgeTag.length() > 0) {
            TextView tagTv = Theme.label(host, badgeTag, 14, Theme.DIM, true);
            valCol.addView(tagTv);
        }

        card.addView(Theme.row(host, compact ? 8 : 10, icon, valCol));
        return card;
    }

    private Button makeChartBarBtn(String text, boolean active, boolean tempActive) {
        Button b = new Button(host);
        Theme.flatBtn(b);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setSingleLine(true);
        b.setIncludeFontPadding(false);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setGravity(Gravity.CENTER);
        int h = Theme.dp(host, 45);
        b.setMinHeight(h);
        b.setMinimumHeight(h);
        b.setPadding(Theme.dp(host, 4), Theme.dp(host, 2), Theme.dp(host, 4), Theme.dp(host, 2));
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
        int btnH = Theme.dp(host, 45);
        List<View> rowItems = new ArrayList<View>();
        for (int i = 0; i < INTERVALS.length; i++) {
            final String iv = INTERVALS[i];
            Button b = makeChartBarBtn(I18n.t(INTERVAL_KEYS[i]), currentInterval.equals(iv), false);
            b.setLayoutParams(new LinearLayout.LayoutParams(0, btnH, 1.0f));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentInterval = iv;
                    currentIndex = 0;
                    renderChartControls();
                    host.loadWeightMeasurements(currentInterval, currentIndex);
                }
            });
            rowItems.add(b);
        }

        tempToggleBtn = makeChartBarBtn(I18n.t("toggle_temp_overlay"), false, showTempOverlay);
        tempToggleBtn.setLayoutParams(new LinearLayout.LayoutParams(0, btnH, 1.25f));
        tempToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTempOverlay = !showTempOverlay;
                if (chartView != null) chartView.setShowTemp(showTempOverlay);
                renderChartControls();
            }
        });
        rowItems.add(tempToggleBtn);

        Button chartHelpB = Theme.helpBtn(host, I18n.t("toggle_temp_overlay"), I18n.t("hint_chart") + I18n.t("hint_hold_tip"));
        chartHelpB.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        chartHelpB.setMinHeight(btnH);
        chartHelpB.setMinimumHeight(btnH);
        chartHelpB.setMinWidth(btnH);
        chartHelpB.setMinimumWidth(btnH);
        chartHelpB.setLayoutParams(new LinearLayout.LayoutParams(btnH, btnH));
        rowItems.add(chartHelpB);

        controlsRow.addView(Theme.row(host, 5, rowItems.toArray(new View[0])));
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

        heroWeightTv.setText(w != null ? Theme.ltr(I18n.formatDecimal(w, 2)) : "—");

        if (series != null && series.deltaWeight != null) {
            boolean gain = series.deltaWeight >= 0;
            String sign = gain ? "+" : "";
            heroDeltaTv.setText(Theme.ltr(sign + I18n.formatDecimal(series.deltaWeight, 2) + " " + I18n.t("unit_kg")));
            heroDeltaTv.setTextColor(gain ? Theme.GREEN_INK : Theme.RED_INK);
            Theme.setBgKeepPadding(heroDeltaTv, Theme.box(host,
                    gain ? Theme.GREEN_SOFT : Theme.RED_SOFT,
                    gain ? Theme.GREEN : Theme.RED, 2, 999));
            heroDeltaTv.setVisibility(View.VISIBLE);
        } else {
            heroDeltaTv.setVisibility(View.GONE);
        }

        Theme.attachHint(gaugeCard, I18n.t("current_weight"), I18n.t("hint_hero_weight") + tsLine);

        broodTempTv.setText(ti != null ? Theme.ltr(I18n.formatDecimal(ti, 1) + "°") : "—");
        ambientTempTv.setText(to != null ? Theme.ltr(I18n.formatDecimal(to, 1) + "°") : "—");
        humidityTv.setText(hum != null ? Theme.ltr(I18n.formatDecimal(hum, 0) + "%") : "—");
        batteryTv.setText(bat != null ? Theme.ltr(I18n.formatDecimal(bat, 2) + "V") : "—");

        Theme.attachHint(broodCard, I18n.t("brood_temp"), I18n.t("hint_brood_temp") + tsLine);
        Theme.attachHint(ambientCard, I18n.t("ambient_temp"), I18n.t("hint_ambient_temp") + tsLine);
        Theme.attachHint(humidityCard, I18n.t("humidity"), I18n.t("hint_humidity") + tsLine);
        Theme.attachHint(batteryCard, I18n.t("battery"), I18n.t("hint_battery") + tsLine);

        chartReadoutTv.setTextColor(Theme.TEXT);
        if (series != null && series.minWeight != null) {
            String sum = I18n.t("min_lbl") + " " + Theme.ltr(I18n.formatDecimal(series.minWeight, 2))
                    + "  ·  " + I18n.t("max_lbl") + " " + Theme.ltr(I18n.formatDecimal(series.maxWeight, 2))
                    + "  ·  " + I18n.t("avg_lbl") + " " + Theme.ltr(I18n.formatDecimal(series.avgWeight, 2))
                    + " " + I18n.t("unit_kg");
            chartReadoutTv.setText(sum);
        } else {
            chartReadoutTv.setText("—");
        }

        chartView.setSeries(series != null ? series.points : null);
    }

    private void updateScrubber(Models.SensorPoint p) {
        if (p == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(Theme.ltr(shortTs(p.time)));
        if (p.weightKg != null) {
            sb.append("  ·  ").append(Theme.ltr(I18n.formatDecimal(p.weightKg, 2) + " " + I18n.t("unit_kg")));
        }
        Double tv = p.tempIn != null ? p.tempIn : p.tempOut;
        if (tv != null) {
            sb.append("  ·  ").append(Theme.ltr(I18n.formatDecimal(tv, 1) + " °C"));
        }
        if (p.humidity != null) {
            sb.append("  ·  ").append(Theme.ltr(I18n.formatDecimal(p.humidity, 0) + "%"));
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
