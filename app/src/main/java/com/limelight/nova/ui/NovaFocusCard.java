package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

import com.limelight.R;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaTokens;

/**
 * NOVA PURE: fokussierbare Karte (Basis für Host-Karte und Stream-Profil).
 * Fläche Surface → Surface Focused, Doppelrahmen, Glow, Scale; unfokussiert leicht abgedunkelt.
 */
public abstract class NovaFocusCard extends FrameLayout {
    protected final View glow;
    protected final FrameLayout content;
    private int tokenVersion = -1;
    private float scale;

    public NovaFocusCard(Context context, AttributeSet attrs, float focusScale) {
        super(context, attrs);
        scale = focusScale;
        setClipChildren(false);
        setClipToPadding(false);
        setFocusable(true);
        setClickable(true);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        int g = getResources().getDimensionPixelSize(R.dimen.nova_focus_glow);
        glow = new View(context);
        glow.setAlpha(0f);
        LayoutParams glp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        glp.setMargins(-g, -g, -g, -g);
        addView(glow, glp);
        content = new FrameLayout(context);
        addView(content, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    protected void setFocusScale(float focusScale) {
        scale = focusScale;
    }

    /** Unterklassen stylen ihre Inhalte hier und rufen super auf. */
    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        tokenVersion = NovaTokens.version();
        glow.setBackground(NovaFocus.glow(getContext()));
        refreshSurface(isFocused());
        setAlpha(isFocused() ? 1f : t.alphaUnfocused * dimFactor());
    }

    /** Zusätzliche Abdunklung (z. B. Offline-Host). 1 = normal. */
    protected float dimFactor() {
        return 1f;
    }

    protected int surfaceColor(NovaTokens t, boolean focused) {
        return focused ? t.surfaceFocused : t.surface;
    }

    private void refreshSurface(boolean focused) {
        NovaTokens t = NovaTokens.get(getContext());
        content.setBackground(t.fill(surfaceColor(t, focused), t.radiusLarge));
        setForeground(focused ? NovaFocus.ring(getContext(), t.radiusLarge) : null);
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
        refreshSurface(focused);
        glow.animate().cancel();
        if (t.durFocus == 0) {
            glow.setAlpha(focused ? 1f : 0f);
        } else {
            glow.animate().alpha(focused ? 1f : 0f).setDuration(t.durFocus).start();
        }
        float s = focused && t.scaleMotion() ? scale : 1f;
        float a = focused ? 1f : t.alphaUnfocused * dimFactor();
        animate().cancel();
        if (t.durFocus == 0) {
            setScaleX(s); setScaleY(s); setAlpha(a);
        } else {
            animate().scaleX(s).scaleY(s).alpha(a).setDuration(t.durFocus).setInterpolator(NovaFocus.STANDARD).start();
        }
    }

    @Override
    public void setPressed(boolean pressed) {
        boolean changed = pressed != isPressed();
        super.setPressed(pressed);
        if (changed && isFocused()) {
            NovaFocus.press(this, pressed, scale);
        }
    }
}
