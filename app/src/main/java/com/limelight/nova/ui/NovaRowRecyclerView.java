package com.limelight.nova.ui;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

/**
 * NOVA PURE: horizontale Reihe mit Konsolen-Fokusverhalten.
 * <ul>
 *   <li>◀ ▶ bleiben in der Reihe, an den Enden ist eine Wand (kein Sprung in andere Reihen),</li>
 *   <li>beim Betreten von oben/unten landet der Fokus auf der zuletzt gewählten Position,</li>
 *   <li>das fokussierte Element wird an eine feste Startlinie gescrollt.</li>
 * </ul>
 */
public class NovaRowRecyclerView extends RecyclerView {
    private int lastFocused;
    private OnPositionFocusedListener focusListener;

    public interface OnPositionFocusedListener {
        void onPositionFocused(int position);
    }

    public NovaRowRecyclerView(@NonNull Context context) {
        this(context, null);
    }

    public NovaRowRecyclerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setLayoutManager(new KeylineLayoutManager(context, LinearLayoutManager.HORIZONTAL));
        setClipChildren(false);
        setClipToPadding(false);
        setItemAnimator(null);
        setHasFixedSize(true);
        setFocusable(false);
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        setOverScrollMode(OVER_SCROLL_NEVER);
    }

    /** Vertikale Variante (z. B. Einstellungs-Listen) mit denselben Regeln. */
    public void setVertical() {
        setLayoutManager(new KeylineLayoutManager(getContext(), LinearLayoutManager.VERTICAL));
    }

    public void setOnPositionFocusedListener(OnPositionFocusedListener l) {
        focusListener = l;
    }

    public int getLastFocusedPosition() {
        return lastFocused;
    }

    /** Fokusposition setzen (z. B. aus NovaFocusManager wiederhergestellt), ohne Fokus anzufordern. */
    public void setLastFocusedPosition(int position) {
        lastFocused = Math.max(0, position);
        scrollToPosition(lastFocused);
    }

    /** Fokus auf die gemerkte Position setzen; scrollt bei Bedarf dorthin. */
    public void focusRemembered() {
        View v = getLayoutManager() != null ? getLayoutManager().findViewByPosition(lastFocused) : null;
        if (v != null) {
            v.requestFocus();
            return;
        }
        scrollToPosition(lastFocused);
        post(() -> {
            View later = getLayoutManager() != null ? getLayoutManager().findViewByPosition(lastFocused) : null;
            if (later != null) {
                later.requestFocus();
            }
        });
    }

    @Override
    public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);
        int position = getChildAdapterPosition(child);
        if (position != NO_POSITION) {
            lastFocused = position;
            if (focusListener != null) {
                focusListener.onPositionFocused(position);
            }
        }
    }

    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        if (!hasFocus() && getLayoutManager() != null) {
            View target = getLayoutManager().findViewByPosition(lastFocused);
            if (target == null && getChildCount() > 0) {
                target = getChildAt(0);
            }
            if (target != null) {
                target.addFocusables(views, direction, focusableMode);
                return;
            }
        }
        super.addFocusables(views, direction, focusableMode);
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        View target = getLayoutManager() != null ? getLayoutManager().findViewByPosition(lastFocused) : null;
        if (target != null && target.requestFocus(direction, previouslyFocusedRect)) {
            return true;
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    /** LayoutManager mit Wänden an den Enden und fester Scroll-Startlinie. */
    public static class KeylineLayoutManager extends LinearLayoutManager {
        public KeylineLayoutManager(Context context, int orientation) {
            super(context, orientation, false);
        }

        @Override
        public View onInterceptFocusSearch(@NonNull View focused, int direction) {
            int position = getPosition(focused);
            boolean horizontal = getOrientation() == HORIZONTAL;
            int back = horizontal ? View.FOCUS_LEFT : View.FOCUS_UP;
            int forward = horizontal ? View.FOCUS_RIGHT : View.FOCUS_DOWN;
            if (direction == back && position == 0) {
                return horizontal ? focused : null;
            }
            if (direction == forward && position == getItemCount() - 1) {
                return horizontal ? focused : null;
            }
            if (direction == forward || direction == back) {
                int target = position + (direction == forward ? 1 : -1);
                View next = findViewByPosition(target);
                if (next == null) {
                    // Ziel noch nicht gelayoutet: hinscrollen, Fokus bleibt bis dahin stehen
                    scrollToPosition(target);
                    return focused;
                }
                return next;
            }
            return super.onInterceptFocusSearch(focused, direction);
        }

        @Override
        public boolean requestChildRectangleOnScreen(@NonNull RecyclerView parent, @NonNull View child,
                                                     @NonNull Rect rect, boolean immediate, boolean focusedChildVisible) {
            boolean horizontal = getOrientation() == HORIZONTAL;
            int delta = horizontal
                    ? child.getLeft() - parent.getPaddingLeft()
                    : child.getTop() - parent.getPaddingTop() - parent.getHeight() / 3;
            if (!horizontal && child.getTop() >= parent.getPaddingTop() && child.getBottom() <= parent.getHeight() * 2 / 3) {
                return false;
            }
            if (delta == 0) {
                return false;
            }
            if (immediate) {
                if (horizontal) parent.scrollBy(delta, 0); else parent.scrollBy(0, delta);
            } else {
                if (horizontal) parent.smoothScrollBy(delta, 0); else parent.smoothScrollBy(0, delta);
            }
            return true;
        }
    }
}
