package eu.tanen.app.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import eu.tanen.app.MainActivity;
import eu.tanen.app.i18n.I18n;
import eu.tanen.app.model.Models;

public final class HivesPanel {
    private final MainActivity host;
    private final ScrollView root;
    private final PullToRefreshLayout refreshLayout;
    private final LinearLayout container;
    private final LinearLayout filterBar;
    private final LinearLayout gridHost;

    private int selectedApiaryId = -1; // -1 = all

    public HivesPanel(MainActivity host) {
        this.host = host;

        root = new ScrollView(host);
        root.setFillViewport(true);
        root.setBackgroundColor(Theme.BG);

        refreshLayout = new PullToRefreshLayout(host, root);
        refreshLayout.setOnRefreshListener(new PullToRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                HivesPanel.this.host.onPullRefresh(0);
            }
        });

        container = new LinearLayout(host);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(host, 10);
        container.setPadding(pad, pad, pad, pad);
        root.addView(container, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        HorizontalScrollView hsv = new HorizontalScrollView(host);
        hsv.setFillViewport(true);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        filterBar = new LinearLayout(host);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);
        filterBar.setGravity(Theme.startGravity() | Gravity.CENTER_VERTICAL);
        hsv.addView(filterBar, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button helpB = Theme.helpBtn(host, I18n.t("hives_title"), I18n.t("hint_hives") + I18n.t("hint_hold_tip"));
        container.addView(Theme.row(host, 8, hsv, helpB), Theme.lpMatchWrap(host, 0));

        gridHost = new LinearLayout(host);
        gridHost.setOrientation(LinearLayout.VERTICAL);
        container.addView(gridHost, Theme.lpMatchWrap(host, 10));
    }

    public View getView() {
        return refreshLayout;
    }

    public void setRefreshing(boolean refreshing) {
        refreshLayout.setRefreshing(refreshing);
    }

    public void render(List<Models.Apiary> apiaries, List<Models.HiveItem> hives, List<Models.DeviceItem> devices) {
        filterBar.removeAllViews();

        List<View> chips = new ArrayList<View>();
        Button allBtn = selectedApiaryId == -1
                ? Theme.activeBtn(host, I18n.t("all_apiaries"))
                : Theme.outlineBtn(host, I18n.t("all_apiaries"));
        allBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedApiaryId = -1;
                host.rerenderHives();
            }
        });
        chips.add(allBtn);

        if (apiaries != null) {
            for (final Models.Apiary a : apiaries) {
                Button b = selectedApiaryId == a.id
                        ? Theme.activeBtn(host, a.name)
                        : Theme.outlineBtn(host, a.name);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        selectedApiaryId = a.id;
                        host.rerenderHives();
                    }
                });
                chips.add(b);
            }
        }
        LinearLayout chipRow = Theme.row(host, 10, chips.toArray(new View[0]));
        chipRow.setGravity(Theme.startGravity() | Gravity.CENTER_VERTICAL);
        filterBar.addView(chipRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        gridHost.removeAllViews();
        List<Models.HiveItem> visible = new ArrayList<Models.HiveItem>();
        if (hives != null) {
            for (Models.HiveItem h : hives) {
                if (selectedApiaryId == -1 || h.locationId == selectedApiaryId) {
                    visible.add(h);
                }
            }
        }

        if (visible.isEmpty()) {
            LinearLayout empty = Theme.card(host);
            empty.addView(Theme.label(host, I18n.t("no_hives"), 18, Theme.DIM, true));
            gridHost.addView(empty, Theme.lpMatchWrap(host, 0));
            return;
        }

        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        int cols = widthDp >= 900 ? 3 : (widthDp >= 560 ? 2 : 1);
        int cardWidthDp = widthDp / cols;

        for (int i = 0; i < visible.size(); i += cols) {
            if (cols == 1) {
                View c = buildHiveCard(visible.get(i), devices, cardWidthDp);
                gridHost.addView(c, Theme.lpMatchWrap(host, i == 0 ? 0 : 10));
            } else {
                View[] rowViews = new View[cols];
                for (int c = 0; c < cols; c++) {
                    int idx = i + c;
                    View v;
                    if (idx < visible.size()) {
                        v = buildHiveCard(visible.get(idx), devices, cardWidthDp);
                    } else {
                        v = new View(host);
                    }
                    v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    rowViews[c] = v;
                }
                LinearLayout row = Theme.row(host, 10, rowViews);
                row.setGravity(Gravity.TOP);
                gridHost.addView(row, Theme.lpMatchWrap(host, i == 0 ? 0 : 10));
            }
        }
    }

    private View buildHiveCard(final Models.HiveItem h, List<Models.DeviceItem> devices, int cardWidthDp) {
        LinearLayout card = Theme.compactCard(host);

        // Header: color swatch + hive name + compact metadata tag + optional '!' attention pill
        View dot = new View(host);
        int swatchColor = Theme.ACCENT;
        try {
            if (h.color != null && h.color.startsWith("#")) swatchColor = Color.parseColor(h.color);
        } catch (Throwable ignored) {}
        GradientDrawable dotBg = Theme.box(host, swatchColor, Theme.BORDER_STRONG, 2, 999);
        dot.setBackgroundDrawable(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(Theme.dp(host, 18), Theme.dp(host, 18));
        dot.setLayoutParams(dotLp);

        TextView nameTv = Theme.label(host, h.name, cardWidthDp < 360 ? 20 : 21, Theme.TEXT, true);
        nameTv.setSingleLine(true);
        nameTv.setEllipsize(TextUtils.TruncateAt.END);
        nameTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        List<View> hdrViews = new ArrayList<View>();
        hdrViews.add(dot);
        hdrViews.add(nameTv);

        StringBuilder metaTag = new StringBuilder();
        if (h.locationName.length() > 0) metaTag.append(h.locationName);
        if (cardWidthDp >= 360 && h.typeName.length() > 0) {
            if (metaTag.length() > 0) metaTag.append(" · ");
            metaTag.append(I18n.taxonomyKey(h.typeName));
        }
        if (metaTag.length() > 0) {
            TextView tagTv = Theme.label(host, metaTag.toString(), cardWidthDp < 360 ? 13 : 14, Theme.DIM, true);
            tagTv.setSingleLine(true);
            tagTv.setEllipsize(TextUtils.TruncateAt.END);
            if (cardWidthDp < 360) {
                tagTv.setMaxWidth(Theme.dp(host, 100));
            }
            hdrViews.add(tagTv);
        }

        if (h.attention != null && h.attention == 1) {
            TextView att = Theme.label(host, I18n.t("needs_attention"), 15, Theme.RED_INK, true);
            att.setBackgroundDrawable(Theme.box(host, Theme.RED_SOFT, Theme.RED, 2, 999));
            int pH = Theme.dp(host, 9);
            int pV = Theme.dp(host, 2);
            att.setPadding(pH, pV, pH, pV);
            hdrViews.add(att);
        }

        card.addView(Theme.row(host, 8, hdrViews.toArray(new View[0])), Theme.lpMatchWrap(host, 0));

        // Measurements strip: clean 2-line layout on <=359dp cards (Fire 3-col Landscape & 2-col Portrait), 1-line when wide
        LinearLayout sensorBox = Theme.softBox(host, Theme.SURFACE_2, Theme.BORDER);
        int sp = Theme.dp(host, 10);
        sensorBox.setPadding(sp, sp, sp, sp);
        Models.DeviceItem dev = findDeviceForHive(h, devices);
        String rawSensorTs = "";
        if (h.snapshot != null) {
            View wView;
            if (h.snapshot.weightKg != null) {
                TextView wNumTv = monoSensor(I18n.formatDecimal(h.snapshot.weightKg, 2), 22, Theme.TEXT);
                TextView wUnitTv = Theme.label(host, I18n.t("unit_kg"), 15, Theme.DIM, true);
                wUnitTv.setSingleLine(true);
                wUnitTv.setIncludeFontPadding(false);
                LinearLayout wGroup = Theme.row(host, 5, wNumTv, wUnitTv);
                wGroup.setGravity(Theme.startGravity() | Gravity.CENTER_VERTICAL);
                wView = wGroup;
            } else {
                wView = monoSensor("—", 22, Theme.TEXT);
            }

            int secSp = cardWidthDp < 380 ? 15 : 16;
            Double tVal = h.snapshot.tempIn != null ? h.snapshot.tempIn : h.snapshot.tempOut;
            String tStr = tVal != null ? I18n.formatDecimal(tVal, 1) + "°C" : "—";
            TextView tTv = monoSensor(tStr, secSp, Theme.RED_INK);

            TextView hTv = null;
            if (h.snapshot.humidity != null) {
                hTv = monoSensor(I18n.formatDecimal(h.snapshot.humidity, 0) + "%", secSp, Theme.BLUE_INK);
            }

            Double bVal = h.snapshot.batteryV != null ? h.snapshot.batteryV : (dev != null ? dev.batteryVoltage : null);
            String bStr = bVal != null ? I18n.formatDecimal(bVal, 2) + "V" : "—";
            TextView bTv = monoSensor(bStr, secSp, Theme.DIM);

            List<View> secViews = new ArrayList<View>();
            secViews.add(tTv);
            if (hTv != null) {
                secViews.add(dotSep());
                secViews.add(hTv);
            }
            secViews.add(dotSep());
            secViews.add(bTv);
            LinearLayout sensorsGroup = Theme.row(host, 4, secViews.toArray(new View[0]));

            if (cardWidthDp < 360) {
                sensorBox.addView(wView, Theme.lpMatchWrap(host, 0));
                sensorsGroup.setGravity(Theme.startGravity() | Gravity.CENTER_VERTICAL);
                sensorBox.addView(sensorsGroup, Theme.lpMatchWrap(host, 4));
            } else {
                View flexSpacer = new View(host);
                flexSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                LinearLayout mainRow = Theme.row(host, 6, wView, flexSpacer, sensorsGroup);
                sensorBox.addView(mainRow, Theme.lpMatchWrap(host, 0));
            }
            if (h.snapshot.time != null && h.snapshot.time.length() > 0) {
                rawSensorTs = h.snapshot.time;
            } else if (dev != null && dev.lastMessageReceived != null && dev.lastMessageReceived.length() > 0) {
                rawSensorTs = dev.lastMessageReceived;
            }
        } else if (dev != null) {
            sensorBox.addView(Theme.label(host, dev.name + (dev.batteryVoltage != null ? " · " + Theme.ltr(I18n.formatDecimal(dev.batteryVoltage, 2) + "V") : ""), 17, Theme.DIM, true));
            if (dev.lastMessageReceived != null && dev.lastMessageReceived.length() > 0) {
                rawSensorTs = dev.lastMessageReceived;
            }
        } else {
            sensorBox.addView(Theme.label(host, I18n.t("no_sensor"), 17, Theme.DIM, true));
        }

        boolean isInspectionFallback = false;
        String rawTs = rawSensorTs;
        if (rawTs.length() == 0 && h.lastInspectionDate != null && h.lastInspectionDate.length() > 0) {
            isInspectionFallback = true;
            rawTs = h.lastInspectionDate;
        }
        long nowMs = System.currentTimeMillis();
        long tsMs = rawTs.length() > 0 ? I18n.parseUtcTimestampMs(rawTs) : -1L;

        int dotColor = Theme.BORDER;
        int textColor = Theme.DIM;
        if (!isInspectionFallback && tsMs > 0L) {
            long ageMs = Math.max(0L, nowMs - tsMs);
            if (ageMs <= 2L * 3600_000L) {
                dotColor = Theme.GREEN;
            } else if (ageMs <= 24L * 3600_000L) {
                dotColor = Theme.ACCENT_EDGE;
            } else {
                dotColor = Theme.RED;
                textColor = Theme.RED_INK;
            }
        }

        View freshDot = new View(host);
        freshDot.setBackgroundDrawable(Theme.box(host, dotColor, dotColor, 0, 999));
        freshDot.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(host, 8), Theme.dp(host, 8)));

        String statusText;
        if (rawTs.length() > 0) {
            String prefix = I18n.t(isInspectionFallback ? "last_inspect_prefix" : "updated_prefix");
            String rel = tsMs > 0L ? I18n.formatTimeAgo(tsMs, nowMs) : null;
            statusText = prefix + (rel != null ? rel : Theme.ltr(formatTs(rawTs)));
        } else {
            statusText = I18n.t("no_update_yet");
        }
        TextView updatedTv = Theme.label(host, statusText, cardWidthDp < 360 ? 12 : 13, textColor, true);
        updatedTv.setSingleLine(true);
        updatedTv.setIncludeFontPadding(false);
        updatedTv.setEllipsize(TextUtils.TruncateAt.END);
        updatedTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (cardWidthDp >= 360 && tsMs > 0L) {
            TextView clockTv = Theme.mono(host, I18n.formatLocalShortClock(tsMs, nowMs), 12, Theme.DIM, false);
            clockTv.setSingleLine(true);
            clockTv.setIncludeFontPadding(false);
            clockTv.setGravity(Theme.endGravity() | Gravity.CENTER_VERTICAL);
            sensorBox.addView(Theme.row(host, 6, freshDot, updatedTv, clockTv), Theme.lpMatchWrap(host, 6));
        } else {
            sensorBox.addView(Theme.row(host, 6, freshDot, updatedTv), Theme.lpMatchWrap(host, 6));
        }

        card.addView(sensorBox, Theme.lpMatchWrap(host, 8));

        long sensorTsMs = rawSensorTs.length() > 0 ? I18n.parseUtcTimestampMs(rawSensorTs) : -1L;
        String tsHint = "";
        if (sensorTsMs > 0L) {
            tsHint = I18n.formatLocalDateTime(sensorTsMs);
        } else if (rawSensorTs.length() > 0) {
            tsHint = formatTs(rawSensorTs);
        }

        // Finger-hold detailed tooltip on card & measurement strip
        StringBuilder detailHint = new StringBuilder();
        if (h.locationName.length() > 0) detailHint.append(h.locationName);
        if (h.typeName.length() > 0) {
            if (detailHint.length() > 0) detailHint.append(" · ");
            detailHint.append(I18n.taxonomyKey(h.typeName));
        }
        if (h.inspectionCount > 0) {
            detailHint.append("\n").append(Theme.ltr(String.valueOf(h.inspectionCount))).append(" ").append(I18n.t("inspections_count"));
        }
        if (dev != null && dev.name.length() > 0) {
            detailHint.append("\n").append(dev.name);
        }
        if (tsHint.length() > 0) {
            detailHint.append("\n").append(I18n.t("last_reading")).append(" ").append(Theme.ltr(tsHint));
        }
        String hintStr = detailHint.length() > 0 ? detailHint.toString() : I18n.t("hint_hives");
        Theme.attachHint(card, h.name, hintStr);
        Theme.attachHint(sensorBox, h.name, hintStr);

        // Action Buttons Row (identical uniform >= 46dp = 61px height across all languages)
        int btnH = Theme.dp(host, 46);
        boolean hasScale = !h.deviceIds.isEmpty() || dev != null;
        Button weightBtn = hasScale
                ? Theme.primaryPill(host, I18n.t("btn_weight"))
                : Theme.outlineBtn(host, I18n.t("btn_weight"));
        weightBtn.setMinHeight(btnH);
        weightBtn.setMinimumHeight(btnH);
        weightBtn.setLayoutParams(new LinearLayout.LayoutParams(0, btnH, 1f));
        weightBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.openWeightForHive(h);
            }
        });

        Button inspectBtn = Theme.outlineBtn(host, I18n.t("btn_inspect"));
        inspectBtn.setMinHeight(btnH);
        inspectBtn.setMinimumHeight(btnH);
        inspectBtn.setLayoutParams(new LinearLayout.LayoutParams(0, btnH, 1f));
        inspectBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.openInspectForHive(h);
            }
        });

        card.addView(Theme.row(host, 8, weightBtn, inspectBtn), Theme.lpMatchWrap(host, 8));
        return card;
    }

    private TextView monoSensor(String text, int spSize, int color) {
        TextView tv = Theme.mono(host, text, spSize, color, true);
        tv.setSingleLine(true);
        tv.setIncludeFontPadding(false);
        return tv;
    }

    private TextView dotSep() {
        TextView dot = Theme.label(host, "·", 15, Theme.DIM, true);
        dot.setSingleLine(true);
        dot.setIncludeFontPadding(false);
        return dot;
    }

    private static Models.DeviceItem findDeviceForHive(Models.HiveItem h, List<Models.DeviceItem> devices) {
        if (devices == null) return null;
        for (Models.DeviceItem d : devices) {
            if (d.hiveId == h.id || h.deviceIds.contains(d.id)) return d;
        }
        return null;
    }

    private static String formatTs(String ts) {
        if (ts == null) return "";
        String clean = ts.replace("T", " ").replace("Z", "");
        return clean.length() > 16 ? clean.substring(0, 16) : clean;
    }
}
