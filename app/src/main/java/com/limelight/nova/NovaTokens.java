package com.limelight.nova;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.limelight.R;

/**
 * NOVA PURE: aufgelöste Design-Tokens für den aktuellen Zustand der Einstellungen.
 * Komponenten holen sich die Werte hier, statt Farben oder Radien selbst zu definieren.
 * Die Instanz wird neu berechnet, sobald sich eine nova_pure_* Einstellung ändert.
 */
public final class NovaTokens {
    private static NovaTokens cached;
    private static int version;
    private static SharedPreferences.OnSharedPreferenceChangeListener listener;

    public final boolean dark;
    public final String layout;
    public final String background;
    public final boolean showClock;
    public final boolean showConnection;
    public final int version_;

    // Farben
    public final int bg, bgSecondary, surface, surfaceElevated, surfaceFocused;
    public final int textPrimary, textSecondary, textMuted, border;
    public final int accentChosen;
    /** Akzent nach Kontrastkorrektur gegen bg (≥ 4.5:1). */
    public final int accent;
    public final int accentMuted, onAccent;
    public final int success, warning, error, focusInner;
    public final boolean accentAdjusted;

    // Geometrie (px)
    public final float radiusSmall, radiusMedium, radiusLarge, radiusPill;
    public final int tileWidth, tileHeight;
    public final int focusStroke, focusInnerStroke;
    public final float scaleTile, scaleButton, scaleRow, scalePressed, alphaUnfocused;

    // Bewegung
    public final String animation;
    public final int durFocus, durPress, durPage, durArtwork, durOverlay;

