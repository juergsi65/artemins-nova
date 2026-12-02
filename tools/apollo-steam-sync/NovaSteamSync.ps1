<#
.SYNOPSIS
    Nova Steam Sync – trägt alle installierten Steam-Spiele mit Cover in Apollo ein.

.DESCRIPTION
    Liest die Steam-Bibliothek (alle Bibliotheksordner), lädt pro Spiel das Hochkant-Cover
    (600x900) und legt es als App in Apollo an. Deinstallierte Spiele werden wieder entfernt,
    manuell angelegte Apollo-Apps bleiben unangetastet.

    Läuft mit Windows PowerShell 5.1 (vorinstalliert) und PowerShell 7.

.EXAMPLE
    .\NovaSteamSync.ps1 -Setup        # einmalig: Apollo-Login speichern + automatische Ausführung einrichten
    .\NovaSteamSync.ps1               # Sync jetzt ausführen
    .\NovaSteamSync.ps1 -DryRun       # nur anzeigen, was passieren würde
    .\NovaSteamSync.ps1 -Uninstall    # Aufgabe entfernen und alle synchronisierten Spiele aus Apollo löschen
#>
[CmdletBinding()]
param(
    [string]$ApolloUrl = 'https://localhost:47990',
    [ValidateSet('LastPlayed', 'Name')]
    [string]$Sort = 'LastPlayed',
    [switch]$Setup,
    [switch]$Uninstall,
    [switch]$DryRun,
    [switch]$RefreshCovers,
    [switch]$KeepUninstalled
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version 2.0

$Marker      = 'nova-sync'
$TaskName    = 'Nova Steam Sync'
$UserDir     = Join-Path $env:LOCALAPPDATA 'NovaSync'
$CredFile    = Join-Path $UserDir 'apollo.cred.xml'
$ExcludeFile = Join-Path $UserDir 'exclude.txt'
$LogFile     = Join-Path $UserDir 'sync.log'
# Cover liegen unter ProgramData, damit der Apollo-Dienst (SYSTEM) sie lesen kann
$CoverDir    = Join-Path $env:ProgramData 'NovaSync\covers'

# Steam-Einträge, die keine Spiele sind
$BuiltinExcludeIds = @('228980', '1070560', '1391110', '1628350', '250820', '1493710', '2180100')
$BuiltinExcludeRegex = '^(Steamworks Common Redistributables|Steam Linux Runtime.*|Proton.*|SteamVR.*|Steam Audio.*)$|Soundtrack|Dedicated Server|\bSDK\b'

New-Item -ItemType Directory -Force -Path $UserDir | Out-Null

function Write-Log([string]$Message) {
    $line = '{0:yyyy-MM-dd HH:mm:ss}  {1}' -f (Get-Date), $Message
    Write-Host $line
    Add-Content -Path $LogFile -Value $line -Encoding UTF8
}

# ---------------------------------------------------------------------------
# HTTPS zu Apollo (selbstsigniertes Zertifikat, nur localhost)
# ---------------------------------------------------------------------------

$IsPwsh = $PSVersionTable.PSVersion.Major -ge 6
if (-not $IsPwsh) {
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    if (-not ('NovaTrustAll' -as [type])) {
        Add-Type @'
using System.Net;
using System.Net.Security;
using System.Security.Cryptography.X509Certificates;
public static class NovaTrustAll {
    public static bool Validate(object s, X509Certificate c, X509Chain ch, SslPolicyErrors e) { return true; }
}
'@
    }
    [Net.ServicePointManager]::ServerCertificateValidationCallback = [Net.Security.RemoteCertificateValidationCallback] [NovaTrustAll]::Validate
}

$script:AuthCookie = $null

function Invoke-Apollo([string]$Method, [string]$Path, $Body = $null) {
    $params = @{
        Uri             = $ApolloUrl.TrimEnd('/') + $Path
        Method          = $Method
        UseBasicParsing = $true
        Headers         = @{}
    }
    if ($IsPwsh) { $params.SkipCertificateCheck = $true }
    if ($script:AuthCookie) { $params.Headers['Cookie'] = "auth=$($script:AuthCookie)" }
    if ($null -ne $Body) {
        $json = $Body | ConvertTo-Json -Depth 10 -Compress
        # Als UTF-8-Bytes senden, sonst gehen Umlaute in Spielnamen unter PowerShell 5.1 kaputt
        $params.Body = [Text.Encoding]::UTF8.GetBytes($json)
        $params.ContentType = 'application/json; charset=utf-8'
    }
    $response = Invoke-WebRequest @params
    # Apollo sendet JSON ohne charset -> selbst als UTF-8 dekodieren (sonst falsche Umlaute in PS 5.1)
    $text = [Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray())
    return @{ Response = $response; Text = $text }
}

function Connect-Apollo {
    if (-not (Test-Path $CredFile)) {
        throw "Kein gespeicherter Apollo-Login. Bitte zuerst '.\NovaSteamSync.ps1 -Setup' ausführen."
    }
    $cred = Import-Clixml $CredFile
    $body = @{ username = $cred.UserName; password = $cred.GetNetworkCredential().Password }
    $result = Invoke-Apollo 'POST' '/api/login' $body
    $setCookie = $result.Response.Headers['Set-Cookie']
    if ($setCookie -is [array]) { $setCookie = $setCookie -join ';' }
    if ($setCookie -notmatch 'auth=([^;]+)') {
        throw 'Apollo-Login fehlgeschlagen (kein Session-Cookie erhalten).'
    }
    $script:AuthCookie = $Matches[1]
}

function Get-ApolloApps {
    $result = Invoke-Apollo 'GET' '/api/apps'
    $tree = $result.Text | ConvertFrom-Json
    $apps = Get-Prop $tree 'apps'
    if ($null -eq $apps) { return @() }
    return @($apps)
}

# ---------------------------------------------------------------------------
# Steam-Bibliothek lesen
# ---------------------------------------------------------------------------

# Minimaler Parser für Valves KeyValues-Format (.vdf/.acf); Schlüssel ohne Groß/Klein-Unterscheidung
function New-VdfNode {
    return ,(New-Object System.Collections.Specialized.OrderedDictionary ([StringComparer]::OrdinalIgnoreCase))
}

function ConvertFrom-Vdf([string]$Text) {
    $root = New-VdfNode
    $stack = New-Object System.Collections.Stack
    $current = $root
    $key = $null
    foreach ($m in [regex]::Matches($Text, '"((?:[^"\\]|\\.)*)"|([{}])')) {
        if ($m.Groups[2].Success) {
            if ($m.Groups[2].Value -eq '{') {
                $child = New-VdfNode
                if ($null -ne $key) { $current[$key] = $child }
                $stack.Push($current)
                $current = $child
            }
            elseif ($stack.Count -gt 0) {
                $current = $stack.Pop()
            }
            $key = $null
        }
        else {
            $value = $m.Groups[1].Value -replace '\\(.)', '$1'
            if ($null -eq $key) { $key = $value } else { $current[$key] = $value; $key = $null }
        }
    }
    return $root
}

function Read-Vdf([string]$Path) {
    return ConvertFrom-Vdf ([IO.File]::ReadAllText($Path, [Text.Encoding]::UTF8))
}

function Get-VdfChild($Node, [string[]]$Keys) {
    foreach ($k in $Keys) {
        if ($null -eq $Node -or -not ($Node -is [Collections.IDictionary]) -or -not $Node.Contains($k)) { return $null }
        $Node = $Node[$k]
    }
    return $Node
}

function Get-SteamPath {
    $candidates = @()
    foreach ($reg in @(
            @{ Path = 'HKCU:\Software\Valve\Steam'; Name = 'SteamPath' },
            @{ Path = 'HKLM:\SOFTWARE\WOW6432Node\Valve\Steam'; Name = 'InstallPath' },
            @{ Path = 'HKLM:\SOFTWARE\Valve\Steam'; Name = 'InstallPath' })) {
        try { $candidates += (Get-ItemProperty -Path $reg.Path -Name $reg.Name -ErrorAction Stop).($reg.Name) } catch { }
    }
    $candidates += Join-Path ${env:ProgramFiles(x86)} 'Steam'
    foreach ($c in $candidates) {
        if ($c) {
            $p = $c -replace '/', '\'
            if (Test-Path (Join-Path $p 'steamapps')) { return $p }
        }
    }
    throw 'Steam-Installation nicht gefunden.'
}

function Get-SteamLibraries([string]$SteamPath) {
    $libs = New-Object System.Collections.Generic.List[string]
    $libs.Add($SteamPath)
    $vdfPath = Join-Path $SteamPath 'steamapps\libraryfolders.vdf'
    if (Test-Path $vdfPath) {
        $folders = Get-VdfChild (Read-Vdf $vdfPath) @('libraryfolders')   # Schlüssel ohne Groß/Klein-Unterscheidung
        if ($null -ne $folders) {
            foreach ($k in @($folders.Keys)) {
                if ($k -notmatch '^\d+$') { continue }
                $entry = $folders[$k]
                $path = if ($entry -is [Collections.IDictionary]) { $entry['path'] } else { $entry }
                if ($path) {
                    $path = $path -replace '/', '\'
                    if (-not ($libs -contains $path) -and (Test-Path (Join-Path $path 'steamapps'))) { $libs.Add($path) }
                }
            }
        }
    }
    return $libs
}

function Get-SteamLastPlayed([string]$SteamPath) {
    $result = @{}
    $userdata = Join-Path $SteamPath 'userdata'
    if (-not (Test-Path $userdata)) { return $result }
    foreach ($cfg in Get-ChildItem -Path $userdata -Filter 'localconfig.vdf' -Recurse -Depth 2 -ErrorAction SilentlyContinue) {
        try {
            $apps = Get-VdfChild (Read-Vdf $cfg.FullName) @('UserLocalConfigStore', 'Software', 'Valve', 'Steam', 'apps')
            if ($null -eq $apps) { continue }
            foreach ($id in @($apps.Keys)) {
                $lp = Get-VdfChild $apps @($id, 'LastPlayed')
                if ($lp -match '^\d+$') {
                    $v = [long]$lp
                    if (-not $result.ContainsKey($id) -or $result[$id] -lt $v) { $result[$id] = $v }
                }
            }
        }
        catch { Write-Log "Warnung: $($cfg.FullName) nicht lesbar: $($_.Exception.Message)" }
    }
    return $result
}

function Get-ExcludeList {
    if (-not (Test-Path $ExcludeFile)) {
        @(
            '# Nova Steam Sync – Ausschlussliste'
            '# Eine Steam-AppID oder ein exakter Spielname pro Zeile. Zeilen mit # werden ignoriert.'
        ) | Set-Content -Path $ExcludeFile -Encoding UTF8
    }
    return @(Get-Content -Path $ExcludeFile -Encoding UTF8 | ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith('#') })
}

