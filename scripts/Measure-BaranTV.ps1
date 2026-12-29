#requires -Version 7.2
# Use only during a coordinated window. Never force-stop, switch defaults or reset frame statistics.
[CmdletBinding(SupportsShouldProcess)]
param(
    [Parameter(Mandatory)] [string] $Serial,
    [Parameter(Mandatory)] [ValidateSet('Cold', 'Resume')] [string] $Mode,
    [ValidateSet('dev.barantv', 'dev.barantv.debug')] [string] $Package = 'dev.barantv.debug',
    [string] $AdbPath,
    [switch] $LaunchApproved
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\Tv.Common.ps1"
$target = @{ Serial = $Serial; Package = $Package; AdbPath = Get-TvAdb $AdbPath }
$before = & "$PSScriptRoot\Test-Tv.ps1" @target -Metrics
$main = [regex]::Escape($Package) + '/(?:dev\.barantv)?\.MainActivity'
if (!$before.StockResolved -or $before.DefaultHome -cne $before.GoogleTvHome -or
    !$before.Settings -or !$before.InstalledVersionCode -or $before.LeanbackEntry -cnotmatch "^$main$") {
    throw 'A verified standard install, stock default and recovery routes are required.'
}
if ($before.ProcessRunning -ne ($Mode -eq 'Resume')) {
    throw 'Process state does not match requested sample. No process will be killed.'
}
function Test-AppForeground {
    $active = Invoke-TvAdb $target.AdbPath $Serial @('shell', 'dumpsys activity activities | grep "topResumedActivity="')
    return $active -cmatch ("\s" + $main + "\s")
}
if (Test-AppForeground) { throw 'Already foreground. Bring up stock Home in the agreed window before testing.' }
if (!$LaunchApproved -or !$PSCmdlet.ShouldProcess($Package, "Open app for a $Mode sample")) {
    $before
    return
}
$component = "$Package/dev.barantv.MainActivity"
$command = "am start --user 0 -W -n $component -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER"
$timings = Invoke-TvAdb $target.AdbPath $Serial @('shell', $command) 45
if ($timings -notmatch '(?m)^Status: ok\s*$' -or !(Test-AppForeground)) {
    throw 'Could not verify foreground launch. Record the failed attempt and inspect recovery.'
}
$after = & "$PSScriptRoot\Test-Tv.ps1" @target -Metrics
if (!$after.ProcessRunning -or !$after.StockResolved -or $after.DefaultHome -cne $before.DefaultHome) {
    throw 'Process or stock HOME changed unexpectedly. Review RECOVERY.md.'
}
[pscustomobject]@{
    Requested = $Mode
    ActualLaunchState = Get-TvField $timings '(?m)^LaunchState:\s*(\w+)'
    TotalTimeMs = Get-TvField $timings '(?m)^TotalTime:\s*(\d+)'
    WaitTimeMs = Get-TvField $timings '(?m)^WaitTime:\s*(\d+)'
    Before = $before
    After = $after
}
