#requires -Version 7.2
# Dry run unless the operator explicitly confirms the approved test window and APK.
[CmdletBinding(SupportsShouldProcess)]
param(
    [Parameter(Mandatory)] [string] $Serial,
    [Parameter(Mandatory)] [string] $Apk,
    [ValidateSet('dev.barantv', 'dev.barantv.debug')] [string] $Package = 'dev.barantv.debug',
    [string] $AdbPath,
    [switch] $Apply,
    [switch] $WindowApproved,
    [switch] $HomeTrialApproved,
    [ValidatePattern('^[a-fA-F0-9]{64}$')] [string] $ExpectedSha256
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\Tv.Common.ps1"

if ($Apply -and (!$WindowApproved -or !$ExpectedSha256)) {
    throw 'An approved window and the hash of the reviewed APK are required to install.'
}
$file = Get-Item -LiteralPath $Apk
$verified = & "$PSScriptRoot\Test-LauncherPackage.ps1" -Apk $file.FullName -Package $Package -ExpectHome:$HomeTrialApproved
$code = $verified.VersionCode
$homeEnabled = $verified.HomeCandidate
$hash = $verified.Sha256
if ($ExpectedSha256 -and $hash -ne $ExpectedSha256) { throw 'APK SHA-256 mismatch.' }

$target = @{ Serial = $Serial; Package = $Package; AdbPath = Get-TvAdb $AdbPath }
$before = & "$PSScriptRoot\Test-Tv.ps1" @target
if (!$before.StockResolved -or $before.DefaultHome -cne $before.GoogleTvHome -or
    !$before.Settings -or !$before.AppDetails -or ($homeEnabled -and !$before.HomeSettings)) {
    throw 'Stock default or recovery route missing. Stop and review RECOVERY.md.'
}
if ($Apply -and $homeEnabled -and !$before.InstalledVersionCode) {
    throw 'Install and test the matching standard variant first.'
}
[pscustomobject]@{
    Package = $Package
    InstalledVersionCode = $before.InstalledVersionCode
    CandidateVersionCode = $code
    Bytes = $file.Length
    Sha256 = $hash
    HomeCandidate = $homeEnabled
    DefaultHome = $before.DefaultHome
    ApplyRequested = [bool]$Apply
}
if (!$Apply -or !$PSCmdlet.ShouldProcess($Package, 'Install reviewed APK for user 0 on connected TCL G10')) {
    return
}
$folder = Join-Path $PSScriptRoot "..\diagnostics\$([datetime]::UtcNow.ToString('yyyyMMdd-HHmmss-fff'))"
New-Item -ItemType Directory -Path $folder | Out-Null
$before | ConvertTo-Json | Set-Content -LiteralPath "$folder\before.json" -Encoding utf8
if ((Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash -ne $hash) { throw 'APK changed.' }
$result = Invoke-TvAdb $target.AdbPath $Serial @('install', '-r', '--user', '0', $file.FullName) 120
if ($result -notmatch '(?m)^Success\s*$') { throw 'Installation not confirmed. Recheck the TV before retrying.' }

$after = & "$PSScriptRoot\Test-Tv.ps1" @target
$after | ConvertTo-Json | Set-Content -LiteralPath "$folder\after.json" -Encoding utf8
$prefix = [regex]::Escape($Package) + '/(?:dev\.barantv)?\.'
if (!$after.StockResolved -or $after.DefaultHome -cne $before.DefaultHome -or
    $after.InstalledVersionCode -ne $code -or $after.LeanbackEntry -cnotmatch "^$($prefix)MainActivity$" -or
    ([bool]$after.HomeEntry -ne $homeEnabled) -or ($homeEnabled -and $after.HomeEntry -cnotmatch "^$($prefix)HomeEntry$")) {
    throw 'Installation completed but verification failed. Stop and review the snapshots and RECOVERY.md.'
}
$after
