package com.limelight.nova;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.limelight.R;

/**
 * NOVA PURE: Typografie-Skala (Space Grotesk für Überschriften, Inter für Text).
 * Mindestgröße für sichtbaren Text: Body Small = 24 px auf dem 1080p-Canvas.
 */
public final class NovaType {
    public enum Style { DISPLAY, H1, H2, H3, BODY, BODY_SMALL, CAPTION, BUTTON, LABEL }

    private static Typeface inter, interMedium, interSemi, interBold, groteskSemi, groteskBold;

    private NovaType() {}

    private static Typeface font(Context c, int id) {
        try {
            Typeface t = ResourcesCompat.getFont(c, id);
            return t != null ? t : Typeface.DEFAULT;
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }

    private static synchronized void load(Context c) {
        if (inter != null) {
            return;
        }
        Context app = c.getApplicationContext();
        inter = font(app, R.font.nova_inter_regular);
        interMedium = font(app, R.font.nova_inter_medium);
        interSemi = font(app, R.font.nova_inter_semibold);
        interBold = font(app, R.font.nova_inter_bold);
        groteskSemi = font(app, R.font.nova_spacegrotesk_semibold);
        groteskBold = font(app, R.font.nova_spacegrotesk_bold);
    }

    public static Typeface typeface(Context c, Style style) {
        load(c);
        switch (style) {
            case DISPLAY: case H1: case H2: case H3: return groteskSemi;
            case BUTTON: case LABEL: return interSemi;
            case CAPTION: return interSemi;
            case BODY_SMALL: return interMedium;
            default: return inter;
        }
    }

    public static Typeface bold(Context c) {
        load(c);
        return interBold;
    }

    public static Typeface headingBold(Context c) {
        load(c);
        return groteskBold;
    }

    public static int sizeRes(Style style) {
        switch (style) {
            case DISPLAY: return R.dimen.nova_text_display;
            case H1: return R.dimen.nova_text_h1;
            case H2: return R.dimen.nova_text_h2;
            case H3: return R.dimen.nova_text_h3;
            case BODY: case BUTTON: case LABEL: return R.dimen.nova_text_body;
            case CAPTION: return R.dimen.nova_text_caption;
            default: return R.dimen.nova_text_body_small;
        }
    }

    /** Wendet Schrift, Größe und Grundfarbe an. */
    public static void apply(TextView view, Style style) {
        Context c = view.getContext();
        NovaTokens t = NovaTokens.get(c);
        view.setTypeface(typeface(c, style));
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, c.getResources().getDimension(sizeRes(style)));
        view.setIncludeFontPadding(false);
        switch (style) {
            case BODY: case BODY_SMALL: view.setTextColor(t.textSecondary); break;
            case CAPTION: view.setTextColor(t.textMuted); view.setAllCaps(true); view.setLetterSpacing(0.08f); break;
            case DISPLAY: view.setTextColor(t.textPrimary); view.setLetterSpacing(-0.02f); break;
            default: view.setTextColor(t.textPrimary);
        }
    }
}
