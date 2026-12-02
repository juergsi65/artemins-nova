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

import androidx.core.graphics.ColorUtils;

import com.limelight.R;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaFocusManager;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

import java.util.ArrayList;
import java.util.List;

/**
 * NOVA PURE: Quick-Menü im Stream (seitliches Panel, deckt das Spiel nur links ab).
 * Öffnen: translationX + Alpha (180 ms), Fokus immer auf dem ersten Eintrag.
 * Schließen per B oder erneuter Kombination; vorher fokussierte View erhält den Fokus zurück.
 */
public class NovaQuickMenu extends LinearLayout {
    public interface Listener {
        void onItemSelected(int id);
        void onClosed();
    }

    private final TextView header;
    private final TextView subheader;
    private final LinearLayout items;
    private final List<Item> itemViews = new ArrayList<>();
    private Listener listener;
    private View focusBeforeOpen;
    private boolean open;

    public NovaQuickMenu(Context context) {
        this(context, null);
    }

    public NovaQuickMenu(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        int margin = getResources().getDimensionPixelSize(R.dimen.nova_content_margin);
        int s6 = getResources().getDimensionPixelSize(R.dimen.nova_space_6);
        setPadding(margin, margin / 2 + s6, s6, margin / 2);
        setVisibility(GONE);
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);

        header = new TextView(context);
        addView(header);
        subheader = new TextView(context);
        LayoutParams slp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        slp.topMargin = getResources().getDimensionPixelSize(R.dimen.nova_space_1);
        addView(subheader, slp);

        items = new LinearLayout(context);
        items.setOrientation(VERTICAL);
        items.setClipChildren(false);
        items.setClipToPadding(false);
        LayoutParams ilp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        ilp.topMargin = s6;
        addView(items, ilp);
        applyTokens();
    }

    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        // opakes Panel statt Blur
        setBackgroundColor(ColorUtils.setAlphaComponent(t.bg, 0xF2));
        NovaType.apply(header, NovaType.Style.H2);
        NovaType.apply(subheader, NovaType.Style.BODY_SMALL);
        for (Item i : itemViews) {
            i.applyTokens();
        }
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setHeader(CharSequence title, CharSequence subtitle) {
        header.setText(title);
        subheader.setText(subtitle);
        subheader.setVisibility(subtitle == null || subtitle.length() == 0 ? GONE : VISIBLE);
    }

    public void clearItems() {
        items.removeAllViews();
        itemViews.clear();
    }

    /** Eintrag hinzufügen. {@code value} erscheint rechtsbündig (z. B. aktuelles Profil). */
    public View addItem(int id, CharSequence label, CharSequence value, boolean danger) {
        Item item = new Item(getContext(), label, value, danger);
        item.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemSelected(id);
            }
        });
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = itemViews.isEmpty() ? 0 : getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        items.addView(item, lp);
        itemViews.add(item);
        // vertikale Liste: oben/unten Wand, seitlich bleibt der Fokus im Menü
        NovaFocusManager.walls(item, View.FOCUS_LEFT, View.FOCUS_RIGHT);
        if (itemViews.size() == 1) {
            NovaFocusManager.walls(item, View.FOCUS_UP);
        }
        for (int i = 0; i < itemViews.size(); i++) {
            Item it = itemViews.get(i);
            it.setNextFocusDownId(i == itemViews.size() - 1 ? it.getId() : View.NO_ID);
        }
        return item;
    }

    public void setItemValue(int index, CharSequence value) {
        if (index >= 0 && index < itemViews.size()) {
            itemViews.get(index).setValue(value);
        }
    }

    public boolean isOpen() {
        return open;
    }

    public void open() {
        if (open) {
            return;
        }
        open = true;
        View root = getRootView();
        focusBeforeOpen = root != null ? root.findFocus() : null;
        NovaTokens t = NovaTokens.get(getContext());
        setVisibility(VISIBLE);
        animate().cancel();
        if (t.durOverlay == 0) {
            setTranslationX(0);
            setAlpha(1f);
        } else {
            setTranslationX(-getResources().getDimension(R.dimen.nova_space_8));
            setAlpha(0f);
            animate().translationX(0).alpha(1f).setDuration(t.durOverlay)
                    .setInterpolator(NovaFocus.DECELERATE).start();
        }
        if (!itemViews.isEmpty()) {
            NovaFocusManager.requestInitialFocus(itemViews.get(0));
        }
    }

    public void close() {
        if (!open) {
            return;
        }
        open = false;
        NovaTokens t = NovaTokens.get(getContext());
        animate().cancel();
        Runnable end = () -> {
            setVisibility(GONE);
            if (focusBeforeOpen != null && focusBeforeOpen.isAttachedToWindow()) {
                focusBeforeOpen.requestFocus();
            }
            focusBeforeOpen = null;
            if (listener != null) {
                listener.onClosed();
            }
        };
        if (t.durOverlay == 0) {
            end.run();
        } else {
            animate().translationX(-getResources().getDimension(R.dimen.nova_space_8)).alpha(0f)
                    .setDuration(t.durOverlay).setInterpolator(NovaFocus.STANDARD).withEndAction(end).start();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (open && event.getAction() == KeyEvent.ACTION_UP && NovaFocusManager.isBack(event.getKeyCode())) {
            close();
            return true;
        }
        if (open && event.getAction() == KeyEvent.ACTION_DOWN && NovaFocusManager.isBack(event.getKeyCode())) {
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    /** Ein Menüeintrag. */
    private static final class Item extends LinearLayout {
        private final TextView label;
        private final TextView value;
        private final boolean danger;
        private Drawable ring;

        Item(Context context, CharSequence text, CharSequence valueText, boolean danger) {
            super(context);
            this.danger = danger;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setFocusable(true);
            setClickable(true);
            setId(View.generateViewId());
            setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.nova_settings_row_height));
            int p = getResources().getDimensionPixelSize(R.dimen.nova_space_4);
            setPadding(p, 0, p, 0);
            label = new TextView(context);
            label.setText(text);
            addView(label, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            value = new TextView(context);
            addView(value, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
            setValue(valueText);
            setWillNotDraw(false);
            applyTokens();
        }

        void setValue(CharSequence v) {
            value.setText(v);
            value.setVisibility(v == null || v.length() == 0 ? GONE : VISIBLE);
        }

        void applyTokens() {
            NovaTokens t = NovaTokens.get(getContext());
            NovaType.apply(label, NovaType.Style.LABEL);
            NovaType.apply(value, NovaType.Style.BODY_SMALL);
            label.setTextColor(danger ? t.error : t.textPrimary);
            ring = NovaFocus.ring(getContext(), t.radiusMedium);
            refresh(isFocused());
        }

        private void refresh(boolean focused) {
            NovaTokens t = NovaTokens.get(getContext());
            setBackground(focused ? t.fill(t.surfaceFocused, t.radiusMedium) : null);
            setAlpha(focused ? 1f : 0.9f);
        }

        @Override
        protected void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
            super.onFocusChanged(focused, direction, previouslyFocusedRect);
            refresh(focused);
            NovaFocus.animate(this, focused, NovaTokens.get(getContext()).scaleRow, false);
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
}
