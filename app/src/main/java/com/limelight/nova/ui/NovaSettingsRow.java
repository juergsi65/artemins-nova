package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaFocusManager;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: Einstellungszeile. Die ganze Zeile ist ein Fokusziel.
 * <ul>
 *   <li>Auswahl-Modus: Segmente; ◀ ▶ ändern den Wert sofort. ◀ am ersten Wert wird nicht
 *       verbraucht → Fokus wandert zurück in die Kategorie-Liste.</li>
 *   <li>Schalter-Modus: A schaltet um; ▶ = an, ◀ = aus (◀ bei „aus“ verlässt die Zeile).</li>
 *   <li>Eigene Ansicht (z. B. Farbwähler-Vorschau): A löst den Klick aus.</li>
 * </ul>
 */
public class NovaSettingsRow extends LinearLayout {
    public interface OnValueChangeListener {
        void onValueChanged(NovaSettingsRow row, int index);
    }

    public interface OnToggleListener {
        void onToggled(NovaSettingsRow row, boolean checked);
    }

    private final TextView label;
    private final TextView summary;
    private final LinearLayout valueArea;
    private TextView[] segments;
    private NovaToggle toggle;
    private int selected;
    private OnValueChangeListener valueListener;
    private OnToggleListener toggleListener;
    private Drawable ring;
    private int tokenVersion = -1;

    public NovaSettingsRow(Context context) {
        this(context, null);
    }

    public NovaSettingsRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setFocusable(true);
        setClickable(true);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.nova_settings_row_height));
        int s4 = getResources().getDimensionPixelSize(R.dimen.nova_space_4);
        int s2 = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        setPadding(s4, s2, s2 + s2 / 2, s2);
        setWillNotDraw(false);

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        addView(texts, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        label = new TextView(context);
        texts.addView(label);
        summary = new TextView(context);
        summary.setVisibility(GONE);
        texts.addView(summary);

        valueArea = new LinearLayout(context);
        valueArea.setOrientation(HORIZONTAL);
        valueArea.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams vlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        vlp.setMarginStart(s4);
        addView(valueArea, vlp);
        setOnClickListener(v -> onActivate());
        applyTokens();
    }

    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        tokenVersion = NovaTokens.version();
        NovaType.apply(label, NovaType.Style.LABEL);
        NovaType.apply(summary, NovaType.Style.BODY_SMALL);
        ring = NovaFocus.ring(getContext(), t.radiusMedium);
        refreshSurface(isFocused());
        refreshSegments();
        if (toggle != null) {
            toggle.invalidate();
        }
    }

    public void setLabel(CharSequence text) {
        label.setText(text);
        setContentDescription(text);
    }

    public void setSummary(CharSequence text) {
        summary.setText(text);
        summary.setVisibility(text == null || text.length() == 0 ? GONE : VISIBLE);
    }

    /** Auswahl aus festen Werten (Segmente). */
    public void setOptions(CharSequence[] labels, int selectedIndex, OnValueChangeListener l) {
        valueArea.removeAllViews();
        toggle = null;
        valueListener = l;
        segments = new TextView[labels.length];
        int pad = getResources().getDimensionPixelSize(R.dimen.nova_space_3);
        int v = getResources().getDimensionPixelSize(R.dimen.nova_space_1) + 2;
        for (int i = 0; i < labels.length; i++) {
            TextView seg = new TextView(getContext());
            seg.setText(labels[i]);
            seg.setPadding(pad, v, pad, v);
            seg.setGravity(Gravity.CENTER);
            valueArea.addView(seg, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
            segments[i] = seg;
        }
        selected = Math.max(0, Math.min(selectedIndex, labels.length - 1));
        refreshSegments();
    }

    /** An/Aus-Schalter. */
    public void setToggle(boolean checked, OnToggleListener l) {
        valueArea.removeAllViews();
        segments = null;
        toggleListener = l;
        toggle = new NovaToggle(getContext());
        toggle.setChecked(checked, false);
        valueArea.addView(toggle);
        updateToggleDescription();
    }

    /** Beliebige Wert-Ansicht rechts (z. B. Farbfeld). A/Klick löst den OnClickListener aus. */
    public void setValueView(View view) {
        valueArea.removeAllViews();
        segments = null;
        toggle = null;
        if (view != null) {
            valueArea.addView(view);
        }
    }

    public int getSelectedIndex() {
        return selected;
    }

    public void setSelectedIndex(int index, boolean notify) {
        if (segments == null || index < 0 || index >= segments.length || index == selected) {
            return;
        }
        selected = index;
        refreshSegments();
        if (notify && valueListener != null) {
            valueListener.onValueChanged(this, index);
        }
    }

    public boolean isChecked() {
        return toggle != null && toggle.isChecked();
    }

    public void setChecked(boolean checked, boolean notify) {
        if (toggle == null || toggle.isChecked() == checked) {
            return;
        }
        toggle.setChecked(checked, true);
        updateToggleDescription();
        if (notify && toggleListener != null) {
            toggleListener.onToggled(this, checked);
        }
    }

    private void updateToggleDescription() {
        if (toggle != null) {
            setStateDescriptionCompat(getContext().getString(toggle.isChecked() ? R.string.nova_on : R.string.nova_off));
        }
    }

    private void setStateDescriptionCompat(CharSequence text) {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            setStateDescription(text);
        }
    }

    private void onActivate() {
        if (toggle != null) {
            setChecked(!toggle.isChecked(), true);
        } else if (segments != null) {
            setSelectedIndex((selected + 1) % segments.length, true);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int dir = NovaFocusManager.direction(keyCode);
        if (dir == View.FOCUS_LEFT || dir == View.FOCUS_RIGHT) {
            boolean forward = dir == View.FOCUS_RIGHT;
            if (segments != null) {
                int next = selected + (forward ? 1 : -1);
                if (next >= 0 && next < segments.length) {
                    setSelectedIndex(next, true);
                    return true;
                }
                return forward; // rechts am Ende: Wand; links am Anfang: Fokus darf zurück
            }
            if (toggle != null) {
                if (forward != toggle.isChecked()) {
                    setChecked(forward, true);
                    return true;
                }
                return forward;
            }
        }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_A) {
            performClick();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void refreshSegments() {
        if (segments == null) {
            return;
        }
        NovaTokens t = NovaTokens.get(getContext());
        for (int i = 0; i < segments.length; i++) {
            TextView seg = segments[i];
            NovaType.apply(seg, NovaType.Style.BODY_SMALL);
            boolean on = i == selected;
            seg.setTextColor(on ? t.onAccent : t.textSecondary);
            seg.setBackground(on ? t.fill(t.accent, t.radiusSmall) : null);
        }
        valueArea.setBackground(t.fill(t.bgSecondary, t.radiusMedium));
        int p = getResources().getDimensionPixelSize(R.dimen.nova_space_1) / 2 + 1;
        valueArea.setPadding(p, p, p, p);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            setStateDescription(segments[selected].getText());
        }
    }

    private void refreshSurface(boolean focused) {
        NovaTokens t = NovaTokens.get(getContext());
        setBackground(t.fill(focused ? t.surfaceFocused : t.surface, t.radiusMedium));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (tokenVersion != NovaTokens.version()) {
            applyTokens();
        }
    }

    @Override
    protected void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect);
        refreshSurface(focused);
        NovaTokens t = NovaTokens.get(getContext());
        NovaFocus.animate(this, focused, t.scaleRow, false);
        invalidate();
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        if (isFocused() && ring != null) {
            ring.setBounds(0, 0, getWidth(), getHeight());
            ring.draw(canvas);
        }
    }
}
