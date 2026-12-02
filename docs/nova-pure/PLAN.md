# NOVA PURE – Phase 1: Analyse & Umsetzungsplan

Stand: 02.12.2026 · Basis: `juergsi65/artemins-nova` @ `7c5f78b`

## 1. Ist-Zustand

### Architektur (Artemis/Moonlight-Fork, Java, Android Views)
| Bereich | Datei(en) | Rolle | Für NOVA PURE |
|---|---|---|---|
| Host-Liste | `PcView.java` (933 Z.), `grid/PcGridAdapter.java`, `activity_pc_view.xml`, `pc_grid_item.xml` | Discovery, Pairing (PIN), WoL, Kontextmenü, Hinzufügen | Darstellung ersetzen, Logik unverändert |
| Host-Daten | `computers/ComputerManagerService.java`, `nvstream/http/ComputerDetails.java` | Polling, `state`, `pairState`, `activeAddress`, `macAddress`, `runningGameId` | Quelle für Host-Karten |
| Spieleliste | `AppView.java` (987 Z.), `grid/AppGridAdapter.java`, `activity_app_view(_nova).xml` | App-Liste vom Host, Box-Art-Cache, versteckte Apps, Kontextmenü | Darstellung ersetzen, Adapter-Logik weiter nutzen |
| Bisheriges NOVA | `nova/NovaTheme.java`, `NovaRowAdapter.java`, `NovaRowView.java`, `nova_app_tile.xml`, `nova_*.xml` | Horizon/Grid/Klassisch, 8 Akzente, Fokus 1.12 | wird durch NOVA PURE abgelöst |
| Stream | `Game.java` (4363 Z.), `binding/**`, `nvstream/**` | Verbindung, Decoder, Input | **nicht anfassen** außer UI-Hooks |
| Verbindungsstufen | `Game.stageStarting/stageComplete/connectionStarted`, `utils/SpinnerDialog` | heute Spinner-Dialog | Hook für Screen 4 |
| Stream-Statistik | `Game.onPerfUpdate(String)`, `performanceOverlayLite/Big`, `MoonBridge.getEstimatedRttInfo()` | HUD als Fließtext | strukturierte Werte nötig für Screen 5 |
| In-Stream-Menü | `GameMenu.java` (AlertDialog-Listen) | Trennen, Beenden, Tasten, HUD, Maus … | Quick-Menü neu, Untermenüs weiter nutzen |
| Menü-Trigger | `ControllerHandler` ~Z. 2500: Start lang drücken + `enableBackMenu` | einzige Gamepad-Combo | konfigurierbar machen, nicht ersetzen |
| Einstellungen | `preferences/StreamSettings.java` (PreferenceFragmentCompat), `res/xml/preferences.xml`, `PreferenceConfiguration.java` | Auflösung, FPS, Bitrate, Codec, Eingabe … | Design-Kategorie neu, Rest weiterverwenden |
| Profile | `profiles/ProfilesManager.java`, `ProfilesActivity`, `EditProfileActivity` | überlagernde Settings-Profile | Grundlage für Stream-Profile |

### Rahmendaten
- minSdk 21, compileSdk 36, targetSdk 34 · RecyclerView 1.4, Material 1.13, **kein Leanback**
- Build: GitHub Actions `build.yml` → `assembleNonRoot_gameRelease`, arm64-APK
- Strings: `values/` (EN) + `values-de/` (nur 268 von 669 übersetzt); NOVA-Strings bisher nur in `values/`

### Konflikte mit dem NOVA-PURE-Pflichtenheft
1. **Echtzeit-Blur**: `AppView.java:847` nutzt `RenderEffect.createBlurEffect` für das Hero-Bild → verboten, wird ersetzt.
2. **Fehlende Spieldaten**: Apollo/Sunshine liefern pro App nur Name, ID, HDR-Flag und ein Hochformat-Cover. **Kein Genre, keine Beschreibung, kein 16:9-Key-Art, kein „Zuletzt gespielt“.**
3. **Akzent-Default** bisher `#2D7BFF`, Fokus 1.12 → neu Cyan `#42DDF4`, Kachel 1.08 / Button 1.05.
4. **Gamepad-Combo**: Start-lang-Drücken ist mit Maus-Emulation doppelt belegt.

## 2. Zielarchitektur

