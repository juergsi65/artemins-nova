package com.limelight.nova.ui;

import android.content.Context;
import android.util.AttributeSet;

import com.limelight.nova.NovaTokens;

/** NOVA PURE: Primär-Aktion (z. B. „Spiel starten“) – Akzentfläche, der eine gezielte Akzent-Einsatz. */
public class NovaPrimaryButton extends NovaButton {
    public NovaPrimaryButton(Context context) {
        super(context);
    }

    public NovaPrimaryButton(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected int fillColor(NovaTokens t, boolean focused) {
        return t.accent;
    }

    @Override
    protected int textColor(NovaTokens t, boolean focused) {
        return t.onAccent;
    }
}
