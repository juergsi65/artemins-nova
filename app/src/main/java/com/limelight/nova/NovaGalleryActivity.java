package com.limelight.nova;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.limelight.R;
import com.limelight.nova.ui.NovaColorPicker;
import com.limelight.nova.ui.NovaControllerHints;
import com.limelight.nova.ui.NovaGameHero;
import com.limelight.nova.ui.NovaGameRow;
import com.limelight.nova.ui.NovaGameTile;
import com.limelight.nova.ui.NovaHostCard;
import com.limelight.nova.ui.NovaQuickMenu;
import com.limelight.nova.ui.NovaSecondaryButton;
import com.limelight.nova.ui.NovaSettingsRow;
import com.limelight.nova.ui.NovaStatusBadge;
import com.limelight.nova.ui.NovaStreamHud;
import com.limelight.nova.ui.NovaStreamProfile;
import com.limelight.nova.ui.NovaTopBar;

/**
 * NOVA PURE (Phase 2): Komponenten-Galerie zum Prüfen von Fokus, Tokens und Lesbarkeit am TV.
 * Start: adb shell am start -n &lt;applicationId&gt;/com.limelight.nova.NovaGalleryActivity
 * Ohne echte Spieldaten – Kacheln zeigen bewusst den Titel-Fallback.
 */