function Get-InstalledSteamGames([string]$SteamPath) {
    $exclude = Get-ExcludeList
    $games = @{}
    foreach ($lib in Get-SteamLibraries $SteamPath) {
        foreach ($acf in Get-ChildItem -Path (Join-Path $lib 'steamapps') -Filter 'appmanifest_*.acf' -ErrorAction SilentlyContinue) {
            try {
                $state = Get-VdfChild (Read-Vdf $acf.FullName) @('AppState')
                if ($null -eq $state) { continue }
                $id = [string]$state['appid']
                $name = [string]$state['name']
                $flags = 0
                [void][int]::TryParse([string]$state['StateFlags'], [ref]$flags)
                if (-not $id -or -not $name) { continue }
                if (($flags -band 4) -eq 0) { continue }                       # nicht vollständig installiert
                if ($BuiltinExcludeIds -contains $id -or $name -match $BuiltinExcludeRegex) { continue }
                if ($exclude -contains $id -or $exclude -contains $name) { continue }
                $games[$id] = [pscustomobject]@{ AppId = $id; Name = $name.Trim() }
            }
            catch { Write-Log "Warnung: $($acf.Name) nicht lesbar: $($_.Exception.Message)" }
        }
    }
    return $games
}

# ---------------------------------------------------------------------------
# Cover (600x900 PNG)
# ---------------------------------------------------------------------------

