package com.limelight.nova;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.LruCache;

import androidx.core.graphics.ColorUtils;

/**
 * NOVA PURE: Hero-Hintergrund aus dem vorhandenen Cover. Apollo/Sunshine liefern kein 16:9-Key-Art,
 * deshalb wird einmal pro Spiel eine Grundfarbe aus dem Cover gewonnen und gecacht.
 * Kein Blur, keine Zufallsfarben.
 */
public final class NovaArtwork {
    private static final LruCache<String, Integer> COLORS = new LruCache<>(256);

    private NovaArtwork() {}

    /** Kräftigste, häufige Farbe des Covers (24×24-Raster, Gewichtung nach Sättigung). */
    public static int dominantColor(String key, Bitmap cover, int fallback) {
        if (key != null) {
            Integer cached = COLORS.get(key);
            if (cached != null) {
                return cached;
            }
        }
        if (cover == null || cover.isRecycled()) {
            return fallback;
        }
        Bitmap small = Bitmap.createScaledBitmap(cover, 24, 24, true);
        float[] hsl = new float[3];
        double r = 0, g = 0, b = 0, weight = 0;
        for (int y = 0; y < 24; y++) {
            for (int x = 0; x < 24; x++) {
                int p = small.getPixel(x, y);
                ColorUtils.colorToHSL(p, hsl);
                // sehr dunkle/helle Pixel und Grautöne zählen kaum
                double w = hsl[1] * (1 - Math.abs(hsl[2] - 0.5) * 1.6);
                if (w <= 0.02) {
                    continue;
                }
                r += Color.red(p) * w;
                g += Color.green(p) * w;
                b += Color.blue(p) * w;
                weight += w;
            }
        }
        if (small != cover) {
            small.recycle();
        }
        int result = weight > 0
                ? Color.rgb((int) (r / weight), (int) (g / weight), (int) (b / weight))
                : fallback;
        if (key != null) {
            COLORS.put(key, result);
        }
        return result;
    }

    /** Hero-Fläche: Grundfarbe des Spiels, zum Seitenhintergrund hin auslaufend. */
    public static GradientDrawable heroBackground(int gameColor, NovaTokens t) {
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(gameColor, hsl);
        hsl[1] = Math.min(hsl[1], 0.55f);
        hsl[2] = t.dark ? 0.16f : 0.86f;
        int tone = ColorUtils.HSLToColor(hsl);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TR_BL,
                new int[]{tone, ColorUtils.blendARGB(tone, t.bg, 0.6f), t.bg});
        return d;
    }

    /** Lesbarkeits-Scrim links unter dem Titel (statisch, kein Blur). */
    public static GradientDrawable textScrim(NovaTokens t) {
        return new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{t.bg, ColorUtils.setAlphaComponent(t.bg, 0xB0), ColorUtils.setAlphaComponent(t.bg, 0)});
    }
}
