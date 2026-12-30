#requires -Version 7.2
# One approved BaranTV-only capture per invocation. No input or activity launch.
[CmdletBinding(SupportsShouldProcess)]
param(
    [Parameter(Mandatory)] [string] $Serial,
    [Parameter(Mandatory)] [ValidatePattern('^[A-Za-z0-9][A-Za-z0-9_-]{0,63}$')] [string] $RunId,
    [Parameter(Mandatory)] [ValidateSet('01_home','02_all_apps','03_search','04_app_management','05_settings','06_recovery',
        '01_gaming_hub','02_game_details','03_pc_connection','04_streaming_settings','05_launch_status')] [string] $Screen,
    [ValidateSet('dev.barantv', 'dev.barantv.debug')] [string] $Package = 'dev.barantv.debug',
    [string] $AdbPath,
    [switch] $CaptureApproved
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\Tv.Common.ps1"
$target = @{ Serial = $Serial; Package = $Package; AdbPath = Get-TvAdb $AdbPath }
$state = & "$PSScriptRoot\Test-Tv.ps1" @target
if (!$state.InstalledVersionCode -or !$state.StockResolved) { throw 'Missing app or stock launcher.' }
$folder = Join-Path (Split-Path $PSScriptRoot -Parent) "captures\$RunId"
$file = Join-Path $folder "$Screen.png"
if (Test-Path -LiteralPath $file) { throw 'Frame exists. Use a new run ID.' }
function Assert-BaranForeground {
    $resumed = Invoke-TvAdb $target.AdbPath $Serial @('shell', 'dumpsys activity activities | grep "topResumedActivity="')
    $focus = Invoke-TvAdb $target.AdbPath $Serial @('shell', 'dumpsys window | grep "mCurrentFocus="')
    $main = '\s' + [regex]::Escape($Package) + '/(?:dev\.barantv)?\.(?:MainActivity|HomeEntry)(?=\s|})'
    if ($resumed -cnotmatch $main -or $focus -cnotmatch $main) {
        throw 'Cannot verify foreground BaranTV window. No frame saved.'
    }
}
Assert-BaranForeground
if (!$CaptureApproved -or !$PSCmdlet.ShouldProcess($Package, "Capture one frame for $Screen")) {
    return "Preflight only. No frame saved."
}
$png = Invoke-TvAdb $target.AdbPath $Serial @('exec-out', 'screencap', '-p') -Png
Assert-BaranForeground
if ($png.Length -lt 24 -or [BitConverter]::ToString($png,0,8) -ne '89-50-4E-47-0D-0A-1A-0A') {
    throw 'Failed to read PNG data.'
}
[void][IO.Directory]::CreateDirectory($folder)
$out = [IO.File]::Open($file, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
try { $out.Write($png, 0, $png.Length) } finally { $out.Dispose() }
$file