public class NovaGalleryActivity extends AppCompatActivity {
    private NovaQuickMenu menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        NovaTokens t = NovaTokens.get(this);
        int margin = getResources().getDimensionPixelSize(R.dimen.nova_content_margin);
        int s6 = getResources().getDimensionPixelSize(R.dimen.nova_space_6);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(t.bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setClipChildren(false);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setClipChildren(false);
        col.setClipToPadding(false);
        col.setPadding(0, s6, 0, margin);
        scroll.addView(col, new ViewGroup.LayoutParams(-1, -2));

        NovaTopBar top = new NovaTopBar(this);
        top.setPadding(margin, 0, margin, 0);
        top.setConnection(NovaStatusBadge.Level.GOOD, "Arbeitszimmer-PC · 4 ms");
        col.addView(top, new LinearLayout.LayoutParams(-1, -2));

        NovaGameHero hero = new NovaGameHero(this);
        hero.show("demo", "Komponenten-Galerie", "NOVA PURE · Phase 2", "Alle Bausteine mit echten Tokens", null, null);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.55f));
        col.addView(hero, hlp);

        NovaGameRow row = new NovaGameRow(this);
        row.setTitle("Spielkacheln (Titel-Fallback ohne Cover)");
        row.setFocusKey("gallery.tiles");
        row.setAdapter(new TileAdapter());
        col.addView(row, new LinearLayout.LayoutParams(-1, -2));

        col.addView(section("Host-Karten"));
        LinearLayout hosts = hRow(margin);
        float d = getResources().getDisplayMetrics().density;
        NovaHostCard h1 = new NovaHostCard(this);
        h1.bind("Arbeitszimmer-PC", "192.168.1.20", NovaHostCard.State.ONLINE_PAIRED, NovaStatusBadge.Level.GOOD, "Ausgezeichnet · 4 ms");
        NovaHostCard h2 = new NovaHostCard(this);
        h2.bind("Wohnzimmer-HTPC", "192.168.1.31", NovaHostCard.State.ONLINE_UNPAIRED, NovaStatusBadge.Level.WARN, "Gut · 28 ms");
        NovaHostCard h3 = new NovaHostCard(this);
        h3.bind("Laptop", null, NovaHostCard.State.OFFLINE, null, null);
        NovaHostCard add = new NovaHostCard(this);
        add.bindAdd();
        for (NovaHostCard c : new NovaHostCard[]{h1, h2, h3, add}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(180 * d), Math.round(200 * d));
            lp.setMarginEnd(s6);
            hosts.addView(c, lp);
        }
        col.addView(hosts);

        col.addView(section("Stream-Profile"));
        LinearLayout profiles = hRow(margin);
        String[][] p = {{"4K Qualität", "3840×2160 · 60 fps", "80 Mbit/s"},
                {"1080p Flüssig", "1920×1080 · 120 fps", "40 Mbit/s"},
                {"Schlechte Verbindung", "1280×720 · 60 fps", "10 Mbit/s"}};
        final NovaStreamProfile[] cards = new NovaStreamProfile[3];
        for (int i = 0; i < 3; i++) {
            NovaStreamProfile sp = new NovaStreamProfile(this);
            sp.bind(p[i][0], p[i][1], p[i][2]);
            sp.setChecked(i == 1);
            final int idx = i;
            sp.setOnClickListener(v -> {
                for (int j = 0; j < 3; j++) cards[j].setChecked(j == idx);
            });
            cards[i] = sp;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(180 * d), -2);
            lp.setMarginEnd(s6);
            profiles.addView(sp, lp);
        }
        col.addView(profiles);

        col.addView(section("HUD und Quick-Menü"));
        LinearLayout hudRow = hRow(margin);
        NovaStreamHud hud = new NovaStreamHud(this);
        hud.update(12, 59.4f, 60, 38.4f, 0.8f);
        hudRow.addView(hud);
        NovaSecondaryButton openMenu = new NovaSecondaryButton(this);
        openMenu.setText("Quick-Menü öffnen");
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-2, -2);
        olp.setMarginStart(s6);
        hudRow.addView(openMenu, olp);
        col.addView(hudRow);

        col.addView(section("Einstellungszeilen"));
        LinearLayout settings = new LinearLayout(this);
        settings.setOrientation(LinearLayout.VERTICAL);
        settings.setPadding(margin, 0, margin, 0);
        settings.setClipChildren(false);
        NovaSettingsRow layout = new NovaSettingsRow(this);
        layout.setLabel("Layout");
        layout.setOptions(new CharSequence[]{"Hybrid", "Horizon", "Grid"}, 0, null);
        NovaSettingsRow clock = new NovaSettingsRow(this);
        clock.setLabel("Uhr in der Topbar");
        clock.setToggle(true, null);
        int gap = getResources().getDimensionPixelSize(R.dimen.nova_space_2);
        settings.addView(layout, rowParams(gap));
        settings.addView(clock, rowParams(gap));
        col.addView(settings);

        col.addView(section("Farbwähler"));
        NovaColorPicker picker = new NovaColorPicker(this);
        picker.setPadding(margin, 0, margin, 0);
        picker.setColor(NovaPrefs.accent(this), false);
        picker.setListener((chosen, effective) -> NovaPrefs.putAccent(this, chosen));
        col.addView(picker, new LinearLayout.LayoutParams(Math.round(560 * d), -2));

        NovaControllerHints hints = new NovaControllerHints(this);
        hints.setPadding(margin, s6, margin, 0);
        col.addView(hints);

        menu = new NovaQuickMenu(this);
        menu.setHeader("Galerie", "Quick-Menü-Vorschau");
        menu.addItem(1, "Stream fortsetzen", null, false);
        menu.addItem(2, "Streaming-Profil wechseln", "1080p Flüssig", false);
        menu.addItem(3, "Statistiken", "An", false);
        menu.addItem(4, "Verbindung neu aufbauen", null, false);
        menu.addItem(5, "Spiel beenden", null, true);
        menu.setListener(new NovaQuickMenu.Listener() {
            @Override public void onItemSelected(int id) { menu.close(); }
            @Override public void onClosed() { }
        });
        root.addView(menu, new FrameLayout.LayoutParams(Math.round(300 * d), -1));
        openMenu.setOnClickListener(v -> menu.open());

        setContentView(root);
        NovaFocusManager.requestInitialFocus(hero.getPrimaryButton());
    }

    private TextView section(String title) {
        TextView v = new TextView(this);
        NovaType.apply(v, NovaType.Style.H3);
        int margin = getResources().getDimensionPixelSize(R.dimen.nova_content_margin);
        int s6 = getResources().getDimensionPixelSize(R.dimen.nova_space_6);
        v.setPadding(margin, s6 + s6, margin, s6 / 2);
        v.setText(title);
        return v;
    }

    private LinearLayout hRow(int margin) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setClipChildren(false);
        r.setClipToPadding(false);
        int s4 = getResources().getDimensionPixelSize(R.dimen.nova_space_4);
        r.setPadding(margin, s4, margin, s4);
        return r;
    }

    private LinearLayout.LayoutParams rowParams(int gap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = gap;
        return lp;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (menu != null && menu.isOpen() && menu.dispatchKeyEvent(event)) {
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private final class TileAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final String[] names = {"Spiel A", "Spiel B", "Spiel C", "Spiel D", "Spiel E",
                "Spiel F", "Spiel G", "Spiel H", "Spiel I", "Spiel J", "Spiel K", "Spiel L"};

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            NovaGameTile tile = new NovaGameTile(parent.getContext());
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(NovaGameTile.widthPx(parent.getContext()),
                    NovaGameTile.heightPx(parent.getContext()));
            lp.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.nova_space_6));
            tile.setLayoutParams(lp);
            return new RecyclerView.ViewHolder(tile) { };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            NovaGameTile tile = (NovaGameTile) holder.itemView;
            tile.bind(names[position], null);
            tile.setBadge(position == 0 ? NovaStatusBadge.Level.ACCENT : null, position == 0 ? "Läuft" : null);
        }

        @Override
        public int getItemCount() {
            return names.length;
        }
    }
}
