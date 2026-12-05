package eu.tanen.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import eu.tanen.app.MainActivity;
import eu.tanen.app.i18n.I18n;
import eu.tanen.app.model.Models;

public final class InspectPanel {

    public static final class FormState {
        public boolean showHistory;
        public int editingServerId;
        public long inspectionTimeMs;
        public boolean customTimeChosen;
        public Integer impressionVal;
        public Integer attentionVal;
        public String notesVal = "";
        public String reminderVal = "";
        public String reminderDateVal = "";
        public boolean notesExpanded;
        public final Map<Integer, Object> itemValues = new HashMap<Integer, Object>();
        public final Set<Integer> expandedRootCats = new HashSet<Integer>();
    }

    private final MainActivity host;
    private final ScrollView root;
    private final PullToRefreshLayout refreshLayout;
    private final LinearLayout container;

    private Button newModeBtn;
    private Button historyModeBtn;
    private Button hiveSelectBtn;
    private Button datePickerBtn;
    private Button timePickerBtn;
    private LinearLayout dateTimeRow;

    private LinearLayout formHost;
    private LinearLayout historyHost;

    private boolean showHistory = false;

    // Form state
    private int editingServerId = 0;
    private long inspectionTimeMs = System.currentTimeMillis();
    private boolean customTimeChosen = false;
    private Integer impressionVal = null;   // 1, 2, 3
    private Integer attentionVal = 0;       // 0, 1
    private String notesVal = "";
    private String reminderVal = "";
    private String reminderDateVal = "";
    private final Map<Integer, Object> itemValues = new HashMap<Integer, Object>();
    private final Set<Integer> expandedRootCats = new HashSet<Integer>();

    // Dynamic widgets refs
    private TextView editingBannerTv;
    private EditText notesInput;
    private EditText reminderInput;
    private Button reminderDateBtn;
    private LinearLayout notesBox;
    private Button notesToggleBtn;
    private boolean notesExpanded = false;
    private Button saveBtn;
    private Button cancelEditBtn;
    private LinearLayout saveCancelRow;
    private LinearLayout impRow;
    private LinearLayout attRow;
    private LinearLayout checklistHost;

    private final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
    private final SimpleDateFormat dateOnlyDf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final SimpleDateFormat timeOnlyDf = new SimpleDateFormat("HH:mm", Locale.US);

