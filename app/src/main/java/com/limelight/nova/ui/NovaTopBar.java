package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.widget.ImageViewCompat;

import com.limelight.R;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaFocusManager;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

import java.util.ArrayList;
import java.util.List;

/**
 * NOVA PURE: Topbar – NOVA-Marke, Bereiche (Startseite, Bibliothek, PCs, Einstellungen),
 * rechts Verbindungsstatus und Uhr (beide in den Design-Einstellungen abschaltbar).
 */
public class NovaTopBar extends LinearLayout {
    public interface OnTabSelectedListener {
        void onTabSelected(int index);
    }

    private final LinearLayout tabs;
    private final NovaStatusBadge connection;
    private final TextClock clock;
    private final TextView brand;
    private final ImageView star;
    private final List<Tab> tabViews = new ArrayList<>();
    private OnTabSelectedListener listener;
    private int selected;

    public NovaTopBar(Context context) {
        this(context, null);
    }

    public NovaTopBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.nova_topbar_height));
        setClipChildren(false);
        setClipToPadding(false);

        int s2 = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        int s8 = getResources().getDimensionPixelSize(R.dimen.nova_space_8);

        star = new ImageView(context);
        star.setImageResource(R.drawable.nova_ic_star);
        addView(star, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        brand = new TextView(context);
        brand.setText(R.string.nova_brand);
        LayoutParams blp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        blp.setMarginStart(s2);
        blp.setMarginEnd(s8);
        addView(brand, blp);

        tabs = new LinearLayout(context);
        tabs.setOrientation(HORIZONTAL);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        tabs.setClipChildren(false);
        addView(tabs, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        connection = new NovaStatusBadge(context);
        addView(connection, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        clock = new TextClock(context);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("h:mm");
        LayoutParams clp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        clp.setMarginStart(getResources().getDimensionPixelSize(R.dimen.nova_space_6));
        addView(clock, clp);

        setTabs(context.getString(R.string.nova_tab_home), context.getString(R.string.nova_tab_library),
                context.getString(R.string.nova_tab_pcs), context.getString(R.string.nova_tab_settings));
        applyTokens();
    }

    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        ImageViewCompat.setImageTintList(star, android.content.res.ColorStateList.valueOf(t.accent));
        NovaType.apply(brand, NovaType.Style.H3);
        brand.setTypeface(NovaType.headingBold(getContext()));
        brand.setLetterSpacing(0.18f);
        NovaType.apply(clock, NovaType.Style.LABEL);
        clock.setTextColor(t.textPrimary);
        clock.setVisibility(t.showClock ? VISIBLE : GONE);
        connection.setVisibility(t.showConnection && connection.getText().length() > 0 ? VISIBLE : GONE);
        for (Tab tab : tabViews) {
            tab.applyTokens();
        }
    }

    public void setTabs(String... labels) {
        tabs.removeAllViews();
        tabViews.clear();
        int gap = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            Tab tab = new Tab(getContext());
            tab.setText(labels[i]);
            tab.setOnClickListener(v -> selectTab(index, true));
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(i == 0 ? 0 : gap);
            tabs.addView(tab, lp);
            tabViews.add(tab);
        }
        if (!tabViews.isEmpty()) {
            NovaFocusManager.walls(tabViews.get(0), View.FOCUS_LEFT);
            NovaFocusManager.walls(tabViews.get(tabViews.size() - 1), View.FOCUS_RIGHT);
        }
        selectTab(Math.min(selected, labels.length - 1), false);
    }

    public void selectTab(int index, boolean notify) {
        selected = index;
        for (int i = 0; i < tabViews.size(); i++) {
            tabViews.get(i).setSelectedTab(i == index);
        }
        if (notify && listener != null) {
            listener.onTabSelected(index);
        }
    }

    public View getTab(int index) {
        return tabViews.get(index);
    }

    public View getSelectedTab() {
        return tabViews.isEmpty() ? null : tabViews.get(selected);
    }

    public void setOnTabSelectedListener(OnTabSelectedListener l) {
        listener = l;
    }

    /** Verbindungsstatus rechts oben, z. B. „Arbeitszimmer-PC · 4 ms“. Leer = ausgeblendet. */
    public void setConnection(NovaStatusBadge.Level level, CharSequence text) {
        connection.setStatus(level, text == null ? "" : text);
        connection.setVisibility(NovaTokens.get(getContext()).showConnection && text != null && text.length() > 0 ? VISIBLE : GONE);
    }

    /** Ein Bereichs-Tab der Topbar. */
    private static final class Tab extends AppCompatTextView {
        private boolean selectedTab;
        private Drawable ring;
        private final Paint underline = new Paint(Paint.ANTI_ALIAS_FLAG);

        Tab(Context context) {
            super(context);
            setFocusable(true);
            setClickable(true);
            setGravity(Gravity.CENTER);
            int h = getResources().getDimensionPixelSize(R.dimen.nova_space_4);
            int v = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
            setPadding(h, v, h, v);
            applyTokens();
        }

        void applyTokens() {
            NovaTokens t = NovaTokens.get(getContext());
            NovaType.apply(this, NovaType.Style.LABEL);
            ring = NovaFocus.ring(getContext(), t.radiusPill);
            underline.setColor(t.accent);
            refresh();
        }

        void setSelectedTab(boolean selected) {
            selectedTab = selected;
            refresh();
        }

        private void refresh() {
            NovaTokens t = NovaTokens.get(getContext());
            setTextColor(selectedTab || isFocused() ? t.textPrimary : t.textSecondary);
            setBackground(isFocused() ? t.fill(t.surfaceFocused, t.radiusPill) : null);
            invalidate();
        }

        @Override
        protected void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
            super.onFocusChanged(focused, direction, previouslyFocusedRect);
            refresh();
            NovaFocus.animate(this, focused, NovaTokens.get(getContext()).scaleButton, false);
        }

        @Override
        public void draw(Canvas canvas) {
            super.draw(canvas);
            if (selectedTab && !isFocused()) {
                float h = Math.max(2f, getResources().getDisplayMetrics().density);
                float inset = getPaddingLeft();
                canvas.drawRect(inset, getHeight() - h, getWidth() - inset, getHeight(), underline);
            }
            if (isFocused() && ring != null) {
                ring.setBounds(0, 0, getWidth(), getHeight());
                ring.draw(canvas);
            }
        }
    }
}