```
com.limelight.nova
├── NovaPrefs            Persistenz aller Design-Optionen (SharedPreferences, Migration alter Keys)
├── NovaTokens           liest res/values/nova_tokens.xml + Laufzeit-Akzent/Radius/Kachelgröße
├── NovaContrast         WCAG-Kontrast, automatische Akzent-Korrektur
├── NovaFocusManager     Fokus-Graph je Screen, Startfokus, Wiederherstellung, Wände
├── NovaSessionStore     lokal: zuletzt gespielt, Dauer, Ø-Latenz, Verlust je App/Host
├── NovaArtwork          Cover laden/cachen, Palette-Farbe, 16:9-Hero-Komposition (einmalig, ohne Blur)
├── NovaStreamProfiles   3 Profile → Auflösung/FPS/Bitrate/Codec-Overrides für den nächsten Start
├── ui/   NovaTopBar, NovaGameTile, NovaGameHero, NovaGameRow, NovaHostCard,
│         NovaPrimaryButton, NovaSecondaryButton, NovaStatusBadge, NovaStreamProfile,
│         NovaStreamHud, NovaQuickMenu, NovaSettingsRow, NovaToggle, NovaColorPicker,
│         NovaControllerHints
├── home/ NovaHomeActivity-Logik als Fragmente: HybridLayout, HorizonLayout, GridLayout
├── host/ NovaHostFragment (Darstellung für PcView)
├── detail/ NovaGameDetailActivity
├── connect/ NovaConnectView (in Game.java eingebunden statt SpinnerDialog)
├── stream/ NovaStreamOverlay (HUD + Quick-Menü über dem SurfaceView)
└── settings/ NovaSettingsActivity (Kategorien links, Rows rechts, Live-Vorschau)
```

Prinzip: **Bestehende Activities bleiben Einstiegspunkte** (`PcView`, `AppView`, `Game`). Sie bekommen eine NOVA-Darstellung; Pairing, Polling, Box-Art-Cache, App-Start und Kontextmenüs laufen weiter über den vorhandenen Code.

## 3. Dateien

### Neu
| Datei | Zweck |
|---|---|
| `res/values/nova_tokens.xml` | Farben, Dimens (dp = px/2), Radien, Dauern, Alpha |
| `res/values/nova_attrs.xml`, `res/values/nova_themes.xml` | `Theme.Nova.Pure` + Hell-Variante, Layout-Attrs |
| `res/font/inter_*.ttf`, `space_grotesk_*.ttf` + `nova_fonts.xml` | statische Schnitte (OFL-Lizenz beilegen) |
| `res/drawable/nova_*.xml` | Shape-Drawables: Karte, Buttons, Pill-Badge, Toggle-Track, Segment, Fokus-Ring |
| `res/drawable-nodpi/nova_glow_*.9.png` | vorgerenderter Fokus-Glow, weiß, per Tint eingefärbt |
| `res/drawable/nova_ic_*.xml` | Vektor-Icons, neutrale A/B/X/Y-Glyphen, Ampel-Formen |
| `res/animator/nova_focus_tile.xml`, `nova_focus_button.xml` | StateListAnimator (scale/translationZ) |
| `res/layout/nova_*.xml` | ca. 25 Layouts: 6 Screens × Varianten + Komponenten |
| `res/values/nova_strings.xml` + `res/values-de/nova_strings.xml` | alle Texte, DE vollständig |
| `java/com/limelight/nova/**` | siehe Zielarchitektur (≈ 35 Klassen) |

### Geändert (minimal, markiert mit `// NOVA PURE:`)
| Datei | Änderung |
|---|---|
| `AndroidManifest.xml` | `NovaGameDetailActivity`, `NovaSettingsActivity`, Theme der NOVA-Activities |
| `PcView.java` | Layout-Weiche auf `NovaHostFragment`; Klick/Long-Press/Menü auf bestehende Methoden |
| `AppView.java` | Weiche auf NOVA-Home; Blur raus; Fokus-Wiederherstellung bei `onResume` |
| `Game.java` | SpinnerDialog → `NovaConnectView`; `onPerfUpdate` zusätzlich strukturiert; Overlay statt Dialog-Menü; Session-Ende → `NovaSessionStore` |
| `GameMenu.java` | bleibt für Untermenüs; Einstieg über `NovaQuickMenu` |
| `binding/input/ControllerHandler.java` | Menü-Combo konfigurierbar (Standard bleibt Start lang) |
| `binding/video/MediaCodecDecoderRenderer.java` | Statistikwerte zusätzlich als Struktur (FPS, Bitrate, Verlust, RTT) bereitstellen |
| `preferences/PreferenceConfiguration.java` | Einmal-Override aus `NovaStreamProfiles` beim Start |
| `res/xml/preferences.xml` | alte `nova_*`-Einträge entfernen, Link auf NOVA-Einstellungen |
| `nova/NovaTheme.java`, `NovaRowAdapter.java`, `NovaRowView.java`, `nova_app_tile.xml`, `activity_app_view_nova.xml` | abgelöst, nach Phase 3 gelöscht |
| `NOVA.md` | Doku aktualisieren |

### Nicht angefasst
`nvstream/**` (außer Lesezugriff), Pairing (`PairingManager`), `ComputerManagerService`-Logik, Decoder, Audio, USB-Treiber, Tastatur-/Maus-Binding.

