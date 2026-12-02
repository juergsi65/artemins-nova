package com.limelight.nova;

import android.graphics.Color;

/**
 * NOVA PURE: Kontrastprüfung nach WCAG 2.x und automatische Korrektur freier Akzentfarben.
 */
public final class NovaContrast {
    public static final double MIN_TEXT = 4.5;

    private NovaContrast() {}

    private static double channel(int c) {
        double v = c / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    public static double luminance(int color) {
        return 0.2126 * channel(Color.red(color))
                + 0.7152 * channel(Color.green(color))
                + 0.0722 * channel(Color.blue(color));
    }

    public static double ratio(int a, int b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /**
     * Hellt bzw. dunkelt die Farbe in kleinen HSL-Schritten ab, bis sie gegen den Hintergrund
     * mindestens {@code min} erreicht. Farbton und Sättigung bleiben erhalten.
     */
    public static int ensure(int color, int background, double min) {
        if (ratio(color, background) >= min) {
            return color | 0xFF000000;
        }
        float[] hsl = new float[3];
        androidx.core.graphics.ColorUtils.colorToHSL(color, hsl);
        boolean lighten = luminance(background) < 0.5;
        for (int i = 0; i < 50; i++) {
            hsl[2] = Math.max(0f, Math.min(1f, hsl[2] + (lighten ? 0.02f : -0.02f)));
            int candidate = androidx.core.graphics.ColorUtils.HSLToColor(hsl);
            if (ratio(candidate, background) >= min) {
                return candidate | 0xFF000000;
            }
        }
        return lighten ? Color.WHITE : Color.BLACK;
    }

    /** Text auf einer Akzentfläche: dunkel oder weiß, je nachdem was mehr Kontrast hat. */
    public static int onColor(int fill, int dark, int light) {
        return ratio(dark, fill) >= ratio(light, fill) ? dark : light;
    }
}
