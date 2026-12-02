package eu.tanen.et1.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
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

import eu.tanen.et1.MainActivity;
import eu.tanen.et1.i18n.I18n;
import eu.tanen.et1.model.Models;

public final class HivesPanel {
    private final MainActivity host;
    private final ScrollView root;
    private final LinearLayout container;
    private final LinearLayout filterBar;
    private final LinearLayout gridHost;

    private int selectedApiaryId = -1; // -1 = all

    public HivesPanel(MainActivity host) {
        this.host = host;

        root = new ScrollView(host);
        root.setFillViewport(true);
        root.setBackgroundColor(Theme.BG);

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
        return root;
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
        int cols = widthDp >= 600 ? 2 : 1;

        for (int i = 0; i < visible.size(); i += cols) {
            if (cols == 1 || i + 1 >= visible.size()) {
                if (cols == 2) {
                    View first = buildHiveCard(visible.get(i), devices);
                    View spacer = new View(host);
                    LinearLayout row = Theme.row(host, 10, first, spacer);
                    first.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    spacer.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(host, 1), 1f));
                    gridHost.addView(row, Theme.lpMatchWrap(host, i == 0 ? 0 : 10));
                } else {
                    View c = buildHiveCard(visible.get(i), devices);
                    gridHost.addView(c, Theme.lpMatchWrap(host, i == 0 ? 0 : 10));
                }
            } else {
                View c1 = buildHiveCard(visible.get(i), devices);
                View c2 = buildHiveCard(visible.get(i + 1), devices);
                c1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                c2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                LinearLayout row = Theme.row(host, 10, c1, c2);
                row.setGravity(Gravity.TOP);
                gridHost.addView(row, Theme.lpMatchWrap(host, i == 0 ? 0 : 10));
            }
        }
    }

    private View buildHiveCard(final Models.HiveItem h, List<Models.DeviceItem> devices) {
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

        TextView nameTv = Theme.label(host, h.name, 21, Theme.TEXT, true);
        nameTv.setSingleLine(true);
        nameTv.setEllipsize(TextUtils.TruncateAt.END);
        nameTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        List<View> hdrViews = new ArrayList<View>();
        hdrViews.add(dot);
        hdrViews.add(nameTv);

        StringBuilder metaTag = new StringBuilder();
        if (h.locationName.length() > 0) metaTag.append(h.locationName);
        if (h.typeName.length() > 0) {
            if (metaTag.length() > 0) metaTag.append(" · ");
            metaTag.append(I18n.taxonomyKey(h.typeName));
        }
        if (metaTag.length() > 0) {
            TextView tagTv = Theme.label(host, metaTag.toString(), 15, Theme.DIM, true);
            tagTv.setSingleLine(true);
            tagTv.setEllipsize(TextUtils.TruncateAt.END);
            tagTv.setMaxWidth(Theme.dp(host, 140));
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

        // Measurements strip: ONLY numbers & units on one single row
        LinearLayout sensorBox = Theme.softBox(host, Theme.SURFACE_2, Theme.BORDER);
        int sp = Theme.dp(host, 10);
        sensorBox.setPadding(sp, sp, sp, sp);
        Models.DeviceItem dev = findDeviceForHive(h, devices);
        String tsHint = "";
        if (h.snapshot != null) {
            List<View> vals = new ArrayList<View>();
            String wStr = h.snapshot.weightKg != null
                    ? I18n.formatDecimal(h.snapshot.weightKg, 2) + " " + I18n.t("unit_kg")
                    : "—";
            TextView wTv = Theme.mono(host, wStr, 21, Theme.TEXT, true);
            wTv.setSingleLine(true);
            wTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            vals.add(wTv);

            Double tVal = h.snapshot.tempIn != null ? h.snapshot.tempIn : h.snapshot.tempOut;
            String tStr = tVal != null ? I18n.formatDecimal(tVal, 1) + "°C" : "—";
            TextView tTv = Theme.mono(host, tStr, 18, Theme.RED_INK, true);
            tTv.setSingleLine(true);
            vals.add(tTv);

            if (h.snapshot.humidity != null) {
                TextView hTv = Theme.mono(host, I18n.formatDecimal(h.snapshot.humidity, 0) + "%", 17, Theme.BLUE_INK, true);
                hTv.setSingleLine(true);
                vals.add(hTv);
            }

            Double bVal = h.snapshot.batteryV != null ? h.snapshot.batteryV : (dev != null ? dev.batteryVoltage : null);
            String bStr = bVal != null ? I18n.formatDecimal(bVal, 2) + "V" : "—";
            TextView bTv = Theme.mono(host, bStr, 17, Theme.DIM, true);
            bTv.setSingleLine(true);
            vals.add(bTv);

            sensorBox.addView(Theme.row(host, 8, vals.toArray(new View[0])));
            if (h.snapshot.time != null && h.snapshot.time.length() > 0) {
                tsHint = formatTs(h.snapshot.time);
            }
        } else if (dev != null) {
            sensorBox.addView(Theme.label(host, dev.name + (dev.batteryVoltage != null ? " · " + Theme.ltr(I18n.formatDecimal(dev.batteryVoltage, 2) + "V") : ""), 17, Theme.DIM, true));
            if (dev.lastMessageReceived != null && dev.lastMessageReceived.length() > 0) {
                tsHint = formatTs(dev.lastMessageReceived);
            }
        } else {
            sensorBox.addView(Theme.label(host, I18n.t("no_sensor"), 17, Theme.DIM, true));
        }
        card.addView(sensorBox, Theme.lpMatchWrap(host, 8));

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

        // Action Buttons Row (both explicit uniform 42dp = 63px tall on ET1!)
        int btnH = Theme.dp(host, 42);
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

        card.addView(Theme.row(host, 10, weightBtn, inspectBtn), Theme.lpMatchWrap(host, 8));
        return card;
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
