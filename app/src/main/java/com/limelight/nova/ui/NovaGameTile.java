package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: Spielkachel (Cover 3:4 aus Apollo/Sunshine).
 * Zustände: normal (Alpha 0.78) · fokussiert (Scale 1.08, Doppelrahmen, vorgerenderter Glow) ·
 * gedrückt (kurzer Scale-Dip). Ohne Cover: Spieltitel auf ruhiger Fläche, keine Zufallsfarben.
 */
public class NovaGameTile extends FrameLayout {
    private final View glow;
    private final FrameLayout card;
    private final ImageView cover;
    private final TextView fallbackTitle;
    private final NovaStatusBadge badge;
    private int tokenVersion = -1;
    private float radius;

    public NovaGameTile(Context context) {
        this(context, null);
    }

    public NovaGameTile(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClipChildren(false);
        setClipToPadding(false);
        setFocusable(true);
        setClickable(true);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);

        int g = getResources().getDimensionPixelSize(R.dimen.nova_focus_glow);
        glow = new View(context);
        glow.setAlpha(0f);
        LayoutParams glp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        glp.setMargins(-g, -g, -g, -g);
        addView(glow, glp);

        card = new FrameLayout(context);
        addView(card, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        fallbackTitle = new TextView(context);
        fallbackTitle.setGravity(Gravity.CENTER);
        int p = getResources().getDimensionPixelSize(R.dimen.nova_space_3);
        fallbackTitle.setPadding(p, p, p, p);
        fallbackTitle.setMaxLines(4);
        card.addView(fallbackTitle, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        cover = new ImageView(context);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(cover, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        badge = new NovaStatusBadge(context);
        badge.setVisibility(GONE);
        LayoutParams blp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        int m = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        blp.setMargins(m, m, m, m);
        card.addView(badge, blp);

        card.setClipToOutline(true);
        card.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        applyTokens();
    }

    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        tokenVersion = NovaTokens.version();
        radius = t.radiusLarge;
        card.setBackground(t.fill(t.surfaceElevated, radius));
        card.invalidateOutline();
        NovaType.apply(fallbackTitle, NovaType.Style.H3);
        glow.setBackground(NovaFocus.glow(getContext()));
        boolean focused = isFocused();
        setForeground(focused ? NovaFocus.ring(getContext(), radius) : null);
        setAlpha(focused ? 1f : t.alphaUnfocused);
    }

    /** Größe aus der Einstellung „Kachelgröße“. Aufrufer setzt die LayoutParams damit. */
    public static int widthPx(Context c) {
        return NovaTokens.get(c).tileWidth;
    }

    public static int heightPx(Context c) {
        return NovaTokens.get(c).tileHeight;
    }

    public void bind(CharSequence title, Drawable coverArt) {
        fallbackTitle.setText(title);
        setContentDescription(title);
        setCover(coverArt);
    }

    public void setCover(Drawable coverArt) {
        cover.setImageDrawable(coverArt);
        cover.setVisibility(coverArt != null ? VISIBLE : INVISIBLE);
    }

    public ImageView getCoverView() {
        return cover;
    }

    /** Kleines Label oben links, z. B. „Läuft“. null = ausblenden. */
    public void setBadge(NovaStatusBadge.Level level, CharSequence text) {
        if (text == null) {
            badge.setVisibility(GONE);
        } else {
            badge.setStatus(level, text);
            badge.setVisibility(VISIBLE);
        }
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
        NovaTokens t = NovaTokens.get(getContext());
        setForeground(focused ? NovaFocus.ring(getContext(), radius) : null);
        glow.animate().cancel();
        if (t.durFocus == 0) {
            glow.setAlpha(focused ? 1f : 0f);
        } else {
            glow.animate().alpha(focused ? 1f : 0f).setDuration(t.durFocus).start();
        }
        NovaFocus.animate(this, focused, t.scaleTile, true);
    }

    @Override
    public void setPressed(boolean pressed) {
        boolean changed = pressed != isPressed();
        super.setPressed(pressed);
        if (changed && isFocused()) {
            NovaFocus.press(this, pressed, NovaTokens.get(getContext()).scaleTile);
        }
    }
}
