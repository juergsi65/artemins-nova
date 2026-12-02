package com.limelight.nova;

import android.view.KeyEvent;
import android.view.View;

import java.util.HashMap;
import java.util.Map;

/**
 * NOVA PURE: Fokus-Regeln für alle Screens.
 * <ul>
 *   <li>merkt sich pro Screen/Reihe die zuletzt fokussierte Position (überlebt Activity-Wechsel),</li>
 *   <li>setzt den Startfokus nach dem Layout,</li>
 *   <li>baut „Wände“ (Fokus bleibt stehen statt zu springen),</li>
 *   <li>vereinheitlicht Fernbedienungs- und Gamepad-Tasten.</li>
 * </ul>
 */
public final class NovaFocusManager {
    private static final Map<String, Integer> POSITIONS = new HashMap<>();
    private static final Map<String, Long> ITEMS = new HashMap<>();

    private NovaFocusManager() {}

    public static void rememberPosition(String key, int position) {
        POSITIONS.put(key, position);
    }

    public static int recallPosition(String key, int fallback) {
        Integer value = POSITIONS.get(key);
        return value != null ? value : fallback;
    }

    /** Merkt sich eine stabile Item-ID (z. B. App-ID), damit Fokus auch nach Neusortierung stimmt. */
    public static void rememberItem(String key, long itemId) {
        ITEMS.put(key, itemId);
    }

    public static long recallItem(String key, long fallback) {
        Long value = ITEMS.get(key);
        return value != null ? value : fallback;
    }

    public static void forget(String keyPrefix) {
        java.util.Iterator<String> it = POSITIONS.keySet().iterator();
        while (it.hasNext()) {
            if (it.next().startsWith(keyPrefix)) it.remove();
        }
        it = ITEMS.keySet().iterator();
        while (it.hasNext()) {
            if (it.next().startsWith(keyPrefix)) it.remove();
        }
    }

    /** Startfokus nach dem nächsten Layout-Durchlauf setzen (Views sind dann gemessen). */
    public static void requestInitialFocus(final View target) {
        if (target == null) {
            return;
        }
        target.post(() -> {
            if (!target.requestFocus()) {
                target.getRootView().requestFocus();
            }
        });
    }

    /** Wand: in den angegebenen Richtungen bleibt der Fokus auf {@code view}. */
    public static void walls(View view, int... directions) {
        if (view.getId() == View.NO_ID) {
            view.setId(View.generateViewId());
        }
        int id = view.getId();
        for (int d : directions) {
            switch (d) {
                case View.FOCUS_LEFT: view.setNextFocusLeftId(id); break;
                case View.FOCUS_RIGHT: view.setNextFocusRightId(id); break;
                case View.FOCUS_UP: view.setNextFocusUpId(id); break;
                case View.FOCUS_DOWN: view.setNextFocusDownId(id); break;
                default: break;
            }
        }
    }

    /** Expliziter Übergang: von {@code from} in Richtung {@code direction} landet der Fokus auf {@code to}. */
    public static void link(View from, int direction, View to) {
        if (to.getId() == View.NO_ID) {
            to.setId(View.generateViewId());
        }
        switch (direction) {
            case View.FOCUS_LEFT: from.setNextFocusLeftId(to.getId()); break;
            case View.FOCUS_RIGHT: from.setNextFocusRightId(to.getId()); break;
            case View.FOCUS_UP: from.setNextFocusUpId(to.getId()); break;
            case View.FOCUS_DOWN: from.setNextFocusDownId(to.getId()); break;
            default: break;
        }
    }

    // --- Tasten: Fernbedienung und Gamepad ohne Marken-Glyphen (A/B/X/Y) ---

    public static boolean isConfirm(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER
                || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER || keyCode == KeyEvent.KEYCODE_BUTTON_A;
    }

    public static boolean isBack(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_BUTTON_B
                || keyCode == KeyEvent.KEYCODE_ESCAPE;
    }

    public static boolean isOptions(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_BUTTON_X || keyCode == KeyEvent.KEYCODE_MENU;
    }

    public static boolean isSearch(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_BUTTON_Y || keyCode == KeyEvent.KEYCODE_SEARCH;
    }

    public static int direction(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT: return View.FOCUS_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return View.FOCUS_RIGHT;
            case KeyEvent.KEYCODE_DPAD_UP: return View.FOCUS_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return View.FOCUS_DOWN;
            default: return 0;
        }
    }
}
