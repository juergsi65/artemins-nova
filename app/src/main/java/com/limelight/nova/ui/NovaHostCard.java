package com.limelight.nova.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.widget.ImageViewCompat;

import com.limelight.R;
import com.limelight.nova.NovaTokens;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: Host-Karte (Gaming-PC). Name, IP-Adresse (falls bekannt), Status in Klartext
 * (Online/Offline/Gekoppelt …) und Verbindungsqualität. Variante „PC hinzufügen“.
 */
public class NovaHostCard extends NovaFocusCard {
    public enum State { ONLINE_PAIRED, ONLINE_UNPAIRED, BUSY, OFFLINE, CHECKING }

    private final ImageView icon;
    private final TextView name;
    private final TextView address;
    private final NovaStatusBadge status;
    private final NovaStatusBadge quality;
    private State state = State.CHECKING;
    private boolean addCard;

    public NovaHostCard(Context context) {
        this(context, null);
    }

    public NovaHostCard(Context context, AttributeSet attrs) {
        super(context, attrs, NovaTokens.get(context).scaleTile);
        int p = getResources().getDimensionPixelSize(R.dimen.nova_space_6);
        int s2 = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        int s3 = getResources().getDimensionPixelSize(R.dimen.nova_space_3);

        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(p, p, p, p);
        content.addView(col, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        icon = new ImageView(context);
        icon.setImageResource(R.drawable.nova_ic_pc);
        col.addView(icon, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        name = new TextView(context);
        name.setMaxLines(2);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        nlp.topMargin = s3;
        col.addView(name, nlp);

        address = new TextView(context);
        address.setSingleLine(true);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        alp.topMargin = s2 / 2;
        col.addView(address, alp);

        LinearLayout spacer = new LinearLayout(context);
        col.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));

        status = new NovaStatusBadge(context);
        status.setFilled(false);
        status.setPadding(0, 0, 0, 0);
        col.addView(status, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        quality = new NovaStatusBadge(context);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        qlp.topMargin = s2;
        col.addView(quality, qlp);
        applyTokens();
    }

    @Override
    public void applyTokens() {
        super.applyTokens();
        NovaTokens t = NovaTokens.get(getContext());
        ImageViewCompat.setImageTintList(icon, android.content.res.ColorStateList.valueOf(addCard ? t.accent : t.textPrimary));
        NovaType.apply(name, NovaType.Style.H3);
        NovaType.apply(address, NovaType.Style.BODY_SMALL);
        address.setTextColor(t.textMuted);
    }

    /** Karte „PC hinzufügen“. */
    public void bindAdd() {
        addCard = true;
        icon.setImageResource(R.drawable.nova_ic_add);
        name.setText(R.string.nova_host_add);
        address.setText(R.string.nova_host_add_sub);
        address.setSingleLine(false);
        status.setVisibility(GONE);
        quality.setVisibility(GONE);
        setContentDescription(getContext().getString(R.string.nova_host_add));
        applyTokens();
    }

    /**
     * @param hostAddress IP oder Hostname; null/leer blendet die Zeile aus
     * @param qualityLevel null = keine Messung, Badge ausgeblendet
     */
    public void bind(CharSequence hostName, CharSequence hostAddress, State hostState,
                     NovaStatusBadge.Level qualityLevel, CharSequence qualityText) {
        addCard = false;
        state = hostState;
        icon.setImageResource(R.drawable.nova_ic_pc);
        name.setText(hostName);
        address.setText(hostAddress);
        address.setVisibility(hostAddress == null || hostAddress.length() == 0 ? GONE : VISIBLE);
        Context c = getContext();
        switch (hostState) {
            case ONLINE_PAIRED:
                status.setStatus(NovaStatusBadge.Level.GOOD,
                        c.getString(R.string.nova_host_online) + " · " + c.getString(R.string.nova_host_paired));
                break;
            case ONLINE_UNPAIRED:
                status.setStatus(NovaStatusBadge.Level.WARN,
                        c.getString(R.string.nova_host_online) + " · " + c.getString(R.string.nova_host_unpaired));
                break;
            case BUSY:
                status.setStatus(NovaStatusBadge.Level.ACCENT, c.getString(R.string.nova_host_busy));
                break;
            case OFFLINE:
                status.setStatus(NovaStatusBadge.Level.NEUTRAL, c.getString(R.string.nova_host_offline));
                break;
            default:
                status.setStatus(NovaStatusBadge.Level.NEUTRAL, c.getString(R.string.nova_host_checking));
        }
        status.setVisibility(VISIBLE);
        if (qualityLevel == null || hostState == State.OFFLINE) {
            quality.setVisibility(GONE);
        } else {
            quality.setStatus(qualityLevel, qualityText);
            quality.setVisibility(VISIBLE);
        }
        setContentDescription(hostName + ", " + status.getText());
        applyTokens();
    }

    public State getState() {
        return state;
    }

    @Override
    protected float dimFactor() {
        return state == State.OFFLINE && !addCard ? 0.75f : 1f;
    }

    @Override
    protected int surfaceColor(NovaTokens t, boolean focused) {
        if (addCard && !focused) {
            return t.bgSecondary;
        }
        return super.surfaceColor(t, focused);
    }
}
