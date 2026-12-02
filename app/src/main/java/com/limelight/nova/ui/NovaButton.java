package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;

import androidx.annotation.DrawableRes;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.limelight.R;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: gemeinsame Basis für Primär- und Sekundär-Button.
 * Höhe 72 px, Pill-Form, Fokus = Scale 1.05 + Doppelrahmen, Druck = kurzer Scale-Dip.
 */
public abstract class NovaButton extends AppCompatTextView {
    private Drawable ring;
    private int tokenVersion = -1;
    private @DrawableRes int iconRes;

    public NovaButton(Context context) {
        this(context, null);
    }

    public NovaButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setFocusable(true);
        setFocusableInTouchMode(false);
        setClickable(true);
        setGravity(Gravity.CENTER);
        setSingleLine(true);
        int pad = getResources().getDimensionPixelSize(R.dimen.nova_button_padding);
        setPadding(pad, 0, pad, 0);
        setMinHeight(getResources().getDimensionPixelSize(R.dimen.nova_button_height));
        setCompoundDrawablePadding(getResources().getDimensionPixelSize(R.dimen.nova_space_2));
        applyTokens();
    }

    protected abstract int fillColor(NovaTokens t, boolean focused);

    protected abstract int textColor(NovaTokens t, boolean focused);

    /** Erneut aus den Tokens stylen (z. B. nach Akzent- oder Theme-Wechsel). */
    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        tokenVersion = NovaTokens.version();
        NovaType.apply(this, NovaType.Style.BUTTON);
        boolean focused = isFocused();
        setBackground(t.fill(fillColor(t, focused), t.radiusPill));
        setTextColor(textColor(t, focused));
        ring = NovaFocus.ring(getContext(), t.radiusPill);
        if (iconRes != 0) {
            setIcon(iconRes);
        }
    }

    public void setIcon(@DrawableRes int res) {
        iconRes = res;
        Drawable d = res == 0 ? null : ContextCompat.getDrawable(getContext(), res);
        if (d != null) {
            d = DrawableCompat.wrap(d.mutate());
            DrawableCompat.setTint(d, getCurrentTextColor());
        }
        setCompoundDrawablesRelativeWithIntrinsicBounds(d, null, null, null);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (tokenVersion != NovaTokens.version()) {
            applyTokens();
        }
    }

    @Override
    protected void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect);
        NovaTokens t = NovaTokens.get(getContext());
        setBackground(t.fill(fillColor(t, focused), t.radiusPill));
        setTextColor(textColor(t, focused));
        if (iconRes != 0) {
            setIcon(iconRes);
        }
        NovaFocus.animate(this, focused, t.scaleButton, false);
        invalidate();
    }

    @Override
    public void setPressed(boolean pressed) {
        boolean changed = pressed != isPressed();
        super.setPressed(pressed);
        if (changed && isFocused()) {
            NovaFocus.press(this, pressed, NovaTokens.get(getContext()).scaleButton);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        if (isFocused() && ring != null) {
            ring.setBounds(0, 0, getWidth(), getHeight());
            ring.draw(canvas);
        }
    }
}
