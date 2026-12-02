package eu.tanen.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import eu.tanen.app.i18n.I18n;

/**
 * Exact tanen.eu high-contrast accessible design tokens & deterministic RTL layout helpers
 * calibrated for Amazon Fire HD 8 (1280x800, tvdpi 213 dpi -> density ~1.33x):
 *  - Body text >= 18sp; secondary text no lighter than DIM (#39445A, 9.6:1 contrast)
 *  - Interactive controls >= 45dp (>= 60px physical touch target at tvdpi)
 *  - Shape carries meaning: Pill = Primary, Rounded Rect + Border = Secondary, Crimson = Caution
 *  - Zero visual elevation/stateListAnimator shadows to match tanen.eu crisp flat hardware feel
 */
public final class Theme {
    public static final int BG = 0xFFEAEEF5;
    public static final int SURFACE = 0xFFFFFFFF;
    public static final int SURFACE_2 = 0xFFE4EAF4;
    public static final int BORDER = 0xFF8F9CB5;
    public static final int BORDER_STRONG = 0xFF4A5568;
    public static final int TEXT = 0xFF0C1017;
    public static final int DIM = 0xFF39445A;

    public static final int ACCENT = 0xFFF0A500;
    public static final int ACCENT_PRESSED = 0xFFD99500;
    public static final int ACCENT_INK = 0xFF231800;
    public static final int ACCENT_EDGE = 0xFFA06D00;
    public static final int ACCENT_SOFT = 0xFFFFF4DC;

    public static final int GREEN = 0xFF0A6B33;
    public static final int GREEN_PRESSED = 0xFF075428;
    public static final int GREEN_SOFT = 0xFFE2F3E8;
    public static final int GREEN_INK = 0xFF06381B;
    public static final int GREEN_EDGE = 0xFF054D23;

    public static final int RED = 0xFF9E1030;
    public static final int RED_SOFT = 0xFFFDEAEE;
    public static final int RED_INK = 0xFF5E0A1C;
    public static final int RED_EDGE = 0xFF6D0A20;

    public static final int BLUE = 0xFF0F4C96;
    public static final int BLUE_SOFT = 0xFFE6EEFA;
    public static final int BLUE_INK = 0xFF0A2F5E;

    public interface HintHandler {
        void onShowHint(String title, String body);
    }

    private static HintHandler hintHandler;

    public static void setHintHandler(HintHandler h) {
        hintHandler = h;
    }

    public static void showHint(String title, String body) {
        if (hintHandler != null && body != null && body.trim().length() > 0) {
            hintHandler.onShowHint(title != null ? title : "", body);
        }
    }

