package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.ColorUtils;

import com.limelight.R;
import com.limelight.nova.NovaContrast;
import com.limelight.nova.NovaFocus;
import com.limelight.nova.NovaFocusManager;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

import java.util.Locale;

/**
 * NOVA PURE: Akzentfarbe wählen – 8 Presets, eigene Farbe über zwei Regler (Farbton, Helligkeit)
 * oder HEX-Eingabe. Kontrast wird live gegen den Seitenhintergrund geprüft (≥ 4.5:1);
 * zu schwache Farben werden automatisch angepasst und als „angepasst“ angezeigt.
 */
public class NovaColorPicker extends LinearLayout {
    public interface Listener {
        /** @param chosen gewählte Farbe, @param effective nach Kontrastkorrektur */
        void onColorChanged(int chosen, int effective);
    }

    private static final float SATURATION = 0.85f;

    private final SwatchStrip swatches;
    private final Slider hue;
    private final Slider lightness;
    private final TextView hex;
    private final TextView contrast;
    private final NovaSecondaryButton hexButton;
    private final int[] presets;
    private int color;
    private Listener listener;

    public NovaColorPicker(Context context) {
        this(context, null);
    }

    public NovaColorPicker(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        String[] raw = getResources().getStringArray(R.array.nova_pure_accent_presets);
        presets = new int[raw.length];
        for (int i = 0; i < raw.length; i++) {
            presets[i] = Color.parseColor(raw[i]);
        }
        int s3 = getResources().getDimensionPixelSize(R.dimen.nova_space_3);
        int s4 = getResources().getDimensionPixelSize(R.dimen.nova_space_4);

        swatches = new SwatchStrip(context);
        addView(swatches, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        hue = new Slider(context, true);
        hue.setContentDescription(context.getString(R.string.nova_color_hue));
        LayoutParams hlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        hlp.topMargin = s4;
        addView(caption(context, R.string.nova_color_hue), hlp);
        addView(hue, sliderParams(s3));

        lightness = new Slider(context, false);
        lightness.setContentDescription(context.getString(R.string.nova_color_lightness));
        LayoutParams llp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        llp.topMargin = s4;
        addView(caption(context, R.string.nova_color_lightness), llp);
        addView(lightness, sliderParams(s3));

        LinearLayout info = new LinearLayout(context);
        info.setOrientation(HORIZONTAL);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.setClipChildren(false);
        LayoutParams ilp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        ilp.topMargin = s4;
        addView(info, ilp);
        hex = new TextView(context);
        info.addView(hex);
        contrast = new TextView(context);
        LayoutParams clp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        clp.setMarginStart(s4);
        info.addView(contrast, clp);
        hexButton = new NovaSecondaryButton(context);
        hexButton.setText(R.string.nova_color_hex);
        hexButton.setOnClickListener(v -> showHexDialog());
        info.addView(hexButton);

        hue.onChange = v -> fromSliders();
        lightness.onChange = v -> fromSliders();
        setColor(presets[0], false);
        applyTokens();
    }

    private TextView caption(Context context, int res) {
        TextView t = new TextView(context);
        NovaType.apply(t, NovaType.Style.BODY_SMALL);
        t.setText(res);
        return t;
    }

    private LayoutParams sliderParams(int top) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT,
                Math.round(20 * getResources().getDisplayMetrics().density));
        lp.topMargin = top / 2;
        return lp;
    }

    public void applyTokens() {
        NovaType.apply(hex, NovaType.Style.LABEL);
        NovaType.apply(contrast, NovaType.Style.BODY_SMALL);
        hexButton.applyTokens();
        refreshInfo();
        swatches.invalidate();
        hue.invalidate();
        lightness.invalidate();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int value, boolean notify) {
        color = value | 0xFF000000;
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(color, hsl);
        hue.value = hsl[0] / 360f;
        lightness.value = hsl[2];
        swatches.selectFor(color);
        hue.invalidate();
        lightness.invalidate();
        refreshInfo();
        if (notify && listener != null) {
            listener.onColorChanged(color, effective());
        }
    }

    private void fromSliders() {
        int c = ColorUtils.HSLToColor(new float[]{hue.value * 360f, SATURATION, lightness.value});
        color = c | 0xFF000000;
        swatches.selectFor(color);
        lightness.invalidate();
        refreshInfo();
        if (listener != null) {
            listener.onColorChanged(color, effective());
        }
    }

    private int effective() {
        return NovaContrast.ensure(color, NovaTokens.get(getContext()).bg, NovaContrast.MIN_TEXT);
    }

    private void refreshInfo() {
        NovaTokens t = NovaTokens.get(getContext());
        hex.setText(String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF));
        hex.setTextColor(t.textPrimary);
        double ratio = NovaContrast.ratio(color, t.bg);
        if (ratio >= NovaContrast.MIN_TEXT) {
            contrast.setText(getContext().getString(R.string.nova_color_contrast_ok,
                    String.format(Locale.GERMANY, "%.1f", ratio)));
            contrast.setTextColor(NovaContrast.ensure(t.success, t.bg, NovaContrast.MIN_TEXT));
        } else {
            contrast.setText(getContext().getString(R.string.nova_color_contrast_adjusted,
                    String.format(Locale.ROOT, "#%06X", effective() & 0xFFFFFF)));
            contrast.setTextColor(NovaContrast.ensure(t.warning, t.bg, NovaContrast.MIN_TEXT));
        }
    }

    private void showHexDialog() {
        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setText(String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF));
        input.setSelectAllOnFocus(true);
        new AlertDialog.Builder(getContext())
                .setTitle(R.string.nova_color_custom)
                .setView(input)
                .setPositiveButton(R.string.nova_ok, (d, w) -> {
                    String text = input.getText().toString().trim();
                    if (!text.startsWith("#")) {
                        text = "#" + text;
                    }
                    try {
                        if (text.length() != 7) {
                            throw new IllegalArgumentException();
                        }
                        setColor(Color.parseColor(text), true);
                    } catch (IllegalArgumentException e) {
                        Toast.makeText(getContext(), R.string.nova_color_hex_invalid, Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(R.string.nova_cancel, null)
                .show();
    }

    // --- Swatch-Leiste: ein Fokusziel, ◀ ▶ wählen direkt (Live-Vorschau) ---

    private final class SwatchStrip extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int index;
        private Drawable ring;

        SwatchStrip(Context context) {
            super(context);
            setFocusable(true);
            setClickable(true);
            ringPaint.setStyle(Paint.Style.STROKE);
        }

        void selectFor(int c) {
            index = presets.length; // eigene Farbe
            for (int i = 0; i < presets.length; i++) {
                if ((presets[i] | 0xFF000000) == c) {
                    index = i;
                }
            }
            invalidate();
        }

        @Override
        protected void onMeasure(int w, int h) {
            float d = getResources().getDisplayMetrics().density;
            int size = Math.round(24 * d);
            int gap = Math.round(6 * d);
            int pad = Math.round(4 * d);
            int count = presets.length + 1;
            setMeasuredDimension(count * size + (count - 1) * gap + 2 * pad, size + 2 * pad);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            NovaTokens t = NovaTokens.get(getContext());
            float d = getResources().getDisplayMetrics().density;
            float size = 24 * d, gap = 6 * d, pad = 4 * d;
            for (int i = 0; i <= presets.length; i++) {
                float cx = pad + i * (size + gap) + size / 2;
                float cy = pad + size / 2;
                float r = size / 2 * (i == index ? 1f : 0.82f);
                if (i < presets.length) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(presets[i]);
                    canvas.drawCircle(cx, cy, r, paint);
                } else {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(index == presets.length ? color : t.surfaceElevated);
                    canvas.drawCircle(cx, cy, r, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2f, d));
                    paint.setColor(t.textSecondary);
                    canvas.drawLine(cx - r / 2, cy, cx + r / 2, cy, paint);
                    canvas.drawLine(cx, cy - r / 2, cx, cy + r / 2, paint);
                }
                if (i == index) {
                    ringPaint.setStrokeWidth(Math.max(2f, 1.5f * d));
                    ringPaint.setColor(isFocused() ? t.accent : t.textPrimary);
                    canvas.drawCircle(cx, cy, size / 2 + 2.5f * d, ringPaint);
                }
            }
        }

        @Override
        protected void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
            super.onFocusChanged(focused, direction, previouslyFocusedRect);
            invalidate();
        }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            int dir = NovaFocusManager.direction(keyCode);
            if (dir == View.FOCUS_LEFT || dir == View.FOCUS_RIGHT) {
                int next = index + (dir == View.FOCUS_RIGHT ? 1 : -1);
                if (next < 0) {
                    return false; // ◀ am Anfang: Fokus darf die Leiste verlassen
                }
                if (next > presets.length) {
                    return true; // Wand
                }
                index = next;
                if (index < presets.length) {
                    setColor(presets[index], true);
                } else {
                    invalidate(); // „eigene Farbe“: Regler darunter verwenden
                }
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }
    }

    // --- Regler: ◀ ▶ in kleinen Schritten, gedrückt halten beschleunigt ---

    private interface OnSliderChange {
        void onChange(float value);
    }

    private final class Slider extends View {
        private final boolean isHue;
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        float value;
        OnSliderChange onChange;

        Slider(Context context, boolean hue) {
            super(context);
            isHue = hue;
            setFocusable(true);
            setClickable(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            NovaTokens t = NovaTokens.get(getContext());
            float w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            float th = h * 0.45f;
            rect.set(0, (h - th) / 2, w, (h + th) / 2);
            int[] colors;
            if (isHue) {
                colors = new int[7];
                for (int i = 0; i < 7; i++) {
                    colors[i] = ColorUtils.HSLToColor(new float[]{i * 60f, SATURATION, 0.55f});
                }
            } else {
                float[] hsl = new float[3];
                ColorUtils.colorToHSL(color, hsl);
                colors = new int[]{ColorUtils.HSLToColor(new float[]{hsl[0], SATURATION, 0.1f}),
                        ColorUtils.HSLToColor(new float[]{hsl[0], SATURATION, 0.5f}),
                        ColorUtils.HSLToColor(new float[]{hsl[0], SATURATION, 0.92f})};
            }
            track.setShader(new LinearGradient(0, 0, w, 0, colors, null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, th / 2, th / 2, track);
            float x = Math.max(h / 2, Math.min(w - h / 2, value * w));
            thumb.setStyle(Paint.Style.FILL);
            thumb.setColor(0xFFFFFFFF);
            canvas.drawCircle(x, h / 2, h / 2 - 2 * d, thumb);
            if (isFocused()) {
                thumb.setStyle(Paint.Style.STROKE);
                thumb.setStrokeWidth(Math.max(2f, 1.5f * d));
                thumb.setColor(t.accent);
                canvas.drawCircle(x, h / 2, h / 2 - 0.5f * d, thumb);
            }
        }

        @Override
        protected void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
            super.onFocusChanged(focused, direction, previouslyFocusedRect);
            invalidate();
        }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            int dir = NovaFocusManager.direction(keyCode);
            if (dir == View.FOCUS_LEFT || dir == View.FOCUS_RIGHT) {
                float step = isHue ? 5f / 360f : 0.02f;
                if (event.getRepeatCount() > 6) {
                    step *= 4;
                }
                float next = Math.max(0f, Math.min(1f, value + (dir == View.FOCUS_RIGHT ? step : -step)));
                if (next == value) {
                    return dir == View.FOCUS_RIGHT; // rechts Wand, links darf Fokus gehen
                }
                value = next;
                invalidate();
                if (onChange != null) {
                    onChange.onChange(value);
                }
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }
    }
}
