package eu.tanen.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Dependency-free pull-to-refresh overlay container tuned for Android 5.0–17+ (API 21–36).
 * Floats a crisp Material-style circular progress badge over the scrollable child without
 * altering child padding or breaking single-screen non-scrolling layouts.
 */
public final class PullToRefreshLayout extends FrameLayout {

    public interface OnRefreshListener {
        void onRefresh();
    }

    private static final int INVALID_POINTER = -1;
    private static final float DRAG_RATE = 0.5f;
    private static final long ANIM_DURATION_MS = 180L;

    private final View targetView;
    private final RefreshIndicatorView indicator;

    private final int touchSlop;
    private final float triggerDistancePx;
    private final float slingshotDistPx;
    private final float startOffsetY;
    private final float restingOffsetY;

    private OnRefreshListener listener;
    private boolean refreshEnabled = true;
    private boolean refreshing = false;

    private int activePointerId = INVALID_POINTER;
    private float downX;
    private float downY;
    private float dragStartY;
    private float currentDragDistance;
    private boolean isBeingDragged = false;
    private boolean thresholdReachedHapticSent = false;

    private boolean animRunning = false;
    private long animStartMs = 0L;
    private float animFromY;
    private float animToY;
    private float animFromAlpha;
    private float animToAlpha;
    private float animFromScale;
    private float animToScale;
    private boolean animHideOnEnd;

    private final Runnable offsetAnimTicker = new Runnable() {
        @Override
        public void run() {
            if (!animRunning) return;
            long elapsed = SystemClock.uptimeMillis() - animStartMs;
            float p = Math.min(1f, Math.max(0f, elapsed / (float) ANIM_DURATION_MS));
            float inv = 1f - p;
            float ease = 1f - inv * inv * inv;

            indicator.setTranslationY(animFromY + (animToY - animFromY) * ease);
            indicator.setAlpha(animFromAlpha + (animToAlpha - animFromAlpha) * ease);
            float s = animFromScale + (animToScale - animFromScale) * ease;
            indicator.setScaleX(s);
            indicator.setScaleY(s);

            if (p < 1f) {
                postOnAnimation(this);
            } else {
                animRunning = false;
                if (animHideOnEnd) {
                    indicator.stopSpinning();
                    indicator.setVisibility(View.INVISIBLE);
                    indicator.setAlpha(1f);
                    indicator.setScaleX(1f);
                    indicator.setScaleY(1f);
                    indicator.setTranslationY(startOffsetY);
                }
            }
        }
    };

