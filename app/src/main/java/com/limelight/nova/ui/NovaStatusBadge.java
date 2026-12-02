package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;

import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.drawable.DrawableCompat;

import com.limelight.R;
import com.limelight.nova.NovaContrast;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: Status-Pill (Verbindungsqualität, Host-Status, HUD-Werte).
 * Status nie nur über Farbe: Form-Glyphe ● gut · ◆ Warnung · ■ kritisch + Text.
 */
public class NovaStatusBadge extends AppCompatTextView {
    public enum Level { GOOD, WARN, BAD, NEUTRAL, ACCENT }

    private Level level = Level.NEUTRAL;
    private boolean filled = true;

    public NovaStatusBadge(Context context) {
        this(context, null);
    }

    public NovaStatusBadge(Context context, AttributeSet attrs) {
        super(context, attrs);
        setGravity(Gravity.CENTER_VERTICAL);
        setSingleLine(true);
        int h = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        int v = getResources().getDimensionPixelSize(R.dimen.nova_space_1);
        setPadding(h, v, h, v);
        setCompoundDrawablePadding(getResources().getDimensionPixelSize(R.dimen.nova_space_2));
        setFocusable(false);
        apply();
    }

    /** Pill mit Hintergrund (Standard) oder nur Glyphe + Text (z. B. im HUD). */
    public void setFilled(boolean filled) {
        this.filled = filled;
        apply();
    }

    public void setStatus(Level level, CharSequence text) {
        this.level = level;
        setText(text);
        apply();
    }

    public Level getLevel() {
        return level;
    }

    public static int levelColor(NovaTokens t, Level level) {
        switch (level) {
            case GOOD: return t.success;
            case WARN: return t.warning;
            case BAD: return t.error;
            case ACCENT: return t.accent;
            default: return t.textSecondary;
        }
    }

    private void apply() {
        NovaTokens t = NovaTokens.get(getContext());
        NovaType.apply(this, NovaType.Style.LABEL);
        int base = levelColor(t, level);
        // Textfarbe muss auch im hellen Theme ≥ 4.5:1 erreichen
        int text = NovaContrast.ensure(base, t.dark ? t.surface : t.bg, NovaContrast.MIN_TEXT);
        setTextColor(level == Level.NEUTRAL ? t.textSecondary : text);
        setBackground(filled ? t.fill(ColorUtils.setAlphaComponent(base, 0x29), t.radiusPill) : null);

        int glyphRes;
        switch (level) {
            case WARN: glyphRes = R.drawable.nova_ic_status_warn; break;
            case BAD: glyphRes = R.drawable.nova_ic_status_bad; break;
            default: glyphRes = R.drawable.nova_ic_status_good; break;
        }
        Drawable glyph = ContextCompat.getDrawable(getContext(), glyphRes);
        if (glyph != null) {
            glyph = DrawableCompat.wrap(glyph.mutate());
            DrawableCompat.setTint(glyph, level == Level.NEUTRAL ? t.textMuted : text);
        }
        setCompoundDrawablesRelativeWithIntrinsicBounds(glyph, null, null, null);
    }
}
