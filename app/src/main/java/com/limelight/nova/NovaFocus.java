package com.limelight.nova;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import androidx.core.content.ContextCompat;

import com.limelight.R;

/**
 * NOVA PURE: einheitliche Fokusdarstellung.
 * 3 px Akzentrahmen außen, heller Innenrahmen, vorgerenderter Glow (9-Patch),
 * leichte Vergrößerung. Animiert werden ausschließlich scale und alpha.
 */
public final class NovaFocus {
    public static final Interpolator STANDARD = new PathInterpolator(0.2f, 0f, 0f, 1f);
    public static final Interpolator DECELERATE = new PathInterpolator(0.05f, 0.7f, 0.1f, 1f);

    private NovaFocus() {}

    /** Doppelter Fokusrahmen als Foreground (Akzent außen, Weiß innen). */
    public static Drawable ring(Context context, float radius) {
        NovaTokens t = NovaTokens.get(context);
        GradientDrawable outer = t.stroke(t.accent, t.focusStroke, radius);
        GradientDrawable inner = t.stroke(t.focusInner, t.focusInnerStroke, Math.max(0f, radius - t.focusStroke));
        LayerDrawable layers = new LayerDrawable(new Drawable[]{outer, inner});
        layers.setLayerInset(1, t.focusStroke, t.focusStroke, t.focusStroke, t.focusStroke);
        return layers;
    }

    /** Vorgerenderter Glow in Akzentfarbe (weißes 9-Patch, per Farbfilter eingefärbt). */
    public static Drawable glow(Context context) {
        Drawable d = ContextCompat.getDrawable(context, R.drawable.nova_focus_glow);
        if (d == null) {
            return null;
        }
        d = d.mutate();
        d.setColorFilter(new PorterDuffColorFilter(NovaTokens.get(context).accent, PorterDuff.Mode.SRC_IN));
        return d;
    }

    /** Fokus-Übergang: Scale + Alpha, Dauer und Umfang aus den Tokens (voll/reduziert/aus). */
    public static void animate(View view, boolean focused, float focusScale, boolean dimWhenUnfocused) {
        NovaTokens t = NovaTokens.get(view.getContext());
        float scale = focused && t.scaleMotion() ? focusScale : 1f;
        float alpha = focused || !dimWhenUnfocused ? 1f : t.alphaUnfocused;
        view.animate().cancel();
        if (t.durFocus == 0) {
            view.setScaleX(scale);
            view.setScaleY(scale);
            view.setAlpha(alpha);
            return;
        }
        view.animate()
                .scaleX(scale)
                .scaleY(scale)
                .alpha(alpha)
                .setDuration(t.durFocus)
                .setInterpolator(STANDARD)
                .withLayer()
                .start();
    }

    /** Kurzer Druck-Effekt (A gedrückt). */
    public static void press(View view, boolean down, float focusScale) {
        NovaTokens t = NovaTokens.get(view.getContext());
        if (!t.scaleMotion()) {
            return;
        }
        float scale = down ? focusScale * 0.96f : focusScale;
        view.animate().cancel();
        view.animate().scaleX(scale).scaleY(scale).setDuration(t.durPress).setInterpolator(STANDARD).start();
    }
}
