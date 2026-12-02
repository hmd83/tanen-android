package eu.tanen.firehd8.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import eu.tanen.firehd8.i18n.I18n;
import eu.tanen.firehd8.model.Models;

/**
 * Zero-allocation Canvas time-series weight + optional temperature chart tuned for TI OMAP4430.
 */
public final class WeightChartView extends View {
    public interface OnPointSelectedListener {
        void onPointSelected(Models.SensorPoint point);
    }

    private final List<Models.SensorPoint> points = new ArrayList<Models.SensorPoint>();
    private boolean showTemp = false;
    private int selectedIdx = -1;
    private OnPointSelectedListener listener;

    private final Paint gridPaint = new Paint();
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tempPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cursorPaint = new Paint();
    private final Paint dotFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private final Path tempPath = new Path();

    private double minW = 0, maxW = 1;
    private double minT = 0, maxT = 1;
    private boolean hasTemp = false;

    public WeightChartView(Context ctx) {
        super(ctx);

        gridPaint.setColor(Theme.BORDER);
        gridPaint.setStrokeWidth(Theme.dp(ctx, 1));

        axisTextPaint.setColor(Theme.DIM);
        axisTextPaint.setTextSize(Theme.dp(ctx, 13));
        axisTextPaint.setTypeface(Typeface.MONOSPACE);

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Theme.ACCENT_SOFT);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setColor(Theme.ACCENT_EDGE);
        linePaint.setStrokeWidth(Theme.dp(ctx, 4));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        tempPaint.setStyle(Paint.Style.STROKE);
        tempPaint.setColor(Theme.RED);
        tempPaint.setStrokeWidth(Theme.dp(ctx, 2));
        tempPaint.setPathEffect(new DashPathEffect(new float[]{Theme.dp(ctx, 6), Theme.dp(ctx, 4)}, 0));

        cursorPaint.setColor(Theme.BLUE);
        cursorPaint.setStrokeWidth(Theme.dp(ctx, 2));

        dotFillPaint.setStyle(Paint.Style.FILL);
        dotFillPaint.setColor(Theme.ACCENT);

        dotStrokePaint.setStyle(Paint.Style.STROKE);
        dotStrokePaint.setColor(Theme.ACCENT_INK);
        dotStrokePaint.setStrokeWidth(Theme.dp(ctx, 3));

        emptyPaint.setColor(Theme.DIM);
        emptyPaint.setTextSize(Theme.dp(ctx, 17));
        emptyPaint.setTextAlign(Paint.Align.CENTER);
        emptyPaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void setOnPointSelectedListener(OnPointSelectedListener l) {
        this.listener = l;
    }

    public void setShowTemp(boolean show) {
        this.showTemp = show;
        invalidate();
    }

    public boolean isShowTemp() {
        return showTemp;
    }

    public void setSeries(List<Models.SensorPoint> newPoints) {
        points.clear();
        selectedIdx = -1;
        hasTemp = false;
        double loW = Double.MAX_VALUE, hiW = -Double.MAX_VALUE;
        double loT = Double.MAX_VALUE, hiT = -Double.MAX_VALUE;

        if (newPoints != null) {
            for (Models.SensorPoint p : newPoints) {
                points.add(p);
                if (p.weightKg != null) {
                    if (p.weightKg < loW) loW = p.weightKg;
                    if (p.weightKg > hiW) hiW = p.weightKg;
                }
                Double tv = p.tempIn != null ? p.tempIn : p.tempOut;
                if (tv != null) {
                    hasTemp = true;
                    if (tv < loT) loT = tv;
                    if (tv > hiT) hiT = tv;
                }
            }
        }
        if (loW == Double.MAX_VALUE) {
            minW = 0; maxW = 10;
        } else {
            double pad = Math.max(0.25, (hiW - loW) * 0.15);
            minW = loW - pad;
            maxW = hiW + pad;
        }
        if (!hasTemp) {
            minT = 0; maxT = 40;
        } else {
            double padT = Math.max(1.0, (hiT - loT) * 0.15);
            minT = loT - padT;
            maxT = hiT + padT;
        }
        invalidate();
    }