function Save-AsCoverPng([string]$Source, [string]$Target) {
    Add-Type -AssemblyName System.Drawing
    $img = [Drawing.Image]::FromFile($Source)
    try {
        $w = 600; $h = 900
        $bmp = New-Object Drawing.Bitmap $w, $h
        $g = [Drawing.Graphics]::FromImage($bmp)
        try {
            $g.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $g.Clear([Drawing.Color]::FromArgb(255, 27, 34, 55))
            # Hochkant-Cover füllen; Querformat (Fallback) mittig einpassen
            $scale = [Math]::Max($w / $img.Width, $h / $img.Height)
            if (($img.Width / $img.Height) -gt 1.0) { $scale = $w / $img.Width }
            $dw = [int]($img.Width * $scale); $dh = [int]($img.Height * $scale)
            $g.DrawImage($img, [int](($w - $dw) / 2), [int](($h - $dh) / 2), $dw, $dh)
        }
        finally { $g.Dispose() }
        $bmp.Save($Target, [Drawing.Imaging.ImageFormat]::Png)
        $bmp.Dispose()
    }
    finally { $img.Dispose() }
}

function Get-Cover([string]$SteamPath, [string]$AppId) {
    New-Item -ItemType Directory -Force -Path $CoverDir | Out-Null
    $target = Join-Path $CoverDir "steam_$AppId.png"
    if ((Test-Path $target) -and -not $RefreshCovers) { return $target }

    # 1) Lokaler Steam-Cache
    $cache = Join-Path $SteamPath 'appcache\librarycache'
    $local = @(
        (Join-Path $cache "${AppId}_library_600x900.jpg"),
        (Join-Path $cache "$AppId\library_600x900.jpg")
    ) | Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $local -and (Test-Path (Join-Path $cache $AppId))) {
        $local = Get-ChildItem -Path (Join-Path $cache $AppId) -Filter 'library_600x900*.jpg' -Recurse -ErrorAction SilentlyContinue |
            Select-Object -First 1 -ExpandProperty FullName
    }

    $tmp = Join-Path $env:TEMP "nova_$AppId.jpg"
    try {
        if ($local) {
            Copy-Item -Path $local -Destination $tmp -Force
        }
        else {
            # 2) Steam-CDN (Hochkant-Cover, sonst Header als Notlösung)
            $urls = @(
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$AppId/library_600x900.jpg",
                "https://cdn.cloudflare.steamstatic.com/steam/apps/$AppId/library_600x900.jpg",
                "https://cdn.cloudflare.steamstatic.com/steam/apps/$AppId/header.jpg"
            )
            $ok = $false
            foreach ($u in $urls) {
                try { Invoke-WebRequest -Uri $u -OutFile $tmp -UseBasicParsing -TimeoutSec 20; $ok = $true; break } catch { }
            }
            if (-not $ok) { return $null }
        }
        Save-AsCoverPng $tmp $target
        return $target
    }
    catch {
        Write-Log "Warnung: Cover für $AppId fehlgeschlagen: $($_.Exception.Message)"
        return $null
    }
    finally { Remove-Item -Path $tmp -Force -ErrorAction SilentlyContinue }
}