    public PullToRefreshLayout(Context context, View scrollableChild) {
        super(context);
        setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        triggerDistancePx = Theme.dp(context, 64);
        slingshotDistPx = Theme.dp(context, 72);
        startOffsetY = -Theme.dp(context, 56);
        restingOffsetY = Theme.dp(context, 12);

        this.targetView = scrollableChild;
        if (scrollableChild != null) {
            addView(scrollableChild, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        indicator = new RefreshIndicatorView(context);
        int badgeSize = Theme.dp(context, 52);
        FrameLayout.LayoutParams indLp = new FrameLayout.LayoutParams(
                badgeSize, badgeSize, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        indicator.setVisibility(View.INVISIBLE);
        indicator.setTranslationY(startOffsetY);
        addView(indicator, indLp);
    }

    public void setOnRefreshListener(OnRefreshListener listener) {
        this.listener = listener;
    }

    public boolean isRefreshing() {
        return refreshing;
    }

    public void setRefreshEnabled(boolean enabled) {
        this.refreshEnabled = enabled;
        if (!enabled) {
            isBeingDragged = false;
            currentDragDistance = 0f;
            activePointerId = INVALID_POINTER;
            if (!refreshing) {
                cancelOffsetAnimation();
                indicator.stopSpinning();
                indicator.setVisibility(View.INVISIBLE);
                indicator.setTranslationY(startOffsetY);
            }
        }
    }

    public void setRefreshing(boolean refreshing) {
        if (refreshing) {
            if (this.refreshing) return;
            startRefreshingInternal(false);
        } else {
            if (!this.refreshing) return;
            this.refreshing = false;
            if (indicator.getVisibility() == View.VISIBLE && !isBeingDragged) {
                animateDismiss();
            } else {
                cancelOffsetAnimation();
                indicator.stopSpinning();
                indicator.setVisibility(View.INVISIBLE);
                indicator.setAlpha(1f);
                indicator.setScaleX(1f);
                indicator.setScaleY(1f);
                indicator.setTranslationY(startOffsetY);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelOffsetAnimation();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (!refreshEnabled || refreshing) {
            return false;
        }
        int action = ev.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = ev.getPointerId(0);
                downX = ev.getX(0);
                downY = ev.getY(0);
                isBeingDragged = false;
                currentDragDistance = 0f;
                thresholdReachedHapticSent = false;
                return false;

            case MotionEvent.ACTION_MOVE:
                if (activePointerId == INVALID_POINTER) return false;
                int idx = ev.findPointerIndex(activePointerId);
                if (idx < 0) return false;
                if (canChildScrollUp(downX, downY)) return false;

                float x = ev.getX(idx);
                float y = ev.getY(idx);
                float dy = y - downY;
                float dx = x - downX;
                if (dy > touchSlop && dy > Math.abs(dx) * 1.15f) {
                    if (!isBeingDragged) {
                        isBeingDragged = true;
                        dragStartY = downY + touchSlop;
                        cancelOffsetAnimation();
                        indicator.stopSpinning();
                        indicator.setVisibility(View.VISIBLE);
                    }
                    return true;
                }
                return false;

            case MotionEvent.ACTION_POINTER_UP:
                onSecondaryPointerUp(ev);
                return isBeingDragged;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                isBeingDragged = false;
                currentDragDistance = 0f;
                activePointerId = INVALID_POINTER;
                return false;

            default:
                return isBeingDragged;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!refreshEnabled || refreshing) {
            return false;
        }
        int action = ev.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = ev.getPointerId(0);
                downX = ev.getX(0);
                downY = ev.getY(0);
                isBeingDragged = false;
                currentDragDistance = 0f;
                thresholdReachedHapticSent = false;
                return true;

            case MotionEvent.ACTION_MOVE: {
                int idx = ev.findPointerIndex(activePointerId);
                if (idx < 0) return false;
                float x = ev.getX(idx);
                float y = ev.getY(idx);
                if (!isBeingDragged) {
                    if (canChildScrollUp(downX, downY)) return false;
                    float dy = y - downY;
                    float dx = x - downX;
                    if (dy > touchSlop && dy > Math.abs(dx) * 1.15f) {
                        isBeingDragged = true;
                        dragStartY = downY + touchSlop;
                        cancelOffsetAnimation();
                        indicator.stopSpinning();
                        indicator.setVisibility(View.VISIBLE);
                    } else {
                        return true;
                    }
                }
                float overscrollTop = Math.max(0f, (y - dragStartY) * DRAG_RATE);
                currentDragDistance = overscrollTop;
                moveSpinner(overscrollTop);
                return true;
            }

            case MotionEvent.ACTION_POINTER_DOWN: {
                int ptrIdx = ev.getActionIndex();
                if (ptrIdx < 0) return true;
                int oldIdx = ev.findPointerIndex(activePointerId);
                float oldY = oldIdx >= 0 ? ev.getY(oldIdx) : ev.getY(ptrIdx);
                float newY = ev.getY(ptrIdx);
                dragStartY += (newY - oldY);
                downY += (newY - oldY);
                activePointerId = ev.getPointerId(ptrIdx);
                return true;
            }

            case MotionEvent.ACTION_POINTER_UP:
                onSecondaryPointerUp(ev);
                return true;

            case MotionEvent.ACTION_UP: {
                boolean wasDragged = isBeingDragged;
                float dragDist = currentDragDistance;
                isBeingDragged = false;
                currentDragDistance = 0f;
                activePointerId = INVALID_POINTER;
                if (wasDragged && dragDist >= triggerDistancePx) {
                    startRefreshingInternal(true);
                } else if (wasDragged) {
                    animateDismiss();
                }
                return wasDragged;
            }

            case MotionEvent.ACTION_CANCEL: {
                boolean wasDragged = isBeingDragged;
                isBeingDragged = false;
                currentDragDistance = 0f;
                activePointerId = INVALID_POINTER;
                if (wasDragged) {
                    animateDismiss();
                }
                return false;
            }

            default:
                return super.onTouchEvent(ev);
        }
    }

    private void onSecondaryPointerUp(MotionEvent ev) {
        int ptrIdx = ev.getActionIndex();
        int ptrId = ev.getPointerId(ptrIdx);
        if (ptrId == activePointerId) {
            int newIdx = ptrIdx == 0 ? 1 : 0;
            if (newIdx < ev.getPointerCount()) {
                float oldY = ev.getY(ptrIdx);
                float newY = ev.getY(newIdx);
                dragStartY += (newY - oldY);
                downY += (newY - oldY);
                activePointerId = ev.getPointerId(newIdx);
            } else {
                activePointerId = INVALID_POINTER;
            }
        }
    }

    private boolean canChildScrollUp(float touchX, float touchY) {
        if (targetView == null) return false;
        if (targetView.canScrollVertically(-1)) return true;
        float localX = touchX + getScrollX() - targetView.getLeft() - targetView.getTranslationX();
        float localY = touchY + getScrollY() - targetView.getTop() - targetView.getTranslationY();
        return hasScrollingChildUnder(targetView, localX, localY);
    }

    private boolean hasScrollingChildUnder(View view, float x, float y) {
        if (view != targetView && view.canScrollVertically(-1)) {
            return true;
        }
        if (!(view instanceof ViewGroup)) {
            return false;
        }
        ViewGroup vg = (ViewGroup) view;
        for (int i = vg.getChildCount() - 1; i >= 0; i--) {
            View child = vg.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            float cx = x + vg.getScrollX() - child.getLeft() - child.getTranslationX();
            float cy = y + vg.getScrollY() - child.getTop() - child.getTranslationY();
            if (cx >= 0f && cx < child.getWidth() && cy >= 0f && cy < child.getHeight()) {
                if (hasScrollingChildUnder(child, cx, cy)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void moveSpinner(float overscrollTop) {
        float dragPercent = Math.min(1f, overscrollTop / triggerDistancePx);
        float extraOS = Math.max(0f, overscrollTop - triggerDistancePx);
        float tensionSlingshotPercent = Math.min(extraOS, slingshotDistPx * 2f) / slingshotDistPx;
        float tensionPercent = (float) ((tensionSlingshotPercent / 4f)
                - Math.pow(tensionSlingshotPercent / 4f, 2)) * 2f;
        float extraMove = slingshotDistPx * tensionPercent * 2f;
        float targetY = startOffsetY + (slingshotDistPx * dragPercent) + extraMove;

        indicator.setTranslationY(targetY);
        indicator.setAlpha(0.25f + 0.75f * dragPercent);
        float scale = 0.75f + 0.25f * dragPercent;
        indicator.setScaleX(scale);
        indicator.setScaleY(scale);

        boolean ready = overscrollTop >= triggerDistancePx;
        indicator.setPullProgress(dragPercent, ready);

        if (ready && !thresholdReachedHapticSent) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            thresholdReachedHapticSent = true;
        } else if (!ready) {
            thresholdReachedHapticSent = false;
        }
    }

    private void startRefreshingInternal(boolean notify) {
        this.refreshing = true;
        this.isBeingDragged = false;
        this.currentDragDistance = 0f;
        cancelOffsetAnimation();
        indicator.setVisibility(View.VISIBLE);
        indicator.setAlpha(1f);
        indicator.setScaleX(1f);
        indicator.setScaleY(1f);
        indicator.startSpinning();
        animateIndicatorTo(restingOffsetY, 1f, 1f, false);
        if (notify && listener != null) {
            listener.onRefresh();
        }
    }

    private void animateDismiss() {
        animateIndicatorTo(startOffsetY, 0f, 0.5f, true);
    }

    private void animateIndicatorTo(float toY, float toAlpha, float toScale, boolean hideOnEnd) {
        cancelOffsetAnimation();
        animFromY = indicator.getTranslationY();
        animToY = toY;
        animFromAlpha = indicator.getAlpha();
        animToAlpha = toAlpha;
        animFromScale = indicator.getScaleX();
        animToScale = toScale;
        animHideOnEnd = hideOnEnd;
        animStartMs = SystemClock.uptimeMillis();
        animRunning = true;
        postOnAnimation(offsetAnimTicker);
    }

    private void cancelOffsetAnimation() {
        animRunning = false;
        removeCallbacks(offsetAnimTicker);
    }

    private static float dpF(Context ctx, float dp) {
        return dp * ctx.getResources().getDisplayMetrics().density;
    }

    private static final class RefreshIndicatorView extends View {
        private static final long SPIN_PERIOD_MS = 1333L;

        private final int badgeSizePx;
        private final float circleRadiusPx;
        private final float shadowOffsetY;
        private final float shadowExpandOuter;
        private final float shadowExpandInner;
        private final float arcRadiusPx;
        private final float arrowHalfW;
        private final float arrowLen;

        private final Paint shadowOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadowInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arcBounds = new RectF();
        private final Path arrowPath = new Path();

        private float pullProgress = 0f;
        private boolean ready = false;
        private boolean spinning = false;
        private long spinStartMs = 0L;

        private final Runnable spinTicker = new Runnable() {
            @Override
            public void run() {
                if (!spinning) return;
                invalidate();
                postOnAnimation(this);
            }
        };

        RefreshIndicatorView(Context ctx) {
            super(ctx);
            badgeSizePx = Theme.dp(ctx, 52);
            circleRadiusPx = dpF(ctx, 22f);
            shadowOffsetY = dpF(ctx, 1.5f);
            shadowExpandOuter = dpF(ctx, 2.5f);
            shadowExpandInner = dpF(ctx, 1.2f);
            arcRadiusPx = dpF(ctx, 10.5f);
            arrowHalfW = dpF(ctx, 3.6f);
            arrowLen = dpF(ctx, 5.4f);

            shadowOuterPaint.setStyle(Paint.Style.FILL);
            shadowOuterPaint.setColor(0x140C1017);

            shadowInnerPaint.setStyle(Paint.Style.FILL);
            shadowInnerPaint.setColor(0x220C1017);

            bgPaint.setStyle(Paint.Style.FILL);
            bgPaint.setColor(Theme.SURFACE);

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dpF(ctx, 1.5f));
            borderPaint.setColor(Theme.BORDER);

            arcPaint.setStyle(Paint.Style.STROKE);
            arcPaint.setStrokeWidth(dpF(ctx, 3f));
            arcPaint.setStrokeCap(Paint.Cap.ROUND);
            arcPaint.setColor(Theme.DIM);

            arrowPaint.setStyle(Paint.Style.FILL);
            arrowPaint.setColor(Theme.DIM);
        }

        void setPullProgress(float progress, boolean isReady) {
            this.pullProgress = Math.max(0f, Math.min(1f, progress));
            this.ready = isReady;
            invalidate();
        }

        void startSpinning() {
            if (spinning) return;
            spinning = true;
            spinStartMs = SystemClock.uptimeMillis();
            removeCallbacks(spinTicker);
            postOnAnimation(spinTicker);
            invalidate();
        }

        void stopSpinning() {
            spinning = false;
            removeCallbacks(spinTicker);
            invalidate();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (spinning) {
                removeCallbacks(spinTicker);
                postOnAnimation(spinTicker);
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            removeCallbacks(spinTicker);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(badgeSizePx, badgeSizePx);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;

            canvas.drawCircle(cx, cy + shadowOffsetY, circleRadiusPx + shadowExpandOuter, shadowOuterPaint);
            canvas.drawCircle(cx, cy + shadowOffsetY, circleRadiusPx + shadowExpandInner, shadowInnerPaint);
            canvas.drawCircle(cx, cy, circleRadiusPx, bgPaint);

            borderPaint.setColor((ready || spinning) ? Theme.ACCENT_EDGE : Theme.BORDER);
            canvas.drawCircle(cx, cy, circleRadiusPx, borderPaint);

            arcBounds.set(cx - arcRadiusPx, cy - arcRadiusPx, cx + arcRadiusPx, cy + arcRadiusPx);

            if (spinning) {
                long elapsed = Math.max(0L, SystemClock.uptimeMillis() - spinStartMs);
                long cycleIdx = elapsed / SPIN_PERIOD_MS;
                float t = (elapsed % SPIN_PERIOD_MS) / (float) SPIN_PERIOD_MS;
                float baseRotation = (cycleIdx * 126f) % 360f;
                float head = smoothStep(Math.min(1f, t * 2f)) * 0.75f;
                float tail = smoothStep(Math.max(0f, (t - 0.5f) * 2f)) * 0.75f;
                float sweepDeg = Math.max(24f, (head - tail) * 360f);
                float startDeg = baseRotation + tail * 360f + t * 216f - 90f;

                arcPaint.setColor(Theme.ACCENT_EDGE);
                canvas.drawArc(arcBounds, startDeg, sweepDeg, false, arcPaint);
            } else {
                float sweep = 24f + 256f * pullProgress;
                float start = -90f + 210f * pullProgress;
                int ink = ready ? Theme.ACCENT_EDGE : Theme.DIM;
                arcPaint.setColor(ink);
                arrowPaint.setColor(ink);
                canvas.drawArc(arcBounds, start, sweep, false, arcPaint);

                double endRad = Math.toRadians(start + sweep);
                float cos = (float) Math.cos(endRad);
                float sin = (float) Math.sin(endRad);
                float ax = cx + arcRadiusPx * cos;
                float ay = cy + arcRadiusPx * sin;
                // Clockwise tangent vector is (-sin, cos); outward radial is (cos, sin).
                float tx = -sin;
                float ty = cos;

                arrowPath.reset();
                arrowPath.moveTo(ax + tx * arrowLen * 0.7f, ay + ty * arrowLen * 0.7f);
                arrowPath.lineTo(ax - tx * arrowLen * 0.35f + cos * arrowHalfW,
                        ay - ty * arrowLen * 0.35f + sin * arrowHalfW);
                arrowPath.lineTo(ax - tx * arrowLen * 0.35f - cos * arrowHalfW,
                        ay - ty * arrowLen * 0.35f - sin * arrowHalfW);
                arrowPath.close();
                canvas.drawPath(arrowPath, arrowPaint);
            }
        }

        private static float smoothStep(float u) {
            return u * u * (3f - 2f * u);
        }
    }
}
