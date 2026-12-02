package eu.tanen.firehd8.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Crisp vector-drawn badge icons matching web/index.html stat cards (thermometer, humidity drop, battery).
 */
public final class StatIconView extends View {
    public static final int KIND_TEMP = 1;
    public static final int KIND_HUMIDITY = 2;
    public static final int KIND_BATTERY = 3;

    private final int kind;
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF boxRect = new RectF();
    private final RectF tmpRect = new RectF();
    private final Path path = new Path();

    public StatIconView(Context ctx, int kind) {
        super(ctx);
        this.kind = kind;
        boolean warm = (kind == KIND_TEMP);
        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(warm ? Theme.RED_SOFT : Theme.BLUE_SOFT);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(warm ? Theme.RED : Theme.BLUE);
        borderPaint.setStrokeWidth(Theme.dp(ctx, 2));

        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setColor(warm ? Theme.RED : Theme.BLUE);
        iconPaint.setStrokeWidth(Theme.dp(ctx, 2));
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float inset = borderPaint.getStrokeWidth();
        float rad = Math.min(w, h) * 0.25f;
        boxRect.set(inset, inset, w - inset, h - inset);
        canvas.drawRoundRect(boxRect, rad, rad, bgPaint);
        canvas.drawRoundRect(boxRect, rad, rad, borderPaint);

        float cx = w / 2f;
        float cy = h / 2f;
        float s = Math.min(w, h) / 24f;
        iconPaint.setStrokeWidth(Math.max(2f, 2.2f * s));

        if (kind == KIND_TEMP) {
            // Thermometer bulb + stem
            float bulbR = 3.8f * s;
            float bulbY = cy + 4.5f * s;
            canvas.drawCircle(cx, bulbY, bulbR, iconPaint);
            tmpRect.set(cx - 2.0f * s, cy - 8f * s, cx + 2.0f * s, bulbY - bulbR + 1.5f * s);
            canvas.drawRoundRect(tmpRect, 2f * s, 2f * s, iconPaint);
            canvas.drawLine(cx, bulbY, cx, cy - 4.5f * s, iconPaint);
        } else if (kind == KIND_HUMIDITY) {
            // Droplet
            path.reset();
            path.moveTo(cx, cy - 7.5f * s);
            path.cubicTo(cx + 5f * s, cy - 1f * s, cx + 6.5f * s, cy + 2f * s, cx + 6.0f * s, cy + 4.2f * s);
            path.cubicTo(cx + 5.5f * s, cy + 7.2f * s, cx + 2.5f * s, cy + 8.5f * s, cx, cy + 8.5f * s);
            path.cubicTo(cx - 2.5f * s, cy + 8.5f * s, cx - 5.5f * s, cy + 7.2f * s, cx - 6.0f * s, cy + 4.2f * s);
            path.cubicTo(cx - 6.5f * s, cy + 2f * s, cx - 5f * s, cy - 1f * s, cx, cy - 7.5f * s);
            path.close();
            canvas.drawPath(path, iconPaint);
        } else {
            // Battery outline + terminal
            tmpRect.set(cx - 8f * s, cy - 5f * s, cx + 6.5f * s, cy + 5f * s);
            canvas.drawRoundRect(tmpRect, 2f * s, 2f * s, iconPaint);
            canvas.drawLine(cx + 8.5f * s, cy - 2f * s, cx + 8.5f * s, cy + 2f * s, iconPaint);
            canvas.drawLine(cx - 4.5f * s, cy - 2f * s, cx - 4.5f * s, cy + 2f * s, iconPaint);
            canvas.drawLine(cx - 1.0f * s, cy - 2f * s, cx - 1.0f * s, cy + 2f * s, iconPaint);
        }
    }
}