## 4. Navigationsgraph (Kurzform, Details pro Phase)
| Screen | Startfokus | Regeln |
|---|---|---|
| Host | zuletzt genutzter Online-PC, sonst erster, sonst „PC hinzufügen“ | ◀▶ in Kartenreihe, ▲ Topbar, Wände an den Rändern |
| Home Hybrid | Hero „Spiel starten“ beim ersten Öffnen, danach letzter Fokus | ▼▲ zwischen Hero/Reihen, Spalte je Reihe gemerkt, ◀▶ nur in der Reihe |
| Home Horizon | fokussiertes Cover der Leiste | ◀▶ Leiste, ▼ Hero-Buttons, ▲ zurück auf letztes Cover |
| Home Grid | erste Kachel | Raster: Nachbar nach Mittelpunkt-Abstand, nie in andere Sektion springen ohne ▼ |
| Detail | „Spiel starten“ | ▼ Profile ◀▶, A wählt Profil und Fokus zurück auf Start |
| Verbinden | „Abbrechen“; bei Fehler „Erneut versuchen“ | einziges Ziel bzw. Fehler-Buttons |
| Overlay | „Stream fortsetzen“ | ▲▼ Liste, ▶ Untermenü, B / Combo schließt |
| Einstellungen | aktive Kategorie | ▶ in Rows, ◀ aus erster Spalte zurück zu Kategorien, ◀▶ ändern Werte |

`NovaFocusManager` speichert pro Screen `(Reihe, Position, Item-ID)` in `onSaveInstanceState`/statisch und stellt ihn nach Rückkehr wieder her; RecyclerViews nutzen `LinearLayoutManager` mit `onRequestChildFocus`-Override für zentriertes Scrollen und `onInterceptFocusSearch` für Wände.

## 5. Phasen & Abnahme je Phase
| Phase | Inhalt | Ergebnis prüfbar durch |
|---|---|---|
| 2 | Tokens, Theme, Fonts, Drawables, 15 Komponenten, FocusManager, Prefs-Migration | CI-Build grün, Komponenten-Demo-Activity (Debug) |
| 3 | Home Hybrid/Horizon/Grid, Hero-Crossfade, Reihen | APK auf Chromecast: alle 3 Modi mit D-Pad |
| 4 | Host-Auswahl, Spiel-Detail, Stream-Profile | Koppeln, WoL, Hinzufügen, Start mit Profil |
| 5 | Verbindungsaufbau, Fehler/Retry, Overlay, HUD, Beenden-Abfrage | echter Stream inkl. Öffnen/Schließen Overlay |
| 6 | Einstellungen, Live-Vorschau, Persistenz | Neustart behält alle Optionen |
| 7 | Fokus-Durchlauf aller Screens, Gamepad-Mapping | Checkliste je Screen |
| 8 | Overdraw, Speicher (Cover-Cache), 1080p/4K-Ausgabe | GPU-Profil, `dumpsys gfxinfo` |

Nach jeder Phase: Branch `nova-pure/phase-N`, CI baut die APK, Testprotokoll in `docs/nova-pure/`.

## 6. Grenzen, die ehrlich bleiben müssen
- **Kompilieren** läuft über GitHub Actions; ein lokales Android-SDK gibt es in meiner Umgebung nicht.
- **D-Pad-/Gamepad-Test, 4K-Lesbarkeit, Flüssigkeit** (Abnahme 6, 7, 10, 12) kann nur auf deinem Google TV geprüft werden. Ich liefere je Phase eine Prüfliste.
- **Genre/Beschreibung** gibt es über Apollo/Sunshine nicht. Ohne externe Datenquelle werden diese Felder ausgeblendet statt mit Platzhaltern gefüllt.
- **„Zuletzt gespielt“/„Letzte Sitzung“** entstehen erst ab NOVA PURE lokal (`NovaSessionStore`); vorher gespielte Titel haben keinen Verlauf.

## 7. Entscheidungen (02.12.2026)
- Auslieferung: ein Branch + Pull Request pro Phase, CI baut die APK je PR; `main` bleibt stabil.
- Spieldaten: fehlende Felder (Genre, Beschreibung) werden ausgeblendet. Das Hero-Bild wird aus dem vorhandenen Cover komponiert (großes Cover + daraus abgeleitete Grundfarbe), einmal pro Spiel berechnet und gecacht, ohne Blur. Keine externe Metadaten-Quelle.
- Einstellungen: Kategorie „Design“ komplett nativ mit Live-Vorschau; die übrigen Kategorien verwenden die bestehenden Artemis-Einstellungen im NOVA-Look und D-Pad-tauglich.
- Artemis-Layout „Klassisch“ bleibt als versteckter Fallback unter „Über NOVA → Entwickleroptionen“.
