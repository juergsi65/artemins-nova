package com.limelight.nova.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;

import androidx.core.graphics.ColorUtils;

import com.limelight.R;
import com.limelight.nova.NovaTokens;

/**
 * NOVA PURE: Minimal-HUD oben rechts im Stream: Latenz · FPS · Bitrate · Paketverlust.
 * Ampel mit Form (● ◆ ■), nicht fokussierbar, ohne Animation (Updates ~1 Hz).
 * Schwellen: Latenz &lt;20 / ≤40 / &gt;40 ms · FPS ≥95 % / ≥80 % / darunter · Verlust &lt;0,5 / ≤2 / &gt;2 %.
 */
public class NovaStreamHud extends LinearLayout {
    private final NovaStatusBadge latency;
    private final NovaStatusBadge fps;
    private final NovaStatusBadge bitrate;
    private final NovaStatusBadge loss;

    public NovaStreamHud(Context context) {
        this(context, null);
    }

    public NovaStreamHud(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setFocusable(false);
        int h = getResources().getDimensionPixelSize(R.dimen.nova_space_4);
        int v = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        setPadding(h, v, h, v);
        latency = add(context, true);
        fps = add(context, false);
        bitrate = add(context, false);
        loss = add(context, false);
        applyTokens();
    }

    private NovaStatusBadge add(Context context, boolean first) {
        NovaStatusBadge badge = new NovaStatusBadge(context);
        badge.setFilled(false);
        badge.setPadding(0, 0, 0, 0);
        badge.setFontFeatureSettings("tnum");
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(first ? 0 : getResources().getDimensionPixelSize(R.dimen.nova_space_4));
        addView(badge, lp);
        return badge;
    }

    public void applyTokens() {
        NovaTokens t = NovaTokens.get(getContext());
        setBackground(t.fill(ColorUtils.setAlphaComponent(t.dark ? t.bg : 0xFF04070C, 0xD9), t.radiusPill));
    }

    /**
     * @param latencyMs  Netzwerk-RTT bzw. Gesamtlatenz; &lt;0 = unbekannt
     * @param fpsNow     aktuelle Bildrate
     * @param fpsTarget  Ziel-Bildrate des Profils
     * @param mbps       Bitrate in Mbit/s
     * @param lossPct    Paketverlust in Prozent
     */
    public void update(int latencyMs, float fpsNow, int fpsTarget, float mbps, float lossPct) {
        Context c = getContext();
        latency.setStatus(latencyMs < 0 ? NovaStatusBadge.Level.NEUTRAL
                        : latencyMs < 20 ? NovaStatusBadge.Level.GOOD
                        : latencyMs <= 40 ? NovaStatusBadge.Level.WARN : NovaStatusBadge.Level.BAD,
                latencyMs < 0 ? "– ms" : c.getString(R.string.nova_hud_latency, latencyMs));
        float ratio = fpsTarget > 0 ? fpsNow / fpsTarget : 1f;
        fps.setStatus(ratio >= 0.95f ? NovaStatusBadge.Level.GOOD
                        : ratio >= 0.8f ? NovaStatusBadge.Level.WARN : NovaStatusBadge.Level.BAD,
                c.getString(R.string.nova_hud_fps, Math.round(fpsNow)));
        bitrate.setStatus(NovaStatusBadge.Level.NEUTRAL, c.getString(R.string.nova_hud_bitrate, mbps));
        loss.setStatus(lossPct < 0.5f ? NovaStatusBadge.Level.GOOD
                        : lossPct <= 2f ? NovaStatusBadge.Level.WARN : NovaStatusBadge.Level.BAD,
                c.getString(R.string.nova_hud_loss, lossPct));
    }
}
