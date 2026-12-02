package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: Gamepad-Hinweise am unteren Rand. Neutrale Kreis-Glyphen mit Buchstaben,
 * keine Hersteller-Symbole oder -Farben.
 */
public class NovaControllerHints extends LinearLayout {
    public NovaControllerHints(Context context) {
        this(context, null);
    }

    public NovaControllerHints(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setFocusable(false);
        setDefaultHints();
    }

    /** Standard: A Auswählen · B Zurück · X Optionen · Y Suche. */
    public void setDefaultHints() {
        Context c = getContext();
        setHints(c.getString(R.string.nova_hint_a), c.getString(R.string.nova_hint_select),
                c.getString(R.string.nova_hint_b), c.getString(R.string.nova_hint_back),
                c.getString(R.string.nova_hint_x), c.getString(R.string.nova_hint_options),
                c.getString(R.string.nova_hint_y), c.getString(R.string.nova_hint_search));
    }

    /** Paare aus Glyphe und Beschriftung, z. B. ("A", "Verbinden", "B", "Zurück"). */
    public void setHints(String... glyphLabelPairs) {
        removeAllViews();
        Context c = getContext();
        NovaTokens t = NovaTokens.get(c);
        int glyphSize = getResources().getDimensionPixelSize(R.dimen.nova_hint_glyph);
        int gap = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        int groupGap = getResources().getDimensionPixelSize(R.dimen.nova_space_6);
        for (int i = 0; i + 1 < glyphLabelPairs.length; i += 2) {
            TextView glyph = new TextView(c);
            NovaType.apply(glyph, NovaType.Style.LABEL);
            glyph.setTypeface(NovaType.bold(c));
            glyph.setTextColor(t.textSecondary);
            glyph.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.nova_text_caption));
            glyph.setGravity(Gravity.CENTER);
            glyph.setText(glyphLabelPairs[i]);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setStroke(Math.max(2, Math.round(getResources().getDisplayMetrics().density)), t.textSecondary);
            glyph.setBackground(circle);
            LayoutParams glp = new LayoutParams(glyphSize, glyphSize);
            glp.setMarginStart(i == 0 ? 0 : groupGap);
            addView(glyph, glp);

            TextView label = new TextView(c);
            NovaType.apply(label, NovaType.Style.BODY_SMALL);
            label.setText(glyphLabelPairs[i + 1]);
            LayoutParams llp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            llp.setMarginStart(gap);
            addView(label, llp);
        }
    }
}
