package com.limelight.nova;

import android.content.Context;
import android.util.AttributeSet;
import android.view.ContextMenu;
import android.view.View;
import android.widget.AdapterView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

/**
 * NOVA: horizontale Spiele-Leiste. Liefert wie ein AbsListView eine
 * AdapterContextMenuInfo, damit das bestehende Kontextmenü von AppView
 * unverändert weiterfunktioniert.
 */
public class NovaRowView extends RecyclerView {
    private AdapterView.AdapterContextMenuInfo contextMenuInfo;

    public NovaRowView(Context context) {
        super(context);
    }

    public NovaRowView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public NovaRowView(Context context, @Nullable AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    private boolean prepareContextMenuInfo(View originalView) {
        View item = findContainingItemView(originalView);
        if (item == null) {
            return false;
        }
        int position = getChildAdapterPosition(item);
        if (position == NO_POSITION) {
            return false;
        }
        Adapter<?> adapter = getAdapter();
        long id = adapter != null ? adapter.getItemId(position) : NO_ID;
        contextMenuInfo = new AdapterView.AdapterContextMenuInfo(item, position, id);
        return true;
    }

    @Override
    public boolean showContextMenuForChild(View originalView) {
        return prepareContextMenuInfo(originalView) && super.showContextMenuForChild(originalView);
    }

    @Override
    public boolean showContextMenuForChild(View originalView, float x, float y) {
        return prepareContextMenuInfo(originalView) && super.showContextMenuForChild(originalView, x, y);
    }

    @Override
    protected ContextMenu.ContextMenuInfo getContextMenuInfo() {
        return contextMenuInfo;
    }
}
