package com.limelight.nova;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.preference.PreferenceManager;

/**
 * NOVA PURE: persistente Design-Einstellungen. Alle Werte überleben einen Neustart
 * (SharedPreferences). Alte Schlüssel der ersten NOVA-Version werden einmalig übernommen.
 */
public final class NovaPrefs {
    public static final String KEY_LAYOUT = "nova_pure_layout";
    public static final String KEY_ACCENT = "nova_pure_accent";
    public static final String KEY_BACKGROUND = "nova_pure_background";
    public static final String KEY_BACKGROUND_IMAGE = "nova_pure_background_image";
    public static final String KEY_THEME = "nova_pure_theme";
    public static final String KEY_TILE_SIZE = "nova_pure_tile_size";
    public static final String KEY_RADIUS = "nova_pure_radius";
    public static final String KEY_ANIMATION = "nova_pure_animation";
    public static final String KEY_CLOCK = "nova_pure_clock";
    public static final String KEY_CONNECTION = "nova_pure_connection";
    private static final String KEY_MIGRATED = "nova_pure_migrated";

    public static final String LAYOUT_HYBRID = "hybrid";
    public static final String LAYOUT_HORIZON = "horizon";
    public static final String LAYOUT_GRID = "grid";
    /** Versteckter Fallback: unverändertes Artemis-Layout. */
    public static final String LAYOUT_CLASSIC = "classic";

    public static final String BG_GRADIENT = "gradient";
    public static final String BG_KEYART = "keyart";
    public static final String BG_IMAGE = "image";
    public static final String BG_SOLID = "solid";

    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";

    public static final String TILE_COMPACT = "compact";
    public static final String TILE_NORMAL = "normal";
    public static final String TILE_LARGE = "large";

    public static final String RADIUS_SQUARE = "square";
    public static final String RADIUS_SOFT = "soft";
    public static final String RADIUS_ROUND = "round";

    public static final String ANIM_FULL = "full";
    public static final String ANIM_REDUCED = "reduced";
    public static final String ANIM_OFF = "off";

    public static final int DEFAULT_ACCENT = 0xFF42DDF4;

    private NovaPrefs() {}

    @SuppressWarnings("deprecation")
    public static SharedPreferences get(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
        migrate(prefs);
        return prefs;
    }

    private static void migrate(SharedPreferences prefs) {
        if (prefs.getBoolean(KEY_MIGRATED, false)) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        String oldLayout = prefs.getString("nova_layout", null);
        if (oldLayout != null && !prefs.contains(KEY_LAYOUT)) {
            if (LAYOUT_GRID.equals(oldLayout) || LAYOUT_CLASSIC.equals(oldLayout) || LAYOUT_HORIZON.equals(oldLayout)) {
                editor.putString(KEY_LAYOUT, oldLayout);
            }
        }
        editor.putBoolean(KEY_MIGRATED, true).apply();
    }

    public static String layout(Context c) { return get(c).getString(KEY_LAYOUT, LAYOUT_HYBRID); }
    public static String background(Context c) { return get(c).getString(KEY_BACKGROUND, BG_KEYART); }
    public static String backgroundImage(Context c) { return get(c).getString(KEY_BACKGROUND_IMAGE, null); }
    public static String theme(Context c) { return get(c).getString(KEY_THEME, THEME_DARK); }
    public static String tileSize(Context c) { return get(c).getString(KEY_TILE_SIZE, TILE_NORMAL); }
    public static String radius(Context c) { return get(c).getString(KEY_RADIUS, RADIUS_SOFT); }
    public static String animation(Context c) { return get(c).getString(KEY_ANIMATION, ANIM_FULL); }
    public static boolean clock(Context c) { return get(c).getBoolean(KEY_CLOCK, true); }
    public static boolean connection(Context c) { return get(c).getBoolean(KEY_CONNECTION, true); }

    /** Gewählte Akzentfarbe, wie gespeichert (vor Kontrastkorrektur). */
    public static int accent(Context c) {
        String value = get(c).getString(KEY_ACCENT, null);
        if (value == null) {
            return DEFAULT_ACCENT;
        }
        try {
            return Color.parseColor(value) | 0xFF000000;
        } catch (IllegalArgumentException e) {
            return DEFAULT_ACCENT;
        }
    }

    public static void putString(Context c, String key, String value) {
        get(c).edit().putString(key, value).apply();
    }

    public static void putBoolean(Context c, String key, boolean value) {
        get(c).edit().putBoolean(key, value).apply();
    }

    public static void putAccent(Context c, int color) {
        putString(c, KEY_ACCENT, String.format("#%06X", color & 0xFFFFFF));
    }

    public static boolean isNovaKey(String key) {
        return key != null && key.startsWith("nova_pure_");
    }
}
