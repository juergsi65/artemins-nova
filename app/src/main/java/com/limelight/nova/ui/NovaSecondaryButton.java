package com.limelight.nova.ui;

import android.content.Context;
import android.util.AttributeSet;

import com.limelight.nova.NovaTokens;

/** NOVA PURE: Sekundär-Aktion (z. B. „Details“) – ruhige Fläche, Akzent nur im Fokus-Rahmen. */
public class NovaSecondaryButton extends NovaButton {
    private boolean danger;

    public NovaSecondaryButton(Context context) {
        super(context);
    }

    public NovaSecondaryButton(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    /** Destruktive Aktion (z. B. „Spiel beenden“): Text in Fehlerfarbe. */
    public void setDanger(boolean danger) {
        this.danger = danger;
        applyTokens();
    }

    @Override
    protected int fillColor(NovaTokens t, boolean focused) {
        return focused ? t.surfaceFocused : t.surfaceElevated;
    }

    @Override
    protected int textColor(NovaTokens t, boolean focused) {
        return danger ? t.error : t.textPrimary;
    }
}