# ---------------------------------------------------------------------------
# Sync
# ---------------------------------------------------------------------------

function Get-Prop($Obj, [string]$Name) {
    $p = $Obj.PSObject.Properties[$Name]
    if ($p) { return $p.Value } else { return $null }
}

function Get-SyncedId($App) {
    $m = Get-Prop $App $Marker
    if ($m -and ([string]$m).StartsWith('steam:')) { return ([string]$m).Substring(6) }
    return $null
}

function Test-ManualSteamApp($App, [string]$AppId) {
    $needle = "rungameid/$AppId"
    $cmd = [string](Get-Prop $App 'cmd')
    $det = @(Get-Prop $App 'detached') -join ' '
    return ($cmd -match [regex]::Escape($needle) + '\b') -or ($det -match [regex]::Escape($needle) + '\b')
}

function New-AppBody([string]$Uuid, $Game, [string]$Image) {
    $body = [ordered]@{
        uuid           = $Uuid
        name           = $Game.Name
        cmd            = ''
        detached       = @("steam://rungameid/$($Game.AppId)")
        'auto-detach'  = $true
        'wait-all'     = $true
        'exit-timeout' = 5
        'image-path'   = $(if ($Image) { $Image } else { '' })
        $Marker        = "steam:$($Game.AppId)"
    }
    return $body
}

