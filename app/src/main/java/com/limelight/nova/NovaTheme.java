package com.limelight.nova;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.FrameLayout;

import com.limelight.profiles.ProfilesManager;

/**
 * NOVA: zentrale Stelle für das Konsolen-Design (Layout-Stil, Akzentfarbe, Fokus-Effekt).
 */
public final class NovaTheme {
    public static final String PREF_LAYOUT = "nova_layout";
    public static final String PREF_ACCENT = "nova_accent";

    public static final String LAYOUT_HORIZON = "horizon";
    public static final String LAYOUT_GRID = "grid";
    public static final String LAYOUT_CLASSIC = "classic";

    public static final int DEFAULT_ACCENT = 0xFF2D7BFF;

    private static final float FOCUS_SCALE = 1.12f;
    private static final int FOCUS_ANIM_MS = 160;

    private NovaTheme() {}

    private static SharedPreferences prefs(Context context) {
        return ProfilesManager.getInstance().getOverlayingSharedPreferences(context);
    }

    public static String getLayout(Context context) {
        return prefs(context).getString(PREF_LAYOUT, LAYOUT_HORIZON);
    }

    public static int getAccent(Context context) {
        String value = prefs(context).getString(PREF_ACCENT, null);
        if (value == null) {
            return DEFAULT_ACCENT;
        }
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException e) {
            return DEFAULT_ACCENT;
        }
    }

    /** Fokusrahmen in Akzentfarbe (transparente Füllung, abgerundet). */
    public static Drawable createFocusRing(Context context, int accent) {
        float density = context.getResources().getDisplayMetrics().density;
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.RECTANGLE);
        ring.setColor(Color.TRANSPARENT);
        ring.setCornerRadius(14 * density);
        ring.setStroke(Math.round(3 * density), accent);
        return ring;
    }

    /** Konsolen-Fokus: Zoom + Akzentrahmen; nur transform/alpha-Animationen. */
    public static void applyFocus(View view, boolean focused, int accent) {
        float scale = focused ? FOCUS_SCALE : 1.0f;
        view.animate().cancel();
        view.animate()
                .scaleX(scale)
                .scaleY(scale)
                .setDuration(FOCUS_ANIM_MS)
                .start();
        view.setTranslationZ(focused ? 12 * view.getResources().getDisplayMetrics().density : 0);

        if (view instanceof FrameLayout) {
            ((FrameLayout) view).setForeground(focused ? createFocusRing(view.getContext(), accent) : null);
        }
    }
}
