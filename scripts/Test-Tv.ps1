#requires -Version 7.2
# Read-only. Outputs selected observations, never raw ADB dumps, IPs or serial numbers.
[CmdletBinding()]
param(
    [Parameter(Mandatory)] [string] $Serial,
    [ValidateSet('dev.barantv', 'dev.barantv.debug')] [string] $Package = 'dev.barantv.debug',
    [string] $AdbPath,
    [switch] $Metrics
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\Tv.Common.ps1"
$adb = Get-TvAdb $AdbPath
function Read-TvObservation([string] $Command) {
    Invoke-TvAdb $adb $Serial @('shell', $Command)
}
if ((Invoke-TvAdb $adb $Serial @('get-state')) -ne 'device') { throw 'Selected TV unavailable.' }

$platform = Read-TvObservation 'getprop ro.product.manufacturer; getprop ro.product.device; getprop ro.build.version.sdk; am get-current-user'
if (($platform -replace '\r?\n', '/') -cne 'TCL/G10/34/0') {
    throw 'Target mismatch. Expected TCL G10, Android API 34 and user 0. Stop and review firmware.'
}

$stock = 'com.google.android.apps.tv.launcherx'
$resolve = 'cmd package resolve-activity --brief --user 0 -a'
$homeIntent = "$resolve android.intent.action.MAIN -c android.intent.category.HOME"
$tvIntent = "$resolve android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER"
$defaultHome = Get-TvComponent (Read-TvObservation $homeIntent)
$stockHome = Get-TvComponent (Read-TvObservation "$homeIntent -p $stock")
$stockSystem = (Read-TvObservation "pm list packages -s -e --user 0 $stock") -split '\r?\n' -ccontains "package:$stock"
$versions = Read-TvObservation "pm list packages --show-versioncode --user 0 $Package"
$installed = Get-TvField $versions ("(?m)^package:" + [regex]::Escape($Package) + ' versionCode:(\d+)\s*$')
$mem = Read-TvObservation 'cat /proc/meminfo'
$size = Read-TvObservation 'wm size'
$display = Read-TvObservation 'dumpsys display | grep "DisplayDeviceInfo"'
$packages = Read-TvObservation 'pm list packages --user 0'
$state = [ordered]@{
    ObservedUtc = [datetime]::UtcNow.ToString('o')
    Target = 'TCL G10, SDK 34, user 0'
    Firmware = Read-TvObservation 'getprop ro.build.display.id'
    Chipset = Read-TvObservation 'getprop ro.soc.model'
    AndroidAbi = Read-TvObservation 'getprop ro.product.cpu.abilist'
    Physical = Get-TvField $size 'Physical size: (\d+x\d+)'
    Override = Get-TvField $size 'Override size: (\d+x\d+)'
    RenderHz = Get-TvField $display 'renderFrameRate ([0-9.]+)'
    Density = Read-TvObservation 'wm density'
    TotalRamKiB = Get-TvField $mem 'MemTotal:\s+(\d+)'
    AvailableRamKiB = Get-TvField $mem 'MemAvailable:\s+(\d+)'
    DataFreeKiB = Get-TvField (Read-TvObservation 'df -k /data') '(?m)^\S+\s+\d+\s+\d+\s+(\d+)\s+\d+%'
    Packages = @($packages -split '\r?\n' -match '^package:').Count
    LeanbackActivities = Get-TvField (Read-TvObservation 'cmd package query-activities --brief --user 0 -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER') '^(\d+) activit'
    DefaultHome = $defaultHome
    GoogleTvHome = $stockHome
    StockResolved = ($stockSystem -and $stockHome -ceq "$stock/.home.HomeActivity")
    Settings = Get-TvComponent (Read-TvObservation "$resolve android.settings.SETTINGS")
    HomeSettings = Get-TvComponent (Read-TvObservation "$resolve android.settings.HOME_SETTINGS")
    AppDetails = Get-TvComponent (Read-TvObservation "$resolve android.settings.APPLICATION_DETAILS_SETTINGS -d package:$Package")
    AppSettings = Get-TvComponent (Read-TvObservation "$resolve android.settings.MANAGE_APPLICATIONS_SETTINGS")
    Package = $Package
    InstalledVersionCode = $installed
    LeanbackEntry = Get-TvComponent (Read-TvObservation "$tvIntent -p $Package")
    HomeEntry = Get-TvComponent (Read-TvObservation "$homeIntent -p $Package")
}

if ($Metrics) {
    $state['ProcessRunning'] = $false
    if ($installed -and (Read-TvObservation "pidof $Package || true")) {
        $state['ProcessRunning'] = $true
        $memory = Read-TvObservation "dumpsys meminfo $Package"
        $gfx = Read-TvObservation "dumpsys gfxinfo $Package"
        $cpu = Read-TvObservation "dumpsys cpuinfo | grep -F '/$Package' || true"
        $state['PssKiB'] = Get-TvField $memory 'TOTAL PSS:\s+(\d+)'
        $state['RssKiB'] = Get-TvField $memory 'TOTAL RSS:\s+(\d+)'
        $state['JavaHeapPssKiB'] = Get-TvField $memory 'Java Heap:\s+(\d+)'
        $state['NativeHeapPssKiB'] = Get-TvField $memory 'Native Heap:\s+(\d+)'
        $state['CpuSamplePercent'] = Get-TvField $cpu ("(?m)^\s*([\d.]+)% \d+/" + [regex]::Escape($Package) + ':')
        $state['GfxSinceNs'] = Get-TvField $gfx 'Stats since:\s+(\d+)ns'
        $state['Frames'] = Get-TvField $gfx 'Total frames rendered:\s+(\d+)'
        $state['JankyFrames'] = Get-TvField $gfx 'Janky frames:\s+(\d+)'
        foreach ($p in 50, 90, 95, 99) {
            $state["P$($p)FrameMs"] = Get-TvField $gfx ("$($p)th percentile:\s+(\d+)ms")
        }
    }
}
[pscustomobject] $state
