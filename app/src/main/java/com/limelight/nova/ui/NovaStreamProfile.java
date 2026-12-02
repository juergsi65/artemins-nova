package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: auswählbares Stream-Profil („4K Qualität“, „1080p Flüssig“, „Schlechte Verbindung“).
 * Ausgewählt = Akzent-Punkt + Akzentrand; Fokus = Doppelrahmen + Scale (unabhängig von der Auswahl).
 */
public class NovaStreamProfile extends NovaFocusCard {
    private final TextView title;
    private final TextView line1;
    private final TextView line2;
    private final View radio;
    private boolean checked;

    public NovaStreamProfile(Context context) {
        this(context, null);
    }

    public NovaStreamProfile(Context context, AttributeSet attrs) {
        super(context, attrs, NovaTokens.get(context).scaleButton);
        int p = getResources().getDimensionPixelSize(R.dimen.nova_space_4);
        int s1 = getResources().getDimensionPixelSize(R.dimen.nova_space_1);

        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(p, p, p, p);
        content.addView(col, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        LinearLayout head = new LinearLayout(context);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        col.addView(head, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        title = new TextView(context);
        title.setSingleLine(true);
        head.addView(title, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        radio = new View(context);
        int r = getResources().getDimensionPixelSize(R.dimen.nova_space_4);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(r, r);
        rlp.setMarginStart(getResources().getDimensionPixelSize(R.dimen.nova_space_2));
        head.addView(radio, rlp);

        line1 = new TextView(context);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        l1.topMargin = s1 * 2;
        col.addView(line1, l1);
        line2 = new TextView(context);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        l2.topMargin = s1;
        col.addView(line2, l2);
        applyTokens();
    }

    @Override
    public void applyTokens() {
        super.applyTokens();
        NovaType.apply(title, NovaType.Style.H3);
        NovaType.apply(line1, NovaType.Style.BODY_SMALL);
        NovaType.apply(line2, NovaType.Style.BODY_SMALL);
        refreshRadio();
    }

    public void bind(CharSequence name, CharSequence detail1, CharSequence detail2) {
        title.setText(name);
        line1.setText(detail1);
        line2.setText(detail2);
        line2.setVisibility(detail2 == null || detail2.length() == 0 ? GONE : VISIBLE);
        setContentDescription(name);
    }

    public void setChecked(boolean value) {
        checked = value;
        refreshRadio();
        applyTokens();
    }

    public boolean isChecked() {
        return checked;
    }

    private void refreshRadio() {
        NovaTokens t = NovaTokens.get(getContext());
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(checked ? t.accent : 0);
        dot.setStroke(Math.max(2, Math.round(getResources().getDisplayMetrics().density)),
                checked ? t.accent : t.textMuted);
        radio.setBackground(dot);
    }

    @Override
    protected int surfaceColor(NovaTokens t, boolean focused) {
        if (focused) {
            return t.surfaceFocused;
        }
        return checked ? t.surfaceElevated : t.surface;
    }
}