    public InspectPanel(MainActivity host) {
        this.host = host;

        root = new ScrollView(host);
        root.setFillViewport(true);
        root.setBackgroundColor(Theme.BG);

        refreshLayout = new PullToRefreshLayout(host, root);
        refreshLayout.setOnRefreshListener(new PullToRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                InspectPanel.this.host.onPullRefresh(2);
            }
        });

        container = new LinearLayout(host);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(host, 8);
        container.setPadding(pad, pad, pad, pad);
        root.addView(container, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buildShell();
    }

    public View getView() {
        return refreshLayout;
    }

    public boolean isShowingHistory() {
        return showHistory;
    }

    public void setRefreshing(boolean refreshing) {
        refreshLayout.setRefreshing(refreshing);
    }

    public FormState saveState() {
        FormState s = new FormState();
        s.showHistory = showHistory;
        s.editingServerId = editingServerId;
        s.inspectionTimeMs = inspectionTimeMs;
        s.customTimeChosen = customTimeChosen;
        s.impressionVal = impressionVal;
        s.attentionVal = attentionVal;
        s.notesVal = notesVal;
        s.reminderVal = reminderVal;
        s.reminderDateVal = reminderDateVal;
        s.notesExpanded = notesExpanded;
        s.itemValues.putAll(itemValues);
        s.expandedRootCats.addAll(expandedRootCats);
        return s;
    }

    public void restoreState(FormState s) {
        if (s == null) return;
        showHistory = s.showHistory;
        editingServerId = s.editingServerId;
        inspectionTimeMs = s.inspectionTimeMs;
        customTimeChosen = s.customTimeChosen;
        impressionVal = s.impressionVal;
        attentionVal = s.attentionVal;
        notesVal = s.notesVal != null ? s.notesVal : "";
        reminderVal = s.reminderVal != null ? s.reminderVal : "";
        reminderDateVal = s.reminderDateVal != null ? s.reminderDateVal : "";
        notesExpanded = s.notesExpanded;
        itemValues.clear();
        itemValues.putAll(s.itemValues);
        expandedRootCats.clear();
        expandedRootCats.addAll(s.expandedRootCats);

        updateDateTimeButtons();
        notesInput.setText(notesVal);
        reminderInput.setText(reminderVal);
        reminderDateBtn.setText(reminderDateVal.length() >= 10 ? Theme.ltr(reminderDateVal.substring(0, 10) + " ▼") : I18n.t("reminder_date_pick"));
        updateNotesVisibility();
        renderImpressionButtons();
        renderAttentionButtons();
        updateModeTabs();
    }

    private boolean isShortLandscape() {
        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        int heightDp = Math.round(dm.heightPixels / dm.density);
        return widthDp >= 840 && heightDp < 480;
    }

    private Button makeCompactBarBtn(String text, int spSize, boolean mono, int fillColor, int pressedColor, int strokeColor, int textColor) {
        Button b = new Button(host);
        Theme.flatBtn(b);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, spSize);
        b.setTypeface(mono ? Typeface.MONOSPACE : Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(textColor);
        b.setSingleLine(true);
        b.setIncludeFontPadding(false);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setGravity(Gravity.CENTER);
        int h = Theme.dp(host, isShortLandscape() ? 35 : 45);
        b.setMinHeight(h);
        b.setMinimumHeight(h);
        b.setPadding(Theme.dp(host, 8), Theme.dp(host, 2), Theme.dp(host, 8), Theme.dp(host, 2));
        Theme.setBgKeepPadding(b, Theme.stateBox(host, fillColor, pressedColor, strokeColor, Theme.ACCENT_EDGE, 2, 10));
        return b;
    }

    private void buildShell() {
        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        boolean wideSingleRow = widthDp >= 800;
        boolean shortLand = isShortLandscape();

        int barH = Theme.dp(host, shortLand ? 35 : 45);
        newModeBtn = makeCompactBarBtn(I18n.t("inspect_new_tab"), 15, false, Theme.ACCENT, Theme.ACCENT_PRESSED, Theme.ACCENT_EDGE, Theme.ACCENT_INK);
        newModeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, barH, wideSingleRow ? 0.9f : 1.0f));
        newModeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHistory = false;
                updateModeTabs();
                render();
            }
        });

        historyModeBtn = makeCompactBarBtn(I18n.t("inspect_history_tab"), 15, false, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.TEXT);
        historyModeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, barH, wideSingleRow ? 0.75f : 0.85f));
        historyModeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHistory = true;
                updateModeTabs();
                host.loadHiveInspections();
                render();
            }
        });

        hiveSelectBtn = makeCompactBarBtn(I18n.t("select_hive"), 15, false, Theme.SURFACE_2, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.TEXT);
        hiveSelectBtn.setLayoutParams(new LinearLayout.LayoutParams(0, barH, wideSingleRow ? 1.1f : 1.2f));
        hiveSelectBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openHiveDialog();
            }
        });

        datePickerBtn = makeCompactBarBtn(Theme.ltr(dateOnlyDf.format(new Date(inspectionTimeMs)) + " ▼"), 15, true, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.TEXT);
        datePickerBtn.setLayoutParams(new LinearLayout.LayoutParams(0, barH, 1.15f));
        Theme.attachHint(datePickerBtn, I18n.t("pick_date_lbl"), I18n.t("hint_inspect"));
        datePickerBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openInspectionDatePicker();
            }
        });

        timePickerBtn = makeCompactBarBtn(Theme.ltr(timeOnlyDf.format(new Date(inspectionTimeMs)) + " ▼"), 15, true, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.TEXT);
        timePickerBtn.setLayoutParams(new LinearLayout.LayoutParams(0, barH, 0.85f));
        Theme.attachHint(timePickerBtn, I18n.t("pick_time_lbl"), I18n.t("hint_inspect"));
        timePickerBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openInspectionTimePicker();
            }
        });

        Button helpB = Theme.helpBtn(host, I18n.t("tab_inspect"), I18n.t("hint_inspect") + I18n.t("hint_hold_tip"));
        helpB.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        helpB.setMinHeight(barH);
        helpB.setMinimumHeight(barH);
        helpB.setMinWidth(barH);
        helpB.setMinimumWidth(barH);
        helpB.setLayoutParams(new LinearLayout.LayoutParams(barH, barH));

        if (wideSingleRow) {
            container.addView(Theme.row(host, 6, newModeBtn, historyModeBtn, hiveSelectBtn, datePickerBtn, timePickerBtn, helpB), Theme.lpMatchWrap(host, 0));
        } else {
            container.addView(Theme.row(host, 6, newModeBtn, historyModeBtn, hiveSelectBtn, helpB), Theme.lpMatchWrap(host, 0));
            dateTimeRow = Theme.row(host, 6, datePickerBtn, timePickerBtn);
            container.addView(dateTimeRow, Theme.lpMatchWrap(host, 6));
        }

        formHost = new LinearLayout(host);
        formHost.setOrientation(LinearLayout.VERTICAL);
        container.addView(formHost, Theme.lpMatchWrap(host, shortLand ? 4 : 6));

        historyHost = new LinearLayout(host);
        historyHost.setOrientation(LinearLayout.VERTICAL);
        historyHost.setVisibility(View.GONE);
        container.addView(historyHost, Theme.lpMatchWrap(host, 6));

        buildFormSkeleton();
    }

    private void updateModeTabs() {
        Theme.setBgKeepPadding(newModeBtn, showHistory
                ? Theme.stateBox(host, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.ACCENT_EDGE, 2, 10)
                : Theme.stateBox(host, Theme.ACCENT, Theme.ACCENT_PRESSED, Theme.ACCENT_EDGE, Theme.ACCENT_EDGE, 2, 10));
        newModeBtn.setTextColor(showHistory ? Theme.TEXT : Theme.ACCENT_INK);

        Theme.setBgKeepPadding(historyModeBtn, showHistory
                ? Theme.stateBox(host, Theme.ACCENT, Theme.ACCENT_PRESSED, Theme.ACCENT_EDGE, Theme.ACCENT_EDGE, 2, 10)
                : Theme.stateBox(host, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.ACCENT_EDGE, 2, 10));
        historyModeBtn.setTextColor(showHistory ? Theme.ACCENT_INK : Theme.TEXT);

        datePickerBtn.setVisibility(showHistory ? View.GONE : View.VISIBLE);
        timePickerBtn.setVisibility(showHistory ? View.GONE : View.VISIBLE);
        if (dateTimeRow != null) {
            dateTimeRow.setVisibility(showHistory ? View.GONE : View.VISIBLE);
        }
        formHost.setVisibility(showHistory ? View.GONE : View.VISIBLE);
        historyHost.setVisibility(showHistory ? View.VISIBLE : View.GONE);
    }

    private void updateDateTimeButtons() {
        Date d = new Date(inspectionTimeMs);
        datePickerBtn.setText(Theme.ltr(dateOnlyDf.format(d) + " ▼"));
        timePickerBtn.setText(Theme.ltr(timeOnlyDf.format(d) + " ▼"));
    }

    private void openInspectionDatePicker() {
        final Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(inspectionTimeMs);
        DatePickerDialog dlg = new DatePickerDialog(host, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                Calendar updated = Calendar.getInstance();
                updated.setTimeInMillis(inspectionTimeMs);
                updated.set(Calendar.YEAR, year);
                updated.set(Calendar.MONTH, month);
                updated.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                inspectionTimeMs = updated.getTimeInMillis();
                customTimeChosen = true;
                updateDateTimeButtons();
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dlg.setTitle(I18n.t("pick_date_lbl"));
        dlg.setButton(DialogInterface.BUTTON_NEUTRAL, I18n.t("btn_now"), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                inspectionTimeMs = System.currentTimeMillis();
                customTimeChosen = false;
                updateDateTimeButtons();
            }
        });
        dlg.show();
    }

    private void openInspectionTimePicker() {
        final Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(inspectionTimeMs);
        TimePickerDialog dlg = new TimePickerDialog(host, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                Calendar updated = Calendar.getInstance();
                updated.setTimeInMillis(inspectionTimeMs);
                updated.set(Calendar.HOUR_OF_DAY, hourOfDay);
                updated.set(Calendar.MINUTE, minute);
                inspectionTimeMs = updated.getTimeInMillis();
                customTimeChosen = true;
                updateDateTimeButtons();
            }
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true);
        dlg.setTitle(I18n.t("pick_time_lbl"));
        dlg.show();
    }

    private void openReminderDatePicker() {
        final Calendar cal = Calendar.getInstance();
        if (reminderDateVal.length() >= 10) {
            try {
                Date d = dateOnlyDf.parse(reminderDateVal.substring(0, 10));
                if (d != null) cal.setTime(d);
            } catch (Throwable ignored) {}
        }
        DatePickerDialog dlg = new DatePickerDialog(host, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                Calendar chosen = Calendar.getInstance();
                chosen.set(year, month, dayOfMonth, 9, 0, 0);
                String ymd = dateOnlyDf.format(chosen.getTime());
                reminderDateVal = ymd + " 09:00";
                reminderDateBtn.setText(Theme.ltr(ymd + " ▼"));
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dlg.setTitle(I18n.t("reminder_lbl"));
        dlg.show();
    }

    private void buildFormSkeleton() {
        formHost.removeAllViews();

        editingBannerTv = Theme.label(host, "", 17, Theme.ACCENT_INK, true);
        Theme.setBgKeepPadding(editingBannerTv, Theme.box(host, Theme.ACCENT_SOFT, Theme.ACCENT_EDGE, 2, 12));
        int bp = Theme.dp(host, 8);
        editingBannerTv.setPadding(bp, bp, bp, bp);
        editingBannerTv.setVisibility(View.GONE);
        formHost.addView(editingBannerTv, Theme.lpMatchWrap(host, 0));

        // 1. Single Compact Quick-Assessment Card
        LinearLayout quickCard = Theme.compactCard(host);
        int qp = Theme.dp(host, 8);
        quickCard.setPadding(qp, qp, qp, qp);

        impRow = new LinearLayout(host);
        impRow.setOrientation(LinearLayout.VERTICAL);
        renderImpressionButtons();
        quickCard.addView(impRow, Theme.lpMatchWrap(host, 0));

        notesToggleBtn = Theme.softBtn(host, I18n.t("notes_toggle"));
        int bh = Theme.dp(host, isShortLandscape() ? 34 : 45);
        notesToggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        notesToggleBtn.setIncludeFontPadding(false);
        notesToggleBtn.setSingleLine(true);
        notesToggleBtn.setMinHeight(bh);
        notesToggleBtn.setMinimumHeight(bh);
        notesToggleBtn.setPadding(Theme.dp(host, 8), Theme.dp(host, 2), Theme.dp(host, 8), Theme.dp(host, 2));
        notesToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                notesExpanded = !notesExpanded;
                updateNotesVisibility();
            }
        });

        attRow = new LinearLayout(host);
        attRow.setOrientation(LinearLayout.VERTICAL);
        renderAttentionButtons();
        quickCard.addView(attRow, Theme.lpMatchWrap(host, 6));

        notesBox = new LinearLayout(host);
        notesBox.setOrientation(LinearLayout.VERTICAL);
        notesBox.setVisibility(View.GONE);

        notesInput = Theme.input(host, I18n.t("notes_hint"), false, true);
        notesInput.setMinHeight(Theme.dp(host, 64));
        notesInput.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                notesVal = s.toString();
            }
        });
        notesBox.addView(notesInput, Theme.lpMatchWrap(host, 6));

        reminderInput = Theme.input(host, I18n.t("reminder_hint"), false, false);
        reminderInput.setMinHeight(Theme.dp(host, 45));
        reminderInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        reminderInput.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                reminderVal = s.toString();
            }
        });

        reminderDateBtn = makeCompactBarBtn(I18n.t("reminder_date_pick"), 15, true, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.TEXT);
        reminderDateBtn.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(host, 45), 1.0f));
        reminderDateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openReminderDatePicker();
            }
        });

        Button clearReminderBtn = makeCompactBarBtn("×", 16, true, Theme.SURFACE_2, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.TEXT);
        clearReminderBtn.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(host, 45), 0.35f));
        clearReminderBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                reminderDateVal = "";
                reminderDateBtn.setText(I18n.t("reminder_date_pick"));
            }
        });

        notesBox.addView(Theme.row(host, 6, reminderInput, reminderDateBtn, clearReminderBtn), Theme.lpMatchWrap(host, 6));
        quickCard.addView(notesBox, Theme.lpMatchWrap(host, 0));

        formHost.addView(quickCard, Theme.lpMatchWrap(host, 0));

        // 2. Dynamic Checklist Categories Host (2-column compact grid)
        checklistHost = new LinearLayout(host);
        checklistHost.setOrientation(LinearLayout.VERTICAL);
        boolean shortLand = isShortLandscape();
        formHost.addView(checklistHost, Theme.lpMatchWrap(host, shortLand ? 4 : 6));

        // 3. Save & Cancel Row (>= 48dp = 64px in normal view, 38dp in short phone landscape)
        int saveH = Theme.dp(host, shortLand ? 38 : 48);
        saveBtn = Theme.savePill(host, I18n.t("save_inspection"));
        saveBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        saveBtn.setIncludeFontPadding(false);
        saveBtn.setMinHeight(saveH);
        saveBtn.setMinimumHeight(saveH);
        saveBtn.setPadding(Theme.dp(host, 14), Theme.dp(host, 4), Theme.dp(host, 14), Theme.dp(host, 4));
        saveBtn.setLayoutParams(new LinearLayout.LayoutParams(0, saveH, 2f));
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitInspection();
            }
        });

        cancelEditBtn = Theme.outlineBtn(host, I18n.t("cancel_edit"));
        cancelEditBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        cancelEditBtn.setIncludeFontPadding(false);
        cancelEditBtn.setMinHeight(saveH);
        cancelEditBtn.setMinimumHeight(saveH);
        cancelEditBtn.setPadding(Theme.dp(host, 10), Theme.dp(host, 4), Theme.dp(host, 10), Theme.dp(host, 4));
        cancelEditBtn.setLayoutParams(new LinearLayout.LayoutParams(0, saveH, 1f));
        cancelEditBtn.setVisibility(View.GONE);
        cancelEditBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetForm();
                render();
            }
        });

        saveCancelRow = Theme.row(host, 8, saveBtn, cancelEditBtn);
        formHost.addView(saveCancelRow, Theme.lpMatchWrap(host, shortLand ? 4 : 8));
    }

    private void updateNotesVisibility() {
        notesBox.setVisibility(notesExpanded ? View.VISIBLE : View.GONE);
        notesToggleBtn.setText(I18n.t(notesExpanded ? "notes_toggle_open" : "notes_toggle"));
        Theme.setBgKeepPadding(notesToggleBtn, notesExpanded
                ? Theme.stateBox(host, Theme.BLUE_SOFT, Theme.ACCENT_SOFT, Theme.BLUE, Theme.ACCENT_EDGE, 2, 10)
                : Theme.stateBox(host, Theme.SURFACE_2, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.ACCENT_EDGE, 2, 10));
        notesToggleBtn.setTextColor(notesExpanded ? Theme.BLUE_INK : Theme.TEXT);
    }

    private void renderImpressionButtons() {
        impRow.removeAllViews();
        Button b3 = buildChoiceBtn("3 · " + I18n.t("imp_good"), impressionVal != null && impressionVal == 3, Theme.GREEN, Theme.GREEN_EDGE, Theme.GREEN_SOFT, Theme.GREEN_INK);
        Button b2 = buildChoiceBtn("2 · " + I18n.t("imp_avg"), impressionVal != null && impressionVal == 2, Theme.ACCENT, Theme.ACCENT_EDGE, Theme.ACCENT_SOFT, Theme.ACCENT_INK);
        Button b1 = buildChoiceBtn("1 · " + I18n.t("imp_poor"), impressionVal != null && impressionVal == 1, Theme.RED, Theme.RED_EDGE, Theme.RED_SOFT, Theme.RED_INK);

        Theme.attachHint(b3, I18n.t("impression_lbl"), I18n.t("hint_impression"));
        Theme.attachHint(b2, I18n.t("impression_lbl"), I18n.t("hint_impression"));
        Theme.attachHint(b1, I18n.t("impression_lbl"), I18n.t("hint_impression"));

        b3.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                impressionVal = (impressionVal != null && impressionVal == 3) ? null : 3;
                renderImpressionButtons();
            }
        });
        b2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                impressionVal = (impressionVal != null && impressionVal == 2) ? null : 2;
                renderImpressionButtons();
            }
        });
        b1.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                impressionVal = (impressionVal != null && impressionVal == 1) ? null : 1;
                renderImpressionButtons();
            }
        });
        int bh = Theme.dp(host, isShortLandscape() ? 34 : 45);
        b3.setLayoutParams(new LinearLayout.LayoutParams(0, bh, 1f));
        b2.setLayoutParams(new LinearLayout.LayoutParams(0, bh, 1f));
        b1.setLayoutParams(new LinearLayout.LayoutParams(0, bh, 1f));
        impRow.addView(Theme.row(host, 6, b3, b2, b1));
    }

    private void renderAttentionButtons() {
        attRow.removeAllViews();
        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        boolean wrapTwoRows = widthDp < 440;

        int bh = Theme.dp(host, isShortLandscape() ? 34 : 45);
        Button okB = Theme.greenBtn(host, I18n.t("att_ok"), attentionVal != null && attentionVal == 0);
        Button warnB = Theme.dangerBtn(host, I18n.t("att_warn"), attentionVal != null && attentionVal == 1);
        for (Button btn : new Button[]{okB, warnB}) {
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            btn.setIncludeFontPadding(false);
            btn.setSingleLine(true);
            btn.setMaxLines(1);
            btn.setMinHeight(bh);
            btn.setMinimumHeight(bh);
            btn.setPadding(Theme.dp(host, 6), Theme.dp(host, 2), Theme.dp(host, 6), Theme.dp(host, 2));
        }
        Theme.attachHint(okB, I18n.t("attention_lbl"), I18n.t("hint_attention"));
        Theme.attachHint(warnB, I18n.t("attention_lbl"), I18n.t("hint_attention"));

        okB.setLayoutParams(new LinearLayout.LayoutParams(0, bh, wrapTwoRows ? 1f : 0.95f));
        warnB.setLayoutParams(new LinearLayout.LayoutParams(0, bh, wrapTwoRows ? 1f : 0.95f));
        okB.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                attentionVal = 0;
                renderAttentionButtons();
            }
        });
        warnB.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                attentionVal = 1;
                renderAttentionButtons();
            }
        });
        if (notesToggleBtn.getParent() instanceof ViewGroup) {
            ((ViewGroup) notesToggleBtn.getParent()).removeView(notesToggleBtn);
        }
        notesToggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        notesToggleBtn.setPadding(Theme.dp(host, 6), Theme.dp(host, 2), Theme.dp(host, 6), Theme.dp(host, 2));
        if (wrapTwoRows) {
            attRow.addView(Theme.row(host, 6, okB, warnB), Theme.lpMatchWrap(host, 0));
            notesToggleBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, bh));
            attRow.addView(notesToggleBtn, Theme.lpMatchWrap(host, 5));
        } else {
            notesToggleBtn.setLayoutParams(new LinearLayout.LayoutParams(0, bh, 1.35f));
            attRow.addView(Theme.row(host, 6, okB, warnB, notesToggleBtn));
        }
    }

    private Button buildChoiceBtn(String text, boolean selected, int fillSel, int edgeSel, int fillUn, int inkUn) {
        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        Button b = Theme.outlineBtn(host, text);
        int bh = Theme.dp(host, isShortLandscape() ? 34 : 45);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, widthDp < 440 ? 15 : 16);
        b.setIncludeFontPadding(false);
        b.setSingleLine(true);
        b.setMinHeight(bh);
        b.setMinimumHeight(bh);
        b.setPadding(Theme.dp(host, widthDp < 440 ? 6 : 8), Theme.dp(host, 2), Theme.dp(host, widthDp < 440 ? 6 : 8), Theme.dp(host, 2));
        if (selected) {
            boolean darkInk = (fillSel == Theme.ACCENT);
            b.setTextColor(darkInk ? Theme.ACCENT_INK : Color.WHITE);
            Theme.setBgKeepPadding(b, Theme.stateBox(host, fillSel, fillSel, edgeSel, edgeSel, 2, 10));
        } else {
            b.setTextColor(inkUn);
            Theme.setBgKeepPadding(b, Theme.stateBox(host, fillUn, fillSel, edgeSel, edgeSel, 2, 10));
        }
        return b;
    }

    public void render() {
        Models.HiveItem h = host.getSelectedHive();
        hiveSelectBtn.setText((h != null ? h.name : I18n.t("select_hive")) + " ▼");
        if (editingServerId == 0 && !customTimeChosen && itemValues.isEmpty() && impressionVal == null && notesVal.length() == 0) {
            inspectionTimeMs = System.currentTimeMillis();
            updateDateTimeButtons();
        }

        if (editingServerId > 0) {
            editingBannerTv.setText(I18n.t("editing_banner") + Theme.ltr(String.valueOf(editingServerId)));
            editingBannerTv.setVisibility(View.VISIBLE);
            saveBtn.setText(I18n.t("update_inspection"));
            cancelEditBtn.setVisibility(View.VISIBLE);
        } else {
            editingBannerTv.setVisibility(View.GONE);
            saveBtn.setText(I18n.t("save_inspection"));
            cancelEditBtn.setVisibility(View.GONE);
        }
        Theme.updateRowGaps(saveCancelRow, 8);

        if (!showHistory) {
            renderChecklistSections();
        } else {
            renderHistoryList();
        }
    }

    private void renderChecklistSections() {
        checklistHost.removeAllViews();
        if (host.isPublicDashboardMode()) {
            LinearLayout warn = Theme.softBox(host, Theme.ACCENT_SOFT, Theme.ACCENT_EDGE);
            warn.addView(Theme.label(host, I18n.t("public_view_no_inspect"), 18, Theme.ACCENT_INK, true));
            checklistHost.addView(warn);
            return;
        }

        Models.ChecklistSpec spec = host.getChecklist();
        if (spec == null || spec.categories.isEmpty()) {
            LinearLayout info = Theme.compactCard(host);
            info.addView(Theme.label(host, I18n.t("checklist_empty"), 17, Theme.DIM, true));
            checklistHost.addView(info);
            return;
        }

        DisplayMetrics dm = host.getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / dm.density);
        int cols = widthDp >= 560 ? 2 : 1;

        List<View> pendingRow = new ArrayList<View>();
        int hdrH = Theme.dp(host, isShortLandscape() ? 34 : 45);
        for (final Models.ChecklistCategory rootCat : spec.categories) {
            int filledCount = countFilled(rootCat);
            boolean expanded = expandedRootCats.contains(rootCat.id);
            String title = (expanded ? "−  " : "+  ") + I18n.categoryLabel(rootCat)
                    + (filledCount > 0 ? " (" + Theme.ltr(String.valueOf(filledCount)) + ")" : "");
            Button hdrBtn = filledCount > 0 && !expanded
                    ? Theme.activeBtn(host, title)
                    : Theme.softBtn(host, title);
            hdrBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            hdrBtn.setIncludeFontPadding(false);
            hdrBtn.setSingleLine(true);
            hdrBtn.setMinHeight(hdrH);
            hdrBtn.setMinimumHeight(hdrH);
            hdrBtn.setPadding(Theme.dp(host, 10), Theme.dp(host, 4), Theme.dp(host, 10), Theme.dp(host, 4));
            hdrBtn.setGravity(Theme.startGravity() | Gravity.CENTER_VERTICAL);
            hdrBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (expandedRootCats.contains(rootCat.id)) expandedRootCats.remove(rootCat.id);
                    else expandedRootCats.add(rootCat.id);
                    renderChecklistSections();
                }
            });
            if (rootCat.description != null && rootCat.description.length() > 0) {
                Theme.attachHint(hdrBtn, I18n.categoryLabel(rootCat), rootCat.description);
            }

            if (expanded || cols == 1) {
                if (!pendingRow.isEmpty()) {
                    View first = pendingRow.remove(0);
                    View spacer = new View(host);
                    first.setLayoutParams(new LinearLayout.LayoutParams(0, hdrH, 1f));
                    spacer.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(host, 1), 1f));
                    checklistHost.addView(Theme.row(host, 6, first, spacer), Theme.lpMatchWrap(host, checklistHost.getChildCount() == 0 ? 0 : 6));
                }
                if (expanded) {
                    LinearLayout sectionCard = Theme.compactCard(host);
                    sectionCard.addView(hdrBtn, Theme.lpMatchWrap(host, 0));
                    LinearLayout body = new LinearLayout(host);
                    body.setOrientation(LinearLayout.VERTICAL);
                    renderCategoryChildren(body, rootCat, false);
                    sectionCard.addView(body, Theme.lpMatchWrap(host, 6));
                    checklistHost.addView(sectionCard, Theme.lpMatchWrap(host, checklistHost.getChildCount() == 0 ? 0 : 6));
                } else {
                    checklistHost.addView(hdrBtn, Theme.lpMatchWrap(host, checklistHost.getChildCount() == 0 ? 0 : 6));
                }
            } else {
                pendingRow.add(hdrBtn);
                if (pendingRow.size() == 2) {
                    View b1 = pendingRow.get(0);
                    View b2 = pendingRow.get(1);
                    b1.setLayoutParams(new LinearLayout.LayoutParams(0, hdrH, 1f));
                    b2.setLayoutParams(new LinearLayout.LayoutParams(0, hdrH, 1f));
                    checklistHost.addView(Theme.row(host, 6, b1, b2), Theme.lpMatchWrap(host, checklistHost.getChildCount() == 0 ? 0 : 6));
                    pendingRow.clear();
                }
            }
        }
        if (!pendingRow.isEmpty()) {
            View first = pendingRow.get(0);
            View spacer = new View(host);
            first.setLayoutParams(new LinearLayout.LayoutParams(0, hdrH, 1f));
            spacer.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(host, 1), 1f));
            checklistHost.addView(Theme.row(host, 6, first, spacer), Theme.lpMatchWrap(host, checklistHost.getChildCount() == 0 ? 0 : 6));
        }
    }

    private void renderCategoryChildren(LinearLayout parent, Models.ChecklistCategory cat, boolean nested) {
        if (cat.children.isEmpty()) {
            if (!"label".equals(cat.input) && cat.input.length() > 0) {
                parent.addView(buildInputControl(cat), Theme.lpMatchWrap(host, 8));
            }
            return;
        }
        for (Models.ChecklistCategory child : cat.children) {
            if ("label".equals(child.input) || child.input.length() == 0) {
                TextView subTitle = Theme.label(host, I18n.categoryLabel(child), nested ? 17 : 19, Theme.BLUE_INK, true);
                if (child.description != null && child.description.length() > 0) {
                    Theme.attachHint(subTitle, I18n.categoryLabel(child), child.description);
                }
                parent.addView(subTitle, Theme.lpMatchWrap(host, 8));
                renderCategoryChildren(parent, child, true);
            } else {
                parent.addView(buildInputControl(child), Theme.lpMatchWrap(host, 8));
            }
        }
    }

    private View buildInputControl(final Models.ChecklistCategory item) {
        LinearLayout box = Theme.softBox(host, Theme.SURFACE_2, Theme.BORDER);
        int bp = Theme.dp(host, 8);
        box.setPadding(bp, bp, bp, bp);
        String lbl = I18n.categoryLabel(item) + (item.unit.length() > 0 ? " (" + item.unit + ")" : "");
        String desc = (item.description != null && item.description.length() > 0) ? item.description : lbl;
        Theme.attachHint(box, lbl, desc);

        TextView lblTv = Theme.label(host, lbl, 18, Theme.TEXT, true);
        View titleView;
        if (item.description != null && item.description.length() > 0) {
            lblTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button infoB = Theme.helpBtn(host, lbl, item.description);
            titleView = Theme.row(host, 6, lblTv, infoB);
        } else {
            titleView = lblTv;
        }

        final String inp = item.input;
        if ("boolean".equals(inp) || "boolean_yes_red".equals(inp) || "list_item".equals(inp)) {
            final LinearLayout childHolder = new LinearLayout(host);
            childHolder.setOrientation(LinearLayout.VERTICAL);
            final LinearLayout btnHolder = new LinearLayout(host);
            btnHolder.setOrientation(LinearLayout.VERTICAL);

            final Runnable[] redraw = new Runnable[1];
            redraw[0] = new Runnable() {
                @Override
                public void run() {
                    btnHolder.removeAllViews();
                    Object cur = itemValues.get(item.id);
                    boolean isYes = cur != null && "1".equals(String.valueOf(cur));
                    boolean isNo = cur != null && "0".equals(String.valueOf(cur));

                    Button yesBtn = "boolean_yes_red".equals(inp)
                            ? Theme.dangerBtn(host, I18n.t("yes"), isYes)
                            : Theme.greenBtn(host, I18n.t("yes"), isYes);
                    Button noBtn = "boolean_yes_red".equals(inp)
                            ? Theme.greenBtn(host, I18n.t("no"), isNo)
                            : Theme.dangerBtn(host, I18n.t("no"), isNo);
                    int ynH = Theme.dp(host, 45);
                    yesBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                    noBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                    yesBtn.setPadding(Theme.dp(host, 6), Theme.dp(host, 2), Theme.dp(host, 6), Theme.dp(host, 2));
                    noBtn.setPadding(Theme.dp(host, 6), Theme.dp(host, 2), Theme.dp(host, 6), Theme.dp(host, 2));
                    yesBtn.setMinHeight(ynH); yesBtn.setMinimumHeight(ynH);
                    noBtn.setMinHeight(ynH); noBtn.setMinimumHeight(ynH);

                    yesBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ynH, 1f));
                    noBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ynH, 1f));
                    yesBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            Object c = itemValues.get(item.id);
                            if (c != null && "1".equals(String.valueOf(c))) itemValues.remove(item.id);
                            else itemValues.put(item.id, 1);
                            redraw[0].run();
                        }
                    });
                    noBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            Object c = itemValues.get(item.id);
                            if (c != null && "0".equals(String.valueOf(c))) itemValues.remove(item.id);
                            else itemValues.put(item.id, 0);
                            redraw[0].run();
                        }
                    });
                    btnHolder.addView(Theme.row(host, 8, yesBtn, noBtn));
                    childHolder.setVisibility(isYes && !item.children.isEmpty() ? View.VISIBLE : View.GONE);
                }
            };
            redraw[0].run();

            titleView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.65f));
            btnHolder.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f));
            box.addView(Theme.row(host, 8, titleView, btnHolder), Theme.lpMatchWrap(host, 0));

            if (!item.children.isEmpty()) {
                renderCategoryChildren(childHolder, item, true);
                box.addView(childHolder, Theme.lpMatchWrap(host, 8));
            }
        } else if (inp.startsWith("number_0") || "number".equals(inp) || "number_positive".equals(inp) || "number_negative".equals(inp)
                || inp.startsWith("number_1") || inp.startsWith("number_2") || inp.startsWith("number_3") || "square_25cm2".equals(inp)) {
            final int dec = inp.contains("1_decimals") || "square_25cm2".equals(inp) ? 1
                    : (inp.contains("2_decimals") ? 2 : (inp.contains("3_decimals") ? 3 : 0));
            final double step = dec == 1 ? 0.1 : (dec == 2 ? 0.01 : (dec == 3 ? 0.001 : 1.0));
            final boolean onlyPos = "number_positive".equals(inp);
            final boolean onlyNeg = "number_negative".equals(inp);

            final EditText numEt = Theme.input(host, "—", true, false);
            numEt.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
            numEt.setGravity(Gravity.CENTER);
            Object cur = itemValues.get(item.id);
            if (cur != null) numEt.setText(String.valueOf(cur));

            numEt.addTextChangedListener(new SimpleWatcher() {
                @Override public void afterTextChanged(Editable s) {
                    String txt = s.toString().trim();
                    if (txt.length() == 0) itemValues.remove(item.id);
                    else {
                        try {
                            double v = Double.parseDouble(txt);
                            itemValues.put(item.id, dec == 0 ? (int) Math.round(v) : v);
                        } catch (Throwable ignored) {}
                    }
                }
            });

            DisplayMetrics dm = host.getResources().getDisplayMetrics();
            int widthDp = Math.round(dm.widthPixels / dm.density);
            boolean wideRow = widthDp >= 760;

            int numH = Theme.dp(host, 45);
            Button minusBtn = Theme.outlineBtn(host, "−");
            minusBtn.setMinHeight(numH); minusBtn.setMinimumHeight(numH);
            minusBtn.setLayoutParams(new LinearLayout.LayoutParams(0, numH, wideRow ? 0.6f : 0.75f));
            minusBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    double curV = parseCurDouble(itemValues.get(item.id), 0);
                    double next = curV - step;
                    if (onlyPos && next < 0) next = 0;
                    String f = dec == 0 ? String.valueOf((int) Math.round(next)) : I18n.formatDecimal(next, dec);
                    numEt.setText(f);
                }
            });

            Button plusBtn = Theme.outlineBtn(host, "+");
            plusBtn.setMinHeight(numH); plusBtn.setMinimumHeight(numH);
            plusBtn.setLayoutParams(new LinearLayout.LayoutParams(0, numH, wideRow ? 0.6f : 0.75f));
            plusBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    double curV = parseCurDouble(itemValues.get(item.id), 0);
                    double next = curV + step;
                    if (onlyNeg && next > 0) next = 0;
                    String f = dec == 0 ? String.valueOf((int) Math.round(next)) : I18n.formatDecimal(next, dec);
                    numEt.setText(f);
                }
            });

            Button clrBtn = Theme.softBtn(host, "×");
            clrBtn.setMinHeight(numH); clrBtn.setMinimumHeight(numH);
            clrBtn.setLayoutParams(new LinearLayout.LayoutParams(0, numH, wideRow ? 0.5f : 0.6f));
            clrBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    numEt.setText("");
                    itemValues.remove(item.id);
                }
            });

            if (wideRow) {
                titleView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.7f));
                numEt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
                box.addView(Theme.row(host, 6, titleView, minusBtn, numEt, plusBtn, clrBtn), Theme.lpMatchWrap(host, 0));
            } else {
                box.addView(titleView, Theme.lpMatchWrap(host, 0));
                numEt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                box.addView(Theme.row(host, 6, minusBtn, numEt, plusBtn, clrBtn), Theme.lpMatchWrap(host, 6));
            }
        } else {
            box.addView(titleView);
            if ("score".equals(inp) || "smileys_3".equals(inp) || "score_amount".equals(inp) || "score_quality".equals(inp) || "grade".equals(inp)) {
                final int maxScore = "smileys_3".equals(inp) ? 3 : (("score_amount".equals(inp) || "score_quality".equals(inp)) ? 4 : ("grade".equals(inp) ? 10 : 5));
                final LinearLayout rowHost = new LinearLayout(host);
                rowHost.setOrientation(LinearLayout.VERTICAL);
                final Runnable[] redraw = new Runnable[1];
                redraw[0] = new Runnable() {
                    @Override public void run() {
                        rowHost.removeAllViews();
                        int[] vals = maxScore == 10 ? new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10} : new int[maxScore];
                        if (maxScore != 10) for (int i = 0; i < maxScore; i++) vals[i] = i + 1;
                        int split = maxScore > 5 ? 5 : vals.length;
                        for (int off = 0; off < vals.length; off += split) {
                            List<View> rowBtns = new ArrayList<View>();
                            for (int j = off; j < Math.min(vals.length, off + split); j++) {
                                final int scoreVal = vals[j];
                                Object cur = itemValues.get(item.id);
                                boolean sel = cur != null && String.valueOf(scoreVal).equals(String.valueOf(cur));
                                Button b = sel ? Theme.activeBtn(host, String.valueOf(scoreVal)) : Theme.outlineBtn(host, String.valueOf(scoreVal));
                                b.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                b.setOnClickListener(new View.OnClickListener() {
                                    @Override public void onClick(View v) {
                                        Object c = itemValues.get(item.id);
                                        if (c != null && String.valueOf(scoreVal).equals(String.valueOf(c))) itemValues.remove(item.id);
                                        else itemValues.put(item.id, scoreVal);
                                        redraw[0].run();
                                    }
                                });
                                rowBtns.add(b);
                            }
                            rowHost.addView(Theme.row(host, 8, rowBtns.toArray(new View[0])), Theme.lpMatchWrap(host, off == 0 ? 0 : 8));
                        }
                    }
                };
                redraw[0].run();
                box.addView(rowHost, Theme.lpMatchWrap(host, 8));
            } else if ("number_percentage".equals(inp) || "slider".equals(inp) || "number_degrees".equals(inp)) {
                final int[] presets = "number_degrees".equals(inp) ? new int[]{-90, 0, 45, 90, 180} : new int[]{0, 25, 50, 75, 100};
                final LinearLayout rowHost = new LinearLayout(host);
                rowHost.setOrientation(LinearLayout.VERTICAL);
                final Runnable[] redraw = new Runnable[1];
                redraw[0] = new Runnable() {
                    @Override public void run() {
                        rowHost.removeAllViews();
                        List<View> btns = new ArrayList<View>();
                        for (final int pv : presets) {
                            Object cur = itemValues.get(item.id);
                            boolean sel = cur != null && String.valueOf(pv).equals(String.valueOf(cur));
                            String suffix = "number_degrees".equals(inp) ? "°" : "%";
                            Button b = sel ? Theme.activeBtn(host, pv + suffix) : Theme.outlineBtn(host, pv + suffix);
                            b.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            b.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    Object c = itemValues.get(item.id);
                                    if (c != null && String.valueOf(pv).equals(String.valueOf(c))) itemValues.remove(item.id);
                                    else itemValues.put(item.id, pv);
                                    redraw[0].run();
                                }
                            });
                            btns.add(b);
                        }
                        rowHost.addView(Theme.row(host, 6, btns.toArray(new View[0])));
                    }
                };
                redraw[0].run();
                box.addView(rowHost, Theme.lpMatchWrap(host, 8));
            } else if ("select".equals(inp) || "options".equals(inp)) {
                final List<Models.ChecklistCategory> flat = new ArrayList<Models.ChecklistCategory>();
                flattenOptions(item.children, flat);
                final Button pickBtn = Theme.outlineBtn(host, I18n.t("choose_option") + "  ▼");
                Object cur = itemValues.get(item.id);
                if (cur != null) {
                    for (Models.ChecklistCategory opt : flat) {
                        if (String.valueOf(opt.id).equals(String.valueOf(cur))) {
                            pickBtn.setText(I18n.categoryLabel(opt) + "  ▼");
                            pickBtn.setBackgroundDrawable(Theme.stateBox(host, Theme.ACCENT_SOFT, Theme.ACCENT, Theme.ACCENT_EDGE, Theme.ACCENT_EDGE, 3, 12));
                            break;
                        }
                    }
                }
                pickBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (flat.isEmpty()) return;
                        String[] names = new String[flat.size() + 1];
                        names[0] = "— " + I18n.t("clear") + " —";
                        for (int i = 0; i < flat.size(); i++) names[i + 1] = I18n.categoryLabel(flat.get(i));
                        new AlertDialog.Builder(host)
                                .setTitle(I18n.categoryLabel(item))
                                .setItems(names, new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface dialog, int which) {
                                        if (which == 0) {
                                            itemValues.remove(item.id);
                                            pickBtn.setText(I18n.t("choose_option") + "  ▼");
                                            pickBtn.setBackgroundDrawable(Theme.stateBox(host, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.ACCENT_EDGE, 3, 12));
                                        } else {
                                            Models.ChecklistCategory chosen = flat.get(which - 1);
                                            itemValues.put(item.id, chosen.id);
                                            pickBtn.setText(I18n.categoryLabel(chosen) + "  ▼");
                                            pickBtn.setBackgroundDrawable(Theme.stateBox(host, Theme.ACCENT_SOFT, Theme.ACCENT, Theme.ACCENT_EDGE, Theme.ACCENT_EDGE, 3, 12));
                                        }
                                    }
                                }).show();
                    }
                });
                box.addView(pickBtn, Theme.lpMatchWrap(host, 8));
            } else if ("list".equals(inp)) {
                final List<Models.ChecklistCategory> opts = new ArrayList<Models.ChecklistCategory>();
                flattenOptions(item.children, opts);
                final LinearLayout listHost = new LinearLayout(host);
                listHost.setOrientation(LinearLayout.VERTICAL);
                final Runnable[] redraw = new Runnable[1];
                redraw[0] = new Runnable() {
                    @Override public void run() {
                        listHost.removeAllViews();
                        Set<String> selected = new HashSet<String>();
                        Object cur = itemValues.get(item.id);
                        if (cur != null) {
                            for (String part : String.valueOf(cur).split(",")) {
                                if (part.trim().length() > 0) selected.add(part.trim());
                            }
                        }
                        for (final Models.ChecklistCategory opt : opts) {
                            final String idStr = String.valueOf(opt.id);
                            boolean on = selected.contains(idStr);
                            Button b = on
                                    ? Theme.activeBtn(host, "✓  " + I18n.categoryLabel(opt))
                                    : Theme.outlineBtn(host, I18n.categoryLabel(opt));
                            b.setGravity(Theme.startGravity() | Gravity.CENTER_VERTICAL);
                            b.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    Set<String> next = new HashSet<String>();
                                    Object c = itemValues.get(item.id);
                                    if (c != null) {
                                        for (String p : String.valueOf(c).split(",")) {
                                            if (p.trim().length() > 0) next.add(p.trim());
                                        }
                                    }
                                    if (next.contains(idStr)) next.remove(idStr);
                                    else next.add(idStr);
                                    if (next.isEmpty()) itemValues.remove(item.id);
                                    else {
                                        StringBuilder sb = new StringBuilder();
                                        for (String s : next) {
                                            if (sb.length() > 0) sb.append(",");
                                            sb.append(s);
                                        }
                                        itemValues.put(item.id, sb.toString());
                                    }
                                    redraw[0].run();
                                }
                            });
                            listHost.addView(b, Theme.lpMatchWrap(host, 6));
                        }
                    }
                };
                redraw[0].run();
                box.addView(listHost, Theme.lpMatchWrap(host, 8));
            } else if ("select_hive".equals(inp)) {
                final List<Models.HiveItem> allHives = host.getHives();
                final Button pickBtn = Theme.outlineBtn(host, I18n.t("choose_option") + "  ▼");
                Object cur = itemValues.get(item.id);
                if (cur != null && String.valueOf(cur).length() > 0) {
                    pickBtn.setText(String.valueOf(cur) + "  ▼");
                    Theme.setBgKeepPadding(pickBtn, Theme.stateBox(host, Theme.ACCENT_SOFT, Theme.ACCENT, Theme.ACCENT_EDGE, Theme.ACCENT_EDGE, 3, 12));
                }
                pickBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (allHives == null || allHives.isEmpty()) return;
                        final String[] names = new String[allHives.size() + 1];
                        names[0] = "— " + I18n.t("clear") + " —";
                        for (int i = 0; i < allHives.size(); i++) {
                            Models.HiveItem hv = allHives.get(i);
                            names[i + 1] = hv.name + (hv.locationName.length() > 0 ? " (" + hv.locationName + ")" : "");
                        }
                        new AlertDialog.Builder(host)
                                .setTitle(I18n.categoryLabel(item))
                                .setItems(names, new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface dialog, int which) {
                                        if (which == 0) {
                                            itemValues.remove(item.id);
                                            pickBtn.setText(I18n.t("choose_option") + "  ▼");
                                            Theme.setBgKeepPadding(pickBtn, Theme.stateBox(host, Theme.SURFACE, Theme.ACCENT_SOFT, Theme.BORDER_STRONG, Theme.ACCENT_EDGE, 3, 12));
                                        } else {
                                            Models.HiveItem chosen = allHives.get(which - 1);
                                            itemValues.put(item.id, chosen.name);
                                            pickBtn.setText(chosen.name + "  ▼");
                                            Theme.setBgKeepPadding(pickBtn, Theme.stateBox(host, Theme.ACCENT_SOFT, Theme.ACCENT, Theme.ACCENT_EDGE, Theme.ACCENT_EDGE, 3, 12));
                                        }
                                    }
                                }).show();
                    }
                });
                box.addView(pickBtn, Theme.lpMatchWrap(host, 8));
            } else {
                EditText et = Theme.input(host, I18n.categoryLabel(item), false, "text".equals(inp));
                Object cur = itemValues.get(item.id);
                if (cur != null) et.setText(String.valueOf(cur));
                et.addTextChangedListener(new SimpleWatcher() {
                    @Override public void afterTextChanged(Editable s) {
                        String txt = s.toString();
                        if (txt.trim().length() == 0) itemValues.remove(item.id);
                        else itemValues.put(item.id, txt);
                    }
                });
                box.addView(et, Theme.lpMatchWrap(host, 8));
            }
        }
        return box;
    }

    private void flattenOptions(List<Models.ChecklistCategory> src, List<Models.ChecklistCategory> dst) {
        if (src == null) return;
        for (Models.ChecklistCategory c : src) {
            if (c.children.isEmpty() || "list_item".equals(c.input)) {
                dst.add(c);
            } else {
                flattenOptions(c.children, dst);
            }
        }
    }

    private int countFilled(Models.ChecklistCategory cat) {
        int c = itemValues.containsKey(cat.id) ? 1 : 0;
        for (Models.ChecklistCategory ch : cat.children) c += countFilled(ch);
        return c;
    }

    private static double parseCurDouble(Object o, double fallback) {
        if (o == null) return fallback;
        try { return Double.parseDouble(String.valueOf(o)); }
        catch (Throwable ignored) { return fallback; }
    }

    private void submitInspection() {
        Models.HiveItem h = host.getSelectedHive();
        if (h == null || host.isPublicDashboardMode()) {
            host.showBanner(I18n.t("public_view_no_inspect"), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
            return;
        }
        try {
            JSONObject payload = new JSONObject();
            String dateStr = df.format(new Date(inspectionTimeMs));
            payload.put("date", dateStr);

            JSONArray hids = new JSONArray();
            hids.put(h.id);
            payload.put("hive_ids", hids);
            if (h.locationId > 0) payload.put("location_id", h.locationId);

            Models.ChecklistSpec cl = host.getChecklist();
            if (cl != null && cl.id > 0) payload.put("checklist_id", cl.id);
            if (editingServerId > 0) payload.put("id", editingServerId);

            payload.put("impression", impressionVal != null ? impressionVal : -1);
            payload.put("attention", attentionVal != null ? attentionVal : -1);
            if (notesVal.trim().length() > 0) payload.put("notes", notesVal.trim());
            if (reminderVal.trim().length() > 0) payload.put("reminder", reminderVal.trim());
            if (reminderDateVal.trim().length() > 0) payload.put("reminder_date", reminderDateVal.trim());

            JSONObject itemsObj = new JSONObject();
            if (cl != null && !cl.categoryIds.isEmpty()) {
                for (Integer cid : cl.categoryIds) {
                    itemsObj.put(String.valueOf(cid), JSONObject.NULL);
                }
            } else {
                itemsObj.put("0", JSONObject.NULL);
            }
            for (Map.Entry<Integer, Object> e : itemValues.entrySet()) {
                itemsObj.put(String.valueOf(e.getKey()), e.getValue());
            }
            payload.put("items", itemsObj);

            saveBtn.setEnabled(false);
            saveBtn.setText(I18n.t("saving"));
            host.submitInspectionPayload(payload, h);
        } catch (Throwable t) {
            host.showBanner(t.getMessage(), Theme.RED_SOFT, Theme.RED_INK, Theme.RED);
            saveBtn.setEnabled(true);
            saveBtn.setText(I18n.t(editingServerId > 0 ? "update_inspection" : "save_inspection"));
        }
    }

    public void onSubmitFinished(boolean reset) {
        saveBtn.setEnabled(true);
        if (reset) {
            resetForm();
        }
        render();
    }

    public void resetForm() {
        editingServerId = 0;
        inspectionTimeMs = System.currentTimeMillis();
        customTimeChosen = false;
        updateDateTimeButtons();
        impressionVal = null;
        attentionVal = 0;
        notesVal = "";
        reminderVal = "";
        reminderDateVal = "";
        notesInput.setText("");
        reminderInput.setText("");
        reminderDateBtn.setText(I18n.t("reminder_date_pick"));
        itemValues.clear();
        expandedRootCats.clear();
        notesExpanded = false;
        updateNotesVisibility();
        renderImpressionButtons();
        renderAttentionButtons();
    }

    public void loadInspectionForEdit(JSONObject detail) {
        if (detail == null) return;
        resetForm();
        editingServerId = detail.optInt("id", 0);
        String createdAt = detail.optString("created_at", "");
        if (createdAt.length() >= 16) {
            try {
                Date parsed = df.parse(createdAt.substring(0, 16));
                if (parsed != null) {
                    inspectionTimeMs = parsed.getTime();
                    customTimeChosen = true;
                    updateDateTimeButtons();
                }
            } catch (Throwable ignored) {}
        }
        if (!detail.isNull("impression")) impressionVal = detail.optInt("impression");
        if (!detail.isNull("attention")) attentionVal = detail.optInt("attention");
        notesVal = detail.isNull("notes") ? "" : detail.optString("notes", "");
        reminderVal = detail.isNull("reminder") ? "" : detail.optString("reminder", "");
        reminderDateVal = detail.isNull("reminder_date") ? "" : detail.optString("reminder_date", "");
        notesInput.setText(notesVal);
        reminderInput.setText(reminderVal);
        reminderDateBtn.setText(reminderDateVal.length() >= 10 ? Theme.ltr(reminderDateVal.substring(0, 10) + " ▼") : I18n.t("reminder_date_pick"));
        if (notesVal.length() > 0 || reminderVal.length() > 0 || reminderDateVal.length() > 0) {
            notesExpanded = true;
            updateNotesVisibility();
        }

        JSONArray items = detail.optJSONArray("items");
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                int catId = it.optInt("category_id", 0);
                if (catId > 0 && !it.isNull("value")) {
                    itemValues.put(catId, it.optString("value"));
                }
            }
        }
        renderImpressionButtons();
        renderAttentionButtons();
        showHistory = false;
        updateModeTabs();
        render();
    }

    private void renderHistoryList() {
        historyHost.removeAllViews();

        JSONArray pending = host.getStore().getPendingInspections();
        if (pending.length() > 0) {
            LinearLayout pendBanner = Theme.softBox(host, Theme.ACCENT_SOFT, Theme.ACCENT_EDGE);
            pendBanner.addView(Theme.label(host, I18n.t("pending_sync_pill") + pending.length(), 19, Theme.ACCENT_INK, true));
            Button syncBtn = Theme.primaryPill(host, I18n.t("sync_pending_btn") + " (" + pending.length() + ")");
            syncBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    host.syncPendingInspections();
                }
            });
            pendBanner.addView(syncBtn, Theme.lpMatchWrap(host, 10));
            historyHost.addView(pendBanner, Theme.lpMatchWrap(host, 0));

            for (int i = pending.length() - 1; i >= 0; i--) {
                JSONObject entry = pending.optJSONObject(i);
                if (entry == null) continue;
                JSONObject p = entry.optJSONObject("payload");
                if (p == null) continue;
                LinearLayout card = Theme.card(host);
                card.setBackgroundDrawable(Theme.box(host, Theme.ACCENT_SOFT, Theme.ACCENT_EDGE, 3, 18));
                card.addView(Theme.label(host, I18n.t("pending_badge"), 16, Theme.ACCENT_INK, true));
                String title = entry.optString("hive_name", "") + "  ·  " + Theme.ltr(p.optString("date", ""));
                card.addView(Theme.label(host, title, 19, Theme.TEXT, true), Theme.lpMatchWrap(host, 4));
                String note = p.optString("notes", "");
                if (note.length() > 0) card.addView(Theme.label(host, note, 17, Theme.DIM, false), Theme.lpMatchWrap(host, 6));
                historyHost.addView(card, Theme.lpMatchWrap(host, 12));
            }
        }

        List<Models.InspectionSummary> list = host.getHiveInspections();
        if (list == null || list.isEmpty()) {
            LinearLayout empty = Theme.card(host);
            empty.addView(Theme.label(host, I18n.t("no_inspections"), 18, Theme.DIM, true));
            historyHost.addView(empty, Theme.lpMatchWrap(host, 12));
            return;
        }

        for (final Models.InspectionSummary s : list) {
            LinearLayout card = Theme.card(host);
            List<View> topViews = new ArrayList<View>();
            TextView dateTv = Theme.mono(host, s.createdAt.length() > 16 ? s.createdAt.substring(0, 16) : s.createdAt, 19, Theme.TEXT, true);
            dateTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            topViews.add(dateTv);

            if (s.impression != null && s.impression >= 1 && s.impression <= 3) {
                String txt = s.impression == 3 ? I18n.t("imp_good") : (s.impression == 2 ? I18n.t("imp_avg") : I18n.t("imp_poor"));
                int bg = s.impression == 3 ? Theme.GREEN_SOFT : (s.impression == 2 ? Theme.ACCENT_SOFT : Theme.RED_SOFT);
                int fg = s.impression == 3 ? Theme.GREEN_INK : (s.impression == 2 ? Theme.ACCENT_INK : Theme.RED_INK);
                int bd = s.impression == 3 ? Theme.GREEN : (s.impression == 2 ? Theme.ACCENT_EDGE : Theme.RED);
                TextView impBadge = Theme.label(host, txt, 15, fg, true);
                impBadge.setBackgroundDrawable(Theme.box(host, bg, bd, 2, 999));
                impBadge.setPadding(Theme.dp(host, 10), Theme.dp(host, 4), Theme.dp(host, 10), Theme.dp(host, 4));
                topViews.add(impBadge);
            }

            if (s.attention != null && s.attention == 1) {
                TextView attBadge = Theme.label(host, I18n.t("needs_attention"), 15, Theme.RED_INK, true);
                attBadge.setBackgroundDrawable(Theme.box(host, Theme.RED_SOFT, Theme.RED, 2, 999));
                attBadge.setPadding(Theme.dp(host, 10), Theme.dp(host, 4), Theme.dp(host, 10), Theme.dp(host, 4));
                topViews.add(attBadge);
            }
            card.addView(Theme.row(host, 8, topViews.toArray(new View[0])));

            if (s.notes.length() > 0) {
                card.addView(Theme.label(host, s.notes, 18, Theme.TEXT, false), Theme.lpMatchWrap(host, 8));
            }
            if (!s.itemLines.isEmpty()) {
                LinearLayout itemsBox = Theme.softBox(host, Theme.SURFACE_2, Theme.BORDER);
                StringBuilder sb = new StringBuilder();
                for (int k = 0; k < s.itemLines.size(); k++) {
                    if (k > 0) sb.append("   ·   ");
                    sb.append(s.itemLines.get(k));
                }
                itemsBox.addView(Theme.label(host, sb.toString(), 16, Theme.DIM, true));
                card.addView(itemsBox, Theme.lpMatchWrap(host, 8));
            }
            if (s.reminder.length() > 0) {
                card.addView(Theme.label(host, "⏰ " + s.reminder + (s.reminderDate.length() > 0 ? " (" + Theme.ltr(s.reminderDate) + ")" : ""), 16, Theme.BLUE_INK, true), Theme.lpMatchWrap(host, 6));
            }

            Button editB = Theme.outlineBtn(host, I18n.t("edit_btn"));
            editB.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            editB.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    host.editInspectionById(s.id);
                }
            });

            Button delB = Theme.dangerBtn(host, I18n.t("delete_btn"), false);
            delB.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            delB.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    new AlertDialog.Builder(host)
                            .setMessage(I18n.t("confirm_delete"))
                            .setPositiveButton(I18n.t("yes"), new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface dialog, int which) {
                                    host.deleteInspectionById(s.id);
                                }
                            })
                            .setNegativeButton(I18n.t("no"), null)
                            .show();
                }
            });
            card.addView(Theme.row(host, 10, editB, delB), Theme.lpMatchWrap(host, 12));
            historyHost.addView(card, Theme.lpMatchWrap(host, 12));
        }
    }

    private void openHiveDialog() {
        final List<Models.HiveItem> hives = host.getHives();
        if (hives == null || hives.isEmpty()) return;
        String[] names = new String[hives.size()];
        for (int i = 0; i < hives.size(); i++) {
            Models.HiveItem h = hives.get(i);
            names[i] = h.name + (h.locationName.length() > 0 ? " (" + h.locationName + ")" : "");
        }
        new AlertDialog.Builder(host)
                .setTitle(I18n.t("select_hive"))
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        host.selectInspectHive(hives.get(which));
                    }
                }).show();
    }

    private abstract static class SimpleWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
    }
}
