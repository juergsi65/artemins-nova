@echo off
rem Nova Steam Sync einrichten: Apollo-Login speichern, automatische Ausfuehrung anlegen, ersten Sync starten
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0NovaSteamSync.ps1" -Setup
pause