    private float downX, downY;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (points.isEmpty()) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = event.getX();
            downY = event.getY();
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            scrubAtX(event.getX());
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            float dx = Math.abs(event.getX() - downX);
            float dy = Math.abs(event.getY() - downY);
            if (dy > dx && dy > Theme.dp(getContext(), 12)) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return false;
            }
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            scrubAtX(event.getX());
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void scrubAtX(float x) {
        float left = Theme.dp(getContext(), 64);
        float right = getWidth() - Theme.dp(getContext(), showTemp && hasTemp ? 52 : 18);
        float chartW = Math.max(1f, right - left);
        float ratio = (x - left) / chartW;
        ratio = Math.max(0f, Math.min(1f, ratio));
        int rawIdx = Math.round(ratio * (points.size() - 1));
        int idx = findNearestValidIndex(rawIdx);
        if (idx != selectedIdx && idx >= 0 && idx < points.size()) {
            selectedIdx = idx;
            invalidate();
            if (listener != null) listener.onPointSelected(points.get(idx));
        }
    }

    private int findNearestValidIndex(int target) {
        if (points.isEmpty()) return -1;
        int best = target;
        int bestDist = Integer.MAX_VALUE;
        for (int i = 0; i < points.size(); i++) {
            Models.SensorPoint p = points.get(i);
            if (p.weightKg != null || p.tempIn != null || p.tempOut != null) {
                int d = Math.abs(i - target);
                if (d < bestDist) {
                    bestDist = d;
                    best = i;
                }
            }
        }
        return best;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float padLeft = Theme.dp(getContext(), 64);
        float padRight = Theme.dp(getContext(), showTemp && hasTemp ? 52 : 18);
        float padTop = Theme.dp(getContext(), 10);
        float padBot = Theme.dp(getContext(), 24);
        float cw = Math.max(1f, w - padLeft - padRight);
        float ch = Math.max(1f, h - padTop - padBot);

        // Draw 4 horizontal gridlines & left Y-axis labels
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);
        for (int g = 0; g <= 3; g++) {
            float frac = g / 3f;
            float y = padTop + ch * (1f - frac);
            canvas.drawLine(padLeft, y, padLeft + cw, y, gridPaint);
            double val = minW + (maxW - minW) * frac;
            axisTextPaint.setColor(Theme.DIM);
            canvas.drawText(I18n.formatDecimal(val, 1), padLeft - Theme.dp(getContext(), 6), y + Theme.dp(getContext(), 4), axisTextPaint);

            if (showTemp && hasTemp && (g == 0 || g == 3)) {
                axisTextPaint.setTextAlign(Paint.Align.LEFT);
                axisTextPaint.setColor(Theme.RED);
                double tVal = minT + (maxT - minT) * frac;
                canvas.drawText(I18n.formatDecimal(tVal, 1) + "°", padLeft + cw + Theme.dp(getContext(), 6), y + Theme.dp(getContext(), 4), axisTextPaint);
                axisTextPaint.setTextAlign(Paint.Align.RIGHT);
            }
        }

        if (points.isEmpty()) {
            canvas.drawText(I18n.t("no_chart_data"), padLeft + cw / 2f, padTop + ch / 2f, emptyPaint);
            return;
        }

        linePath.reset();
        fillPath.reset();
        tempPath.reset();

        int n = points.size();
        boolean startedW = false;
        boolean startedT = false;
        float firstX = padLeft;
        float lastX = padLeft;
        float baseLineY = padTop + ch;

        for (int i = 0; i < n; i++) {
            Models.SensorPoint p = points.get(i);
            float x = n == 1 ? padLeft + cw / 2f : padLeft + (cw * i) / (n - 1f);
            if (p.weightKg != null) {
                float norm = (float) ((p.weightKg - minW) / Math.max(0.0001, maxW - minW));
                float y = padTop + ch * (1f - Math.max(0f, Math.min(1f, norm)));
                if (!startedW) {
                    linePath.moveTo(x, y);
                    fillPath.moveTo(x, baseLineY);
                    fillPath.lineTo(x, y);
                    firstX = x;
                    startedW = true;
                } else {
                    linePath.lineTo(x, y);
                    fillPath.lineTo(x, y);
                }
                lastX = x;
            }
            if (showTemp && hasTemp) {
                Double tv = p.tempIn != null ? p.tempIn : p.tempOut;
                if (tv != null) {
                    float normT = (float) ((tv - minT) / Math.max(0.0001, maxT - minT));
                    float yT = padTop + ch * (1f - Math.max(0f, Math.min(1f, normT)));
                    if (!startedT) {
                        tempPath.moveTo(x, yT);
                        startedT = true;
                    } else {
                        tempPath.lineTo(x, yT);
                    }
                }
            }
        }

        if (startedW) {
            fillPath.lineTo(lastX, baseLineY);
            fillPath.lineTo(firstX, baseLineY);
            fillPath.close();
            canvas.drawPath(fillPath, fillPaint);
            canvas.drawPath(linePath, linePaint);
        } else {
            canvas.drawText(I18n.t("no_chart_data"), padLeft + cw / 2f, padTop + ch / 2f, emptyPaint);
        }

        if (startedT) {
            canvas.drawPath(tempPath, tempPaint);
        }

        // Bottom time labels (start, mid, end)
        axisTextPaint.setColor(Theme.DIM);
        float labelY = h - Theme.dp(getContext(), 5);
        axisTextPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(shortTime(points.get(0).time), padLeft, labelY, axisTextPaint);
        if (n >= 3) {
            axisTextPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(shortTime(points.get(n / 2).time), padLeft + cw / 2f, labelY, axisTextPaint);
        }
        if (n >= 2) {
            axisTextPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(shortTime(points.get(n - 1).time), padLeft + cw, labelY, axisTextPaint);
        }

        // Selected touch point indicator
        if (selectedIdx >= 0 && selectedIdx < n) {
            Models.SensorPoint sp = points.get(selectedIdx);
            float sx = n == 1 ? padLeft + cw / 2f : padLeft + (cw * selectedIdx) / (n - 1f);
            canvas.drawLine(sx, padTop, sx, baseLineY, cursorPaint);
            if (sp.weightKg != null) {
                float norm = (float) ((sp.weightKg - minW) / Math.max(0.0001, maxW - minW));
                float sy = padTop + ch * (1f - Math.max(0f, Math.min(1f, norm)));
                float rad = Theme.dp(getContext(), 7);
                canvas.drawCircle(sx, sy, rad, dotFillPaint);
                canvas.drawCircle(sx, sy, rad, dotStrokePaint);
            }
        }
    }

    private static String shortTime(String ts) {
        if (ts == null || ts.length() == 0) return "";
        // Format: "2026-12-01T08:30:00Z" or "2026-12-01 08:30:00"
        if (ts.length() >= 16) {
            return ts.substring(5, 10) + " " + ts.substring(11, 16);
        }
        return ts;
    }
}
