package com.limelight.nova.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaTokens;

/**
 * NOVA PURE: Schalter (84×44 px, Knopf 34 px). Nicht selbst fokussierbar – der Fokus liegt auf der
 * ganzen Einstellungszeile. Der Knopf gleitet (120 ms), sonst keine Animation.
 */
public class NovaToggle extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private boolean checked;
    private float position;
    private ValueAnimator animator;

    public NovaToggle(Context context) {
        this(context, null);
    }

    public NovaToggle(Context context, AttributeSet attrs) {
        super(context, attrs);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float d = getResources().getDisplayMetrics().density;
        setMeasuredDimension(Math.round(42 * d), Math.round(22 * d));
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean value, boolean animate) {
        if (value == checked && animator == null) {
            position = value ? 1f : 0f;
            invalidate();
            return;
        }
        checked = value;
        if (animator != null) {
            animator.cancel();
        }
        NovaTokens t = NovaTokens.get(getContext());
        float target = value ? 1f : 0f;
        if (!animate || t.durPress == 0) {
            position = target;
            animator = null;
            invalidate();
            return;
        }
        animator = ValueAnimator.ofFloat(position, target);
        animator.setDuration(Math.min(120, t.durFocus));
        animator.setInterpolator(NovaFocus.STANDARD);
        animator.addUpdateListener(a -> {
            position = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        NovaTokens t = NovaTokens.get(getContext());
        float h = getHeight();
        float w = getWidth();
        float inset = h * 0.11f;
        track.setColor(checked ? t.accent : t.border);
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, h / 2, h / 2, track);
        knob.setColor(checked ? 0xFFFFFFFF : t.textPrimary);
        float r = h / 2 - inset;
        float cx = inset + r + position * (w - 2 * (inset + r));
        canvas.drawCircle(cx, h / 2, r, knob);
    }
}
