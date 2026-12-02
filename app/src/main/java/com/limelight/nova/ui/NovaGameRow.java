package com.limelight.nova.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.limelight.R;
import com.limelight.nova.NovaFocusManager;
import com.limelight.nova.NovaType;

/**
 * NOVA PURE: Spielreihe („Zuletzt gespielt“, „Alle Spiele“ …) = Überschrift + horizontale Reihe.
 * Die Fokusposition je Reihe wird unter {@code focusKey} gemerkt und beim Zurückkehren wiederhergestellt.
 */
public class NovaGameRow extends LinearLayout {
    private final TextView title;
    private final NovaRowRecyclerView row;
    private String focusKey;

    public NovaGameRow(Context context) {
        this(context, null);
    }

    public NovaGameRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        int margin = getResources().getDimensionPixelSize(R.dimen.nova_content_margin);
        int s3 = getResources().getDimensionPixelSize(R.dimen.nova_space_3);
        int s4 = getResources().getDimensionPixelSize(R.dimen.nova_space_4);

        title = new TextView(context);
        NovaType.apply(title, NovaType.Style.H3);
        title.setPadding(margin, 0, margin, 0);
        addView(title, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        row = new NovaRowRecyclerView(context);
        // Luft für Scale 1.08 + Glow, damit der Fokus nie abgeschnitten wird
        row.setPadding(margin, s4, margin, s4);
        LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        rlp.topMargin = s3 - s4 / 2;
        addView(row, rlp);
        row.setOnPositionFocusedListener(position -> {
            if (focusKey != null) {
                NovaFocusManager.rememberPosition(focusKey, position);
            }
        });
    }

    public void setTitle(CharSequence text) {
        title.setText(text);
        title.setVisibility(text == null || text.length() == 0 ? GONE : VISIBLE);
    }

    public void setAdapter(RecyclerView.Adapter<?> adapter) {
        row.setAdapter(adapter);
    }

    public NovaRowRecyclerView getRow() {
        return row;
    }

    /** Schlüssel für die gemerkte Position, z. B. "home.recent". Stellt sie sofort wieder her. */
    public void setFocusKey(String key) {
        focusKey = key;
        row.setLastFocusedPosition(NovaFocusManager.recallPosition(key, 0));
    }

    public void focusRemembered() {
        row.focusRemembered();
    }
}
