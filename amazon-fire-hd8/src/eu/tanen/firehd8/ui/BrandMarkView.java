package eu.tanen.firehd8.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Custom lightweight Canvas honey-pot emblem matching tanen.eu .brand-mark.
 */
public final class BrandMarkView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();
    private final RectF rimRect = new RectF();
    private final Path potPath = new Path();
    private final Path dripPath = new Path();

    public BrandMarkView(Context ctx) {
        super(ctx);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Theme.ACCENT);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(Theme.ACCENT_EDGE);
        borderPaint.setStrokeWidth(Theme.dp(ctx, 3));

        inkPaint.setStyle(Paint.Style.STROKE);
        inkPaint.setColor(Theme.ACCENT_INK);
        inkPaint.setStrokeJoin(Paint.Join.ROUND);
        inkPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float inset = borderPaint.getStrokeWidth() / 2f + 1f;
        float r = Math.min(w, h) * 0.25f;

        bgRect.set(inset, inset, w - inset, h - inset);
        canvas.drawRoundRect(bgRect, r, r, fillPaint);
        canvas.drawRoundRect(bgRect, r, r, borderPaint);

        // Map SVG viewBox (2, 8, 44, 52) inside padded icon box
        float pad = Math.min(w, h) * 0.16f;
        float sx = (w - 2f * pad) / 44f;
        float sy = (h - 2f * pad) / 52f;
        float s = Math.min(sx, sy);
        float ox = (w - 44f * s) / 2f - 2f * s;
        float oy = (h - 52f * s) / 2f - 8f * s;

        inkPaint.setStrokeWidth(Math.max(2f, 3.0f * s));

        potPath.reset();
        potPath.moveTo(ox + 12f * s, oy + 18f * s);
        potPath.cubicTo(ox + 12f * s, oy + 12f * s, ox + 36f * s, oy + 12f * s, ox + 36f * s, oy + 18f * s);
        potPath.cubicTo(ox + 36f * s, oy + 22f * s, ox + 32f * s, oy + 24f * s, ox + 32f * s, oy + 26f * s);
        potPath.cubicTo(ox + 38f * s, oy + 28f * s, ox + 42f * s, oy + 34f * s, ox + 42f * s, oy + 42f * s);
        potPath.cubicTo(ox + 42f * s, oy + 52f * s, ox + 34f * s, oy + 56f * s, ox + 24f * s, oy + 56f * s);
        potPath.cubicTo(ox + 14f * s, oy + 56f * s, ox + 6f * s, oy + 52f * s, ox + 6f * s, oy + 42f * s);
        potPath.cubicTo(ox + 6f * s, oy + 34f * s, ox + 10f * s, oy + 28f * s, ox + 16f * s, oy + 26f * s);
        potPath.cubicTo(ox + 16f * s, oy + 24f * s, ox + 12f * s, oy + 22f * s, ox + 12f * s, oy + 18f * s);
        potPath.close();
        canvas.drawPath(potPath, inkPaint);

        rimRect.set(ox + 14f * s, oy + 15f * s, ox + 34f * s, oy + 21f * s);
        canvas.drawOval(rimRect, inkPaint);

        dripPath.reset();
        dripPath.moveTo(ox + 14f * s, oy + 32f * s);
        dripPath.quadTo(ox + 18f * s, oy + 38f * s, ox + 22f * s, oy + 32f * s);
        dripPath.quadTo(ox + 26f * s, oy + 42f * s, ox + 30f * s, oy + 32f * s);
        canvas.drawPath(dripPath, inkPaint);
    }
}
