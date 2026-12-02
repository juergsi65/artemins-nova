# Nova

Fork von [Artemis](https://github.com/ClassicOldSong/moonlight-android) (Moonlight für Android) mit Konsolen-Oberfläche für Google TV.

## Design-Einstellungen

Einstellungen → **Nova Design**

- **Layout**
  - *Horizon*: großes, weichgezeichnetes Spielbild, Titel, horizontale Spiele-Leiste
  - *Grid*: Kachelraster mit Akzent-Fokusrahmen und Zoom
  - *Klassisch*: unverändertes Artemis-Layout
- **Akzentfarbe**: 8 Presets

## Code

- `app/src/main/java/com/limelight/nova/` – Theme, Leiste, Adapter
- `app/src/main/res/layout/activity_app_view_nova.xml`, `nova_app_tile.xml`
- `app/src/main/res/values/nova_*.xml` – Farben, Texte
- Einbau in `AppView.java` (markiert mit `NOVA:`)

## Build

GitHub Actions (`.github/workflows/build.yml`) baut bei jedem Push auf `main` die signierte arm64-APK (Artefakt `nova-apk`).
Benötigte Secrets: `NOVA_KEYSTORE_B64`, `NOVA_KEYSTORE_PASSWORD`.
