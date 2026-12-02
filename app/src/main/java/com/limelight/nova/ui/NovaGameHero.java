package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.nova.NovaArtwork;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaPrefs;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: Hero-Bereich des fokussierten Spiels.
 * Hintergrund aus der Cover-Grundfarbe (oder Verlauf/Einfarbig laut Einstellung), großes Cover rechts,
 * Titel/Meta links, Primär- und Sekundär-Button. Wechsel per Crossfade (240 ms, nur Alpha).
 * Leere Felder (z. B. Genre) werden ausgeblendet, nie mit Platzhaltern gefüllt.
 */
public class NovaGameHero extends FrameLayout {
    private final Layer[] layers = new Layer[2];
    private int front;
    private final View scrim;
    private final TextView meta;
    private final TextView title;
    private final TextView subtitle;
    private final NovaPrimaryButton primary;
    private final NovaSecondaryButton secondary;
    private String currentKey;

    public NovaGameHero(Context context) {
        this(context, null);
    }

    public NovaGameHero(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClipChildren(false);
        int margin = getResources().getDimensionPixelSize(R.dimen.nova_content_margin);
        int s2 = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        int s6 = getResources().getDimensionPixelSize(R.dimen.nova_space_6);

        layers[0] = new Layer(context);
        layers[1] = new Layer(context);
        layers[1].setAlpha(0f);
        addView(layers[0], new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(layers[1], new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        scrim = new View(context);
        addView(scrim, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        LinearLayout text = new LinearLayout(context);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setClipChildren(false);
        text.setClipToPadding(false);
        text.setPadding(margin, 0, margin, 0);
        LayoutParams tlp = new LayoutParams((int) (getResources().getDisplayMetrics().widthPixels * 0.55f),
                LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.BOTTOM);
        tlp.bottomMargin = s6;
        addView(text, tlp);

        meta = new TextView(context);
        text.addView(meta);
        title = new TextView(context);
        title.setMaxLines(2);
        LinearLayout.LayoutParams ttl = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        ttl.topMargin = s2;
        text.addView(title, ttl);
        subtitle = new TextView(context);
        LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        stl.topMargin = s2;
        text.addView(subtitle, stl);

        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setClipChildren(false);
        buttons.setClipToPadding(false);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        blp.topMargin = s6;
        text.addView(buttons, blp);

        primary = new NovaPrimaryButton(context);
        primary.setText(R.string.nova_action_play);
        primary.setIcon(R.drawable.nova_ic_play);
        buttons.addView(primary);
        secondary = new NovaSecondaryButton(context);
        secondary.setText(R.string.nova_action_details);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        slp.setMarginStart(getResources().getDimensionPixelSize(R.dimen.nova_space_4));
        buttons.addView(secondary, slp);

        applyTokens();
    }

    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        NovaType.apply(meta, NovaType.Style.CAPTION);
        NovaType.apply(title, NovaType.Style.DISPLAY);
        NovaType.apply(subtitle, NovaType.Style.BODY);
        scrim.setBackground(NovaArtwork.textScrim(t));
        primary.applyTokens();
        secondary.applyTokens();
        layers[0].applyTokens();
        layers[1].applyTokens();
    }

    public NovaPrimaryButton getPrimaryButton() {
        return primary;
    }

    public NovaSecondaryButton getSecondaryButton() {
        return secondary;
    }

    /**
     * Zeigt ein Spiel. {@code key} identifiziert das Spiel (für den Farb-Cache und um
     * unnötige Wechsel zu vermeiden). Leere Texte blenden die Zeile aus.
     */
    public void show(String key, CharSequence gameTitle, CharSequence metaLine, CharSequence subLine,
                     Drawable coverArt, Bitmap coverBitmap) {
        boolean sameGame = key != null && key.equals(currentKey);
        currentKey = key;
        setText(title, gameTitle);
        setText(meta, metaLine);
        setText(subtitle, subLine);
        if (sameGame) {
            layers[front].bind(key, coverArt, coverBitmap);
            return;
        }
        NovaTokens t = NovaTokens.get(getContext());
        int back = 1 - front;
        layers[back].bind(key, coverArt, coverBitmap);
        layers[back].animate().cancel();
        layers[front].animate().cancel();
        if (t.durArtwork == 0) {
            layers[back].setAlpha(1f);
            layers[front].setAlpha(0f);
        } else {
            layers[back].animate().alpha(1f).setDuration(t.durArtwork).setInterpolator(NovaFocus.STANDARD).start();
            layers[front].animate().alpha(0f).setDuration(t.durArtwork).setInterpolator(NovaFocus.STANDARD).start();
        }
        front = back;
    }

    private static void setText(TextView view, CharSequence text) {
        view.setText(text);
        view.setVisibility(text == null || text.length() == 0 ? GONE : VISIBLE);
    }

    /** Eine Bildebene: Hintergrund + großes Cover rechts. */
    private static final class Layer extends FrameLayout {
        private final ImageView cover;
        private float radius;

        Layer(Context context) {
            super(context);
            cover = new ImageView(context);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            int margin = getResources().getDimensionPixelSize(R.dimen.nova_content_margin);
            int h = (int) (getResources().getDisplayMetrics().heightPixels * 0.42f);
            LayoutParams clp = new LayoutParams(Math.round(h * 0.75f), h, Gravity.END | Gravity.CENTER_VERTICAL);
            clp.setMarginEnd(margin);
            addView(cover, clp);
            cover.setClipToOutline(true);
            cover.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                }
            });
        }

        void applyTokens() {
            radius = NovaTokens.get(getContext()).radiusLarge;
            cover.invalidateOutline();
        }

        void bind(String key, Drawable coverArt, Bitmap coverBitmap) {
            NovaTokens t = NovaTokens.get(getContext());
            cover.setImageDrawable(coverArt);
            cover.setVisibility(coverArt != null ? VISIBLE : GONE);
            switch (t.background) {
                case NovaPrefs.BG_SOLID:
                    setBackgroundColor(t.bg);
                    break;
                case NovaPrefs.BG_GRADIENT:
                    setBackground(t.pageGradient());
                    break;
                default:
                    // Key-Art bzw. eigenes Bild: Phase 6 ergänzt das eigene Bild; bis dahin Cover-Farbe
                    setBackground(NovaArtwork.heroBackground(
                            NovaArtwork.dominantColor(key, coverBitmap, t.surface), t));
            }
        }
    }
}