    public static void attachHint(View v, final String title, final String body) {
        if (v == null || body == null || body.trim().length() == 0) return;
        v.setLongClickable(true);
        v.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View view) {
                showHint(title, body);
                return true;
            }
        });
    }

    public static void flatBtn(Button b) {
        b.setAllCaps(false);
        if (Build.VERSION.SDK_INT >= 21) {
            b.setStateListAnimator(null);
            b.setElevation(0f);
        }
    }

    public static Button helpBtn(Context ctx, final String title, final String body) {
        String mark = I18n.isRtl() ? "؟" : "?";
        Button b = baseBtn(ctx, mark, 18, BLUE_INK, true, 45);
        b.setBackgroundDrawable(stateBox(ctx, BLUE_SOFT, ACCENT_SOFT, BLUE, ACCENT_EDGE, 2, 999));
        int sz = dp(ctx, 45);
        b.setMinimumWidth(sz);
        b.setMinWidth(sz);
        b.setPadding(0, 0, 0, 0);
        b.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHint(title, body);
            }
        });
        return b;
    }

    private Theme() {}

    public static int dp(Context ctx, int dp) {
        float d = ctx.getResources().getDisplayMetrics().density;
        return Math.round(dp * d);
    }

    public static int startGravity() {
        return I18n.isRtl() ? Gravity.RIGHT : Gravity.LEFT;
    }

    public static int endGravity() {
        return I18n.isRtl() ? Gravity.LEFT : Gravity.RIGHT;
    }

    public static String ltr(String s) {
        if (s == null) return "";
        return "\u200E" + s + "\u200E";
    }

    public static GradientDrawable box(Context ctx, int fillColor, int strokeColor, int strokeDp, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        if (strokeDp > 0) {
            gd.setStroke(dp(ctx, strokeDp), strokeColor);
        }
        gd.setCornerRadius(dp(ctx, radiusDp));
        return gd;
    }

    public static Drawable stateBox(Context ctx, int normalFill, int pressedFill, int strokeNormal, int strokePressed, int strokeDp, int radiusDp) {
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, box(ctx, pressedFill, strokePressed, strokeDp, radiusDp));
        sld.addState(new int[]{}, box(ctx, normalFill, strokeNormal, strokeDp, radiusDp));
        return sld;
    }

    public static void setBgKeepPadding(View v, Drawable d) {
        int pl = v.getPaddingLeft();
        int pt = v.getPaddingTop();
        int pr = v.getPaddingRight();
        int pb = v.getPaddingBottom();
        v.setBackgroundDrawable(d);
        v.setPadding(pl, pt, pr, pb);
    }

    public static LinearLayout card(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackgroundDrawable(box(ctx, SURFACE, BORDER_STRONG, 3, 18));
        int p = dp(ctx, 18);
        ll.setPadding(p, p, p, p);
        return ll;
    }

    public static LinearLayout compactCard(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackgroundDrawable(box(ctx, SURFACE, BORDER_STRONG, 3, 16));
        int p = dp(ctx, 12);
        ll.setPadding(p, p, p, p);
        return ll;
    }

    public static LinearLayout softBox(Context ctx, int fill, int border) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackgroundDrawable(box(ctx, fill, border, 2, 14));
        int p = dp(ctx, 14);
        ll.setPadding(p, p, p, p);
        return ll;
    }

    public static TextView label(Context ctx, String text, int spSize, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, spSize);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(startGravity() | Gravity.CENTER_VERTICAL);
        return tv;
    }

    public static TextView mono(Context ctx, String text, int spSize, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(ltr(text));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, spSize);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.MONOSPACE, bold ? Typeface.BOLD : Typeface.NORMAL);
        tv.setGravity(startGravity() | Gravity.CENTER_VERTICAL);
        return tv;
    }

    public static EditText input(Context ctx, String hint, boolean monospaceLtr, boolean multiline) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0xFF5C6880);
        et.setTextColor(TEXT);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        et.setBackgroundDrawable(box(ctx, SURFACE, BORDER_STRONG, 3, 12));
        int ph = dp(ctx, 12);
        int pv = dp(ctx, 8);
        et.setPadding(ph, pv, ph, pv);
        et.setMinHeight(dp(ctx, multiline ? 80 : 46));
        if (monospaceLtr) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            et.setTypeface(Typeface.MONOSPACE);
            et.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            et.setSingleLine(!multiline);
        } else {
            et.setGravity(startGravity() | (multiline ? Gravity.TOP : Gravity.CENTER_VERTICAL));
            et.setSingleLine(!multiline);
        }
        return et;
    }

    public static Button primaryPill(Context ctx, String text) {
        Button b = baseBtn(ctx, text, 18, ACCENT_INK, true, 48);
        b.setBackgroundDrawable(stateBox(ctx, ACCENT, ACCENT_PRESSED, ACCENT_EDGE, ACCENT_EDGE, 3, 999));
        return b;
    }

    public static Button savePill(Context ctx, String text) {
        Button b = baseBtn(ctx, text, 18, android.graphics.Color.WHITE, true, 48);
        b.setBackgroundDrawable(stateBox(ctx, GREEN, GREEN_PRESSED, GREEN_EDGE, GREEN_EDGE, 3, 999));
        return b;
    }

    public static Button outlineBtn(Context ctx, String text) {
        Button b = baseBtn(ctx, text, 17, TEXT, true, 46);
        b.setBackgroundDrawable(stateBox(ctx, SURFACE, ACCENT_SOFT, BORDER_STRONG, ACCENT_EDGE, 3, 12));
        return b;
    }

    public static Button softBtn(Context ctx, String text) {
        Button b = baseBtn(ctx, text, 17, TEXT, true, 46);
        b.setBackgroundDrawable(stateBox(ctx, SURFACE_2, ACCENT_SOFT, BORDER_STRONG, ACCENT_EDGE, 3, 12));
        return b;
    }

    public static Button activeBtn(Context ctx, String text) {
        Button b = baseBtn(ctx, text, 17, ACCENT_INK, true, 46);
        b.setBackgroundDrawable(stateBox(ctx, ACCENT, ACCENT_PRESSED, ACCENT_EDGE, ACCENT_EDGE, 3, 12));
        return b;
    }

    public static Button greenBtn(Context ctx, String text, boolean active) {
        Button b = baseBtn(ctx, text, 17, active ? android.graphics.Color.WHITE : GREEN_INK, true, 46);
        b.setBackgroundDrawable(stateBox(ctx, active ? GREEN : GREEN_SOFT, GREEN_PRESSED, active ? GREEN_EDGE : GREEN, GREEN_EDGE, 3, 12));
        return b;
    }

    public static Button dangerBtn(Context ctx, String text, boolean filled) {
        Button b = baseBtn(ctx, text, 17, filled ? android.graphics.Color.WHITE : RED, true, 46);
        b.setBackgroundDrawable(stateBox(ctx, filled ? RED : SURFACE, RED_SOFT, RED, RED_EDGE, 3, 12));
        return b;
    }

    private static Button baseBtn(Context ctx, String text, int spSize, int textColor, boolean bold, int minHeightDp) {
        Button b = new Button(ctx);
        flatBtn(b);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, spSize);
        b.setTextColor(textColor);
        if (bold) b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(dp(ctx, minHeightDp));
        b.setMinimumHeight(dp(ctx, minHeightDp));
        int ph = dp(ctx, 10);
        int pv = dp(ctx, 6);
        b.setPadding(ph, pv, ph, pv);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setMaxLines(1);
        b.setIncludeFontPadding(false);
        b.setEllipsize(TextUtils.TruncateAt.END);
        return b;
    }

    /**
     * Horizontal row honoring deterministic RTL ordering:
     * Children are passed in logical START -> END order; under Arabic RTL they are reversed
     * and layoutDirection is fixed to LTR so Fire OS 6/7 does not double-mirror children.
     */
    public static LinearLayout row(Context ctx, int gapDp, View... logicalStartToEnd) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        ll.setOrientation(LinearLayout.HORIZONTAL);
        ll.setGravity(Gravity.CENTER_VERTICAL);
        if (I18n.isRtl()) {
            for (int i = logicalStartToEnd.length - 1; i >= 0; i--) {
                View v = logicalStartToEnd[i];
                ll.addView(v, ensureLinearLp(v));
            }
        } else {
            for (int i = 0; i < logicalStartToEnd.length; i++) {
                View v = logicalStartToEnd[i];
                ll.addView(v, ensureLinearLp(v));
            }
        }
        updateRowGaps(ll, gapDp);
        return ll;
    }

    public static void updateRowGaps(LinearLayout row, int gapDp) {
        if (row == null) return;
        int gap = dp(row.getContext(), gapDp);
        boolean seenVisible = false;
        for (int i = 0; i < row.getChildCount(); i++) {
            View c = row.getChildAt(i);
            LinearLayout.LayoutParams lp = ensureLinearLp(c);
            if (c.getVisibility() == View.GONE) {
                lp.leftMargin = 0;
            } else {
                lp.leftMargin = seenVisible ? gap : 0;
                seenVisible = true;
            }
            c.setLayoutParams(lp);
        }
    }

    private static LinearLayout.LayoutParams ensureLinearLp(View v) {
        ViewGroup.LayoutParams cur = v.getLayoutParams();
        if (cur instanceof LinearLayout.LayoutParams) {
            return (LinearLayout.LayoutParams) cur;
        }
        if (cur != null) {
            return new LinearLayout.LayoutParams(cur.width, cur.height);
        }
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams lpMatchWrap(Context ctx, int topMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, topMarginDp);
        return lp;
    }

    public static LinearLayout.LayoutParams lpWeight(float weight, int heightPx) {
        return new LinearLayout.LayoutParams(0, heightPx, weight);
    }
}
