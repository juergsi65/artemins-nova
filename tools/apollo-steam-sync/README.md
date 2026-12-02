# Nova Steam Sync

Trägt alle installierten Steam-Spiele mit Cover automatisch in **Apollo** ein, damit sie in Nova (und jedem Moonlight-Client) erscheinen.

- Findet alle Steam-Bibliotheksordner (auch auf anderen Laufwerken)
- Hochkant-Cover (600×900) aus dem Steam-Cache oder von Steam
- Neue Spiele kommen dazu, deinstallierte verschwinden
- Sortierung: zuletzt gespielt zuerst (oder A–Z)
- Eigene, manuell angelegte Apollo-Apps werden nicht angefasst
- Läuft automatisch alle 3 Stunden und bei der Anmeldung

## Einrichtung (Windows, einmalig)

1. Ordner `tools/apollo-steam-sync` auf den Gaming-PC kopieren, z. B. nach `C:\Tools\NovaSync`
   (nicht wieder verschieben, die geplante Aufgabe merkt sich den Pfad).
2. Rechtsklick auf die Dateien → *Eigenschaften* → falls vorhanden **„Zulassen“** anhaken (Download-Sperre).
3. **`Einrichten.cmd`** doppelklicken und Benutzername + Passwort der Apollo-Weboberfläche eingeben.

Danach läuft der erste Sync. In Nova die PC-Spieleliste neu öffnen.

## Bedienung

| Aktion | Befehl |
|---|---|
| Jetzt synchronisieren | `Jetzt synchronisieren.cmd` |
| Testlauf (nichts ändern) | `NovaSteamSync.ps1 -DryRun` |
| A–Z statt zuletzt gespielt | `NovaSteamSync.ps1 -Setup -Sort Name` |
| Cover neu laden | `NovaSteamSync.ps1 -RefreshCovers` |
| Alles entfernen | `NovaSteamSync.ps1 -Uninstall` |

**Spiele ausschließen:** `%LOCALAPPDATA%\NovaSync\exclude.txt` – eine Steam-AppID oder ein exakter Spielname pro Zeile.
Tools wie Proton, Redistributables, SteamVR, Soundtracks und Dedicated Server werden automatisch ignoriert.

**Log:** `%LOCALAPPDATA%\NovaSync\sync.log`
**Cover:** `%ProgramData%\NovaSync\covers`

## Technik

- Spricht die Apollo-Web-API auf `https://localhost:47990` an (anderer Port: `-ApolloUrl`).
- Der Login wird mit Windows-DPAPI verschlüsselt gespeichert (nur für deinen Windows-Benutzer lesbar).
- Gestartet wird über `steam://rungameid/<AppID>` als „Detached Command“ (wie in der Apollo-Doku empfohlen).
- Synchronisierte Apps tragen das Feld `nova-sync: steam:<AppID>`; nur diese werden geändert oder gelöscht.