    private NovaTokens(Context context) {
        Resources r = context.getResources();
        version_ = version;
        dark = !NovaPrefs.THEME_LIGHT.equals(NovaPrefs.theme(context));
        layout = NovaPrefs.layout(context);
        background = NovaPrefs.background(context);
        showClock = NovaPrefs.clock(context);
        showConnection = NovaPrefs.connection(context);

        bg = color(context, dark ? R.color.nova_dark_bg : R.color.nova_light_bg);
        bgSecondary = color(context, dark ? R.color.nova_dark_bg_secondary : R.color.nova_light_bg_secondary);
        surface = color(context, dark ? R.color.nova_dark_surface : R.color.nova_light_surface);
        surfaceElevated = color(context, dark ? R.color.nova_dark_surface_elevated : R.color.nova_light_surface_elevated);
        surfaceFocused = color(context, dark ? R.color.nova_dark_surface_focused : R.color.nova_light_surface_focused);
        textPrimary = color(context, dark ? R.color.nova_dark_text_primary : R.color.nova_light_text_primary);
        textSecondary = color(context, dark ? R.color.nova_dark_text_secondary : R.color.nova_light_text_secondary);
        textMuted = color(context, dark ? R.color.nova_dark_text_muted : R.color.nova_light_text_muted);
        border = color(context, dark ? R.color.nova_dark_border : R.color.nova_light_border);
        success = color(context, R.color.nova_success);
        warning = color(context, R.color.nova_warning);
        error = color(context, R.color.nova_error);
        focusInner = color(context, R.color.nova_focus_inner);

        accentChosen = NovaPrefs.accent(context);
        accent = NovaContrast.ensure(accentChosen, bg, NovaContrast.MIN_TEXT);
        accentAdjusted = accent != (accentChosen | 0xFF000000);
        accentMuted = ColorUtils.blendARGB(accent, bg, dark ? 0.72f : 0.8f);
        onAccent = NovaContrast.onColor(accent, color(context, R.color.nova_on_accent), 0xFFFFFFFF);

        float density = r.getDisplayMetrics().density;
        switch (NovaPrefs.radius(context)) {
            case NovaPrefs.RADIUS_SQUARE:
                radiusSmall = 1 * density; radiusMedium = 2 * density; radiusLarge = 2 * density;
                break;
            case NovaPrefs.RADIUS_ROUND:
                radiusSmall = 7 * density; radiusMedium = 12 * density; radiusLarge = 18 * density;
                break;
            default:
                radiusSmall = r.getDimension(R.dimen.nova_radius_small);
                radiusMedium = r.getDimension(R.dimen.nova_radius_medium);
                radiusLarge = r.getDimension(R.dimen.nova_radius_large);
        }
        radiusPill = r.getDimension(R.dimen.nova_radius_pill);

        switch (NovaPrefs.tileSize(context)) {
            case NovaPrefs.TILE_COMPACT: tileWidth = r.getDimensionPixelSize(R.dimen.nova_tile_width_compact); break;
            case NovaPrefs.TILE_LARGE: tileWidth = r.getDimensionPixelSize(R.dimen.nova_tile_width_large); break;
            default: tileWidth = r.getDimensionPixelSize(R.dimen.nova_tile_width_normal);
        }
        // Apollo/Sunshine liefern Hochformat-Cover (3:4)
        tileHeight = Math.round(tileWidth * 4f / 3f);
        focusStroke = Math.max(2, r.getDimensionPixelSize(R.dimen.nova_focus_stroke));
        focusInnerStroke = Math.max(1, r.getDimensionPixelSize(R.dimen.nova_focus_inner_stroke));

        animation = NovaPrefs.animation(context);
        boolean full = NovaPrefs.ANIM_FULL.equals(animation);
        boolean off = NovaPrefs.ANIM_OFF.equals(animation);
        scaleTile = full ? androidx.core.content.res.ResourcesCompat.getFloat(r, R.dimen.nova_scale_tile) : 1f;
        scaleButton = full ? androidx.core.content.res.ResourcesCompat.getFloat(r, R.dimen.nova_scale_button) : 1f;
        scaleRow = full ? androidx.core.content.res.ResourcesCompat.getFloat(r, R.dimen.nova_scale_row) : 1f;
        scalePressed = full ? androidx.core.content.res.ResourcesCompat.getFloat(r, R.dimen.nova_scale_pressed) : 1f;
        alphaUnfocused = androidx.core.content.res.ResourcesCompat.getFloat(r, R.dimen.nova_alpha_unfocused);
        int reduced = r.getInteger(R.integer.nova_anim_reduced);
        durFocus = off ? 0 : full ? r.getInteger(R.integer.nova_anim_focus) : reduced;
        durPress = off ? 0 : full ? r.getInteger(R.integer.nova_anim_press) : reduced;
        durPage = off ? 0 : full ? r.getInteger(R.integer.nova_anim_page) : reduced;
        durArtwork = off ? 0 : full ? r.getInteger(R.integer.nova_anim_artwork) : reduced;
        durOverlay = off ? 0 : full ? r.getInteger(R.integer.nova_anim_overlay) : reduced;
    }

    private static int color(Context c, int id) {
        return ContextCompat.getColor(c, id);
    }

    public static synchronized NovaTokens get(Context context) {
        if (listener == null) {
            listener = (prefs, key) -> {
                if (NovaPrefs.isNovaKey(key)) {
                    invalidate();
                }
            };
            NovaPrefs.get(context).registerOnSharedPreferenceChangeListener(listener);
        }
        if (cached == null || cached.version_ != version) {
            cached = new NovaTokens(context.getApplicationContext());
        }
        return cached;
    }

    public static synchronized void invalidate() {
        version++;
    }

    public static synchronized int version() {
        return version;
    }

    public boolean motion() {
        return !NovaPrefs.ANIM_OFF.equals(animation);
    }

    public boolean scaleMotion() {
        return NovaPrefs.ANIM_FULL.equals(animation);
    }

    // --- Drawable-Fabriken (keine Farben/Radien in einzelnen Layouts) ---

    public GradientDrawable fill(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    public GradientDrawable stroke(int color, int width, float radius) {
        GradientDrawable d = fill(0, radius);
        d.setStroke(width, color);
        return d;
    }

    /** Hintergrund für den Seitenmodus „Verlauf“. */
    public GradientDrawable pageGradient() {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{bgSecondary, bg});
        return d;
    }
}
