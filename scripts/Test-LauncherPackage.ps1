#requires -Version 7.2
# Offline inspection of a locally built signed APK. No device connection required.
[CmdletBinding()]
param(
    [Parameter(Mandatory)] [string] $Apk,
    [ValidateSet('dev.barantv', 'dev.barantv.debug')] [string] $Package = 'dev.barantv.debug',
    [switch] $ExpectHome
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\Tv.Common.ps1"

$file = Get-Item -LiteralPath $Apk
if ($file.Extension -ne '.apk' -or $file.PSIsContainer) { throw 'Select a BaranTV APK.' }
$hash = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash
$tools = Join-Path (Get-TvSdk) 'build-tools\35.0.0'
$aapt = Join-Path $tools 'aapt2.exe'
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java.exe' }
$signature = & $java -jar (Join-Path $tools 'lib\apksigner.jar') verify --verbose $file.FullName
if ($LASTEXITCODE -ne 0 -or !($signature -cmatch '^Verifies\s*$')) { throw 'APK signature verification failed.' }
$badging = (& $aapt dump badging $file.FullName) -join [Environment]::NewLine
if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect APK.' }
$code = Get-TvField $badging ("(?m)^package: name='" + [regex]::Escape($Package) + "' versionCode='(\d+)'")
if (!$code -or $badging -cnotmatch "(?m)^leanback-launchable-activity: name='dev\.barantv\.MainActivity'") {
    throw 'Package name, version or Leanback entry does not match the requested build.'
}
if ($badging -cnotmatch "uses-feature-not-required: name='android\.hardware\.touchscreen'" -or
    $badging -cnotmatch "uses-feature: name='android\.software\.leanback'") {
    throw 'Unexpected TV or touch requirements.'
}

$xml = @(& $aapt dump xmltree --file AndroidManifest.xml $file.FullName)
if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect manifest.' }
$candidate = Get-TvApkHomeMode -Lines $xml
if ($candidate -ne $ExpectHome.IsPresent) { throw 'Unexpected HOME candidate state. Verify the build flag.' }
$manifest = $xml -join [Environment]::NewLine
if ($manifest -cnotmatch ':allowBackup\([^)]+\)=false' -or $manifest -cnotmatch ':usesCleartextTraffic\([^)]+\)=false' -or
    ($Package -eq 'dev.barantv' -and $manifest -cmatch ':debuggable\([^)]+\)=true')) {
    throw 'Inconsistent backup, transport or release debug settings.'
}
$permissions = @([regex]::Matches($badging, "(?m)^uses-permission[^:]*: name='([^']+)'") |
    ForEach-Object { $_.Groups[1].Value })
$allowed = @('android.permission.ACCESS_NETWORK_STATE', "$Package.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
if ([int]$code -ge 3) { $allowed += 'android.permission.INTERNET' }
if (('android.permission.INTERNET' -cin $permissions) -ne ([int]$code -ge 3) -or
    'android.permission.ACCESS_NETWORK_STATE' -cnotin $permissions -or
    @($permissions | Where-Object { $_ -cnotin $allowed }).Count -gt 0) {
    throw 'Unexpected permission list.'
}
$query = Get-TvField $manifest '(?ms)^\s*E: queries[^\r\n]*(.+?)(?=^      E: )'
$visible = @([regex]::Matches($query, ':name\([^)]+\)="([^"]+)"') | ForEach-Object { $_.Groups[1].Value })
$expected = @('com.google.android.apps.tv.launcherx', 'com.tcl.tv', 'android.media.tv.TvInputService',
    'android.intent.action.MAIN',
    'android.intent.category.LEANBACK_LAUNCHER', 'android.settings.SETTINGS',
    'android.settings.MANAGE_APPLICATIONS_SETTINGS', 'android.settings.APPLICATION_DETAILS_SETTINGS')
if ([int]$code -ge 3) { $expected += 'com.limelight' }
if ($visible.Count -ne $expected.Count -or (Compare-Object $visible $expected -CaseSensitive)) {
    throw 'Unexpected visibility declarations.'
}

$resources = @(& $aapt dump resources $file.FullName)
if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect resources.' }
# Resource paths may be shortened in a release. Follow the compiled table by resource ID.
$required = [ordered]@{
    'drawable/ambient_mountains.nodpi' = '1920x1080'
    'drawable/ambient_preview.nodpi' = '320x180'
    'drawable/barantv_logo.nodpi' = '432x144'
    'drawable/tv_banner.nodpi' = '320x180'
    'mipmap/ic_launcher.mdpi' = '48x48'
    'mipmap/ic_launcher.hdpi' = '72x72'
    'mipmap/ic_launcher.xhdpi' = '96x96'
    'mipmap/ic_launcher.xxhdpi' = '144x144'
    'mipmap/ic_launcher.xxxhdpi' = '192x192'
}
$ids = @{}
$paths = @{}
$name = ''
foreach ($line in $resources) {
    if ($line -match '^\s*resource (0x\w+) (\S+)') {
        $name = $Matches[2]
        $ids[$name] = $Matches[1]
    } elseif ($line -match '^\s*\((\w+)\) \(file\) (\S+) type=PNG') {
        $paths["$name.$($Matches[1])"] = $Matches[2]
    }
}
foreach ($binding in @{ icon = 'mipmap/ic_launcher'; banner = 'drawable/tv_banner' }.GetEnumerator()) {
    $resourceId = $ids[$binding.Value]
    if (!$resourceId -or $manifest -notmatch (':' + $binding.Key + '\([^)]+\)=@' + $resourceId + '\b')) {
        throw "Missing manifest binding for $($binding.Key)."
    }
}
$archive = [IO.Compression.ZipFile]::OpenRead($file.FullName)
try {
    $pngs = [Collections.Generic.Dictionary[string,string]]::new([StringComparer]::Ordinal)
    foreach ($entry in $archive.Entries) {
        if ($entry.FullName -match '(ui-design|01_home|02_all_apps|03_search|04_app_management|05_settings|06_recovery|01_gaming_hub|02_game_details|03_pc_connection|04_streaming_settings|05_launch_status)') {
            throw 'Unexpected reference path in APK.'
        }
        if ($entry.Length -lt 24) { continue }
        $stream = $entry.Open()
        try {
            $bytes = [byte[]]::new(24)
            $n = 0
            while ($n -lt 24) {
                $read = $stream.Read($bytes, $n, 24 - $n)
                if ($read -eq 0) { throw 'Truncated APK entry.' }
                $n += $read
            }
            if ([BitConverter]::ToString($bytes,0,8) -ne '89-50-4E-47-0D-0A-1A-0A') { continue }
            $w = [Net.IPAddress]::NetworkToHostOrder([BitConverter]::ToInt32($bytes,16))
            $h = [Net.IPAddress]::NetworkToHostOrder([BitConverter]::ToInt32($bytes,20))
            $size = "$($w)x$h"
            if ($size -in @('1672x941','3840x2160','2172x724','1024x1024')) {
                throw "Reference-sized or unsampled master PNG in APK, $size."
            }
            $pngs[$entry.FullName] = $size
        } finally { $stream.Dispose() }
    }
    foreach ($key in $required.Keys) {
        if (!$paths.ContainsKey($key) -or $pngs[$paths[$key]] -ne $required[$key]) {
            throw "Missing or incorrectly sized resource $key."
        }
    }
} finally { $archive.Dispose() }
if ((Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash -ne $hash) { throw 'APK changed during verification.' }

[pscustomobject]@{
    Package = $Package
    VersionCode = $code
    Bytes = $file.Length
    Sha256 = $hash
    SignatureValid = $true
    HomeCandidate = $candidate
    Permissions = $permissions
    CheckedPngs = $pngs.Count
    Branding = $required
}