function Invoke-Sync {
    $steam = Get-SteamPath
    Write-Log "Steam: $steam"
    $games = Get-InstalledSteamGames $steam
    Write-Log "Installierte Spiele gefunden: $($games.Count)"
    $lastPlayed = Get-SteamLastPlayed $steam

    Connect-Apollo
    $apps = Get-ApolloApps

    $synced = @{}
    foreach ($a in $apps) {
        $id = Get-SyncedId $a
        if ($id) { $synced[$id] = $a }
    }

    $added = 0; $updated = 0; $removed = 0

    # Neue und geänderte Spiele
    foreach ($game in ($games.Values | Sort-Object Name)) {
        $existing = $synced[$game.AppId]
        if (-not $existing) {
            $manual = $apps | Where-Object { -not (Get-SyncedId $_) -and (Test-ManualSteamApp $_ $game.AppId) } | Select-Object -First 1
            if ($manual) { continue }  # schon manuell in Apollo angelegt -> nicht doppeln
        }
        $image = Get-Cover $steam $game.AppId
        if ($existing) {
            $sameName = [string](Get-Prop $existing 'name') -eq $game.Name
            $sameImage = [string](Get-Prop $existing 'image-path') -eq [string]$image
            if ($sameName -and $sameImage) { continue }
            Write-Log "Aktualisieren: $($game.Name)"
            if (-not $DryRun) { [void](Invoke-Apollo 'POST' '/api/apps' (New-AppBody ([string](Get-Prop $existing 'uuid')) $game $image)) }
            $updated++
        }
        else {
            Write-Log "Hinzufügen: $($game.Name)"
            if (-not $DryRun) { [void](Invoke-Apollo 'POST' '/api/apps' (New-AppBody '' $game $image)) }
            $added++
        }
    }

    # Deinstallierte Spiele entfernen
    if (-not $KeepUninstalled) {
        foreach ($id in @($synced.Keys)) {
            if ($games.ContainsKey($id)) { continue }
            $app = $synced[$id]
            Write-Log "Entfernen: $(Get-Prop $app 'name')"
            if (-not $DryRun) { [void](Invoke-Apollo 'POST' '/api/apps/delete' @{ uuid = [string](Get-Prop $app 'uuid') }) }
            $removed++
        }
    }

    # Reihenfolge: eigene Apollo-Apps zuerst, dann Steam-Spiele (zuletzt gespielt oder A–Z)
    if (-not $DryRun) {
        $apps = Get-ApolloApps
        $manualApps = @($apps | Where-Object { -not (Get-SyncedId $_) })
        $steamApps = @($apps | Where-Object { Get-SyncedId $_ })
        if ($Sort -eq 'LastPlayed') {
            $steamApps = @($steamApps | Sort-Object `
                @{ Expression = { $id = Get-SyncedId $_; if ($lastPlayed.ContainsKey($id)) { $lastPlayed[$id] } else { 0 } }; Descending = $true }, `
                @{ Expression = { [string](Get-Prop $_ 'name') }; Descending = $false })
        }
        else {
            $steamApps = @($steamApps | Sort-Object @{ Expression = { [string](Get-Prop $_ 'name') } })
        }
        $order = @($manualApps + $steamApps | ForEach-Object { [string](Get-Prop $_ 'uuid') })
        if ($order.Count -gt 0) { [void](Invoke-Apollo 'POST' '/api/apps/reorder' @{ order = $order }) }
    }

    $prefix = if ($DryRun) { '[Testlauf] ' } else { '' }
    Write-Log "${prefix}Fertig: $added hinzugefügt, $updated aktualisiert, $removed entfernt."
}

function Invoke-Setup {
    Write-Host 'Apollo-Weboberfläche: Benutzername und Passwort eingeben.'
    $cred = Get-Credential -Message 'Apollo-Login (wie in der Weboberfläche)'
    $cred | Export-Clixml -Path $CredFile   # mit Windows-DPAPI verschlüsselt, nur für diesen Benutzer lesbar
    Connect-Apollo
    Write-Host 'Login funktioniert.' -ForegroundColor Green

    $scriptPath = $PSCommandPath
    $action = New-ScheduledTaskAction -Execute 'powershell.exe' `
        -Argument "-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$scriptPath`" -Sort $Sort"
    $triggers = @(New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) -RepetitionInterval (New-TimeSpan -Hours 3))
    try { $triggers += New-ScheduledTaskTrigger -AtLogOn -User "$env:USERDOMAIN\$env:USERNAME" } catch { }
    $settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -DontStopIfGoingOnBatteries -AllowStartIfOnBatteries -ExecutionTimeLimit (New-TimeSpan -Minutes 30)
    try {
        Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $triggers -Settings $settings -Force | Out-Null
    }
    catch {
        # Anmelde-Trigger braucht manchmal Adminrechte -> nur Intervall verwenden
        Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $triggers[0] -Settings $settings -Force | Out-Null
    }
    Write-Host "Geplante Aufgabe '$TaskName' eingerichtet (alle 3 Stunden + bei Anmeldung)." -ForegroundColor Green
    Write-Host 'Erster Sync läuft jetzt ...'
    Invoke-Sync
}

function Invoke-Uninstall {
    try { Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false -ErrorAction Stop; Write-Log 'Geplante Aufgabe entfernt.' } catch { }
    Connect-Apollo
    foreach ($a in Get-ApolloApps) {
        if (Get-SyncedId $a) {
            Write-Log "Entfernen: $(Get-Prop $a 'name')"
            if (-not $DryRun) { [void](Invoke-Apollo 'POST' '/api/apps/delete' @{ uuid = [string](Get-Prop $a 'uuid') }) }
        }
    }
    Write-Log 'Alle synchronisierten Steam-Spiele wurden aus Apollo entfernt.'
}

try {
    if ($Setup) { Invoke-Setup }
    elseif ($Uninstall) { Invoke-Uninstall }
    else { Invoke-Sync }
}
catch {
    Write-Log "FEHLER: $($_.Exception.Message)"
    exit 1
}
