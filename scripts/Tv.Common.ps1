#requires -Version 7.2
# Shared only by the local TV checks. No enumeration fallback to an arbitrary device.
function Get-TvSdk {
    foreach ($candidate in @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA\Android\Sdk")) {
        if ($candidate -and (Test-Path -LiteralPath "$candidate\platform-tools\adb.exe" -PathType Leaf)) {
            return $candidate
        }
    }
    throw 'Set ANDROID_HOME to the Android SDK with platform-tools installed.'
}

function Get-TvAdb([string] $Path) {
    if (!$Path) {
        $running = @(Get-Process -Name adb -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Path -Unique)
        if ($running.Count -eq 1) { $Path = $running[0] }
        else { $Path = Join-Path (Get-TvSdk) 'platform-tools\adb.exe' }
    }
    $file = Get-Item -LiteralPath $Path -ErrorAction Stop
    if ($file.Name -ne 'adb.exe') { throw 'Specify a trusted Android platform-tools adb.exe.' }
    return $file.FullName
}

function Invoke-TvAdb {
    param([string] $Adb, [string] $Serial, [string[]] $Arguments, [int] $TimeoutSeconds = 20, [switch] $Png)
    if ($Serial -notmatch '^[a-zA-Z0-9_][a-zA-Z0-9.:_-]*$') {
        throw 'Supply one explicit USB or paired local ADB serial.'
    }
    $start = [System.Diagnostics.ProcessStartInfo]::new($Adb)
    $start.CreateNoWindow = $true
    $start.UseShellExecute = $false
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    foreach ($argument in (@('-s', $Serial) + $Arguments)) { $start.ArgumentList.Add($argument) }
    $process = [System.Diagnostics.Process]::Start($start)
    try {
        if ($Png) {
            $stream = [IO.MemoryStream]::new()
            $stdout = $process.StandardOutput.BaseStream.CopyToAsync($stream)
        } else {
            $stdout = $process.StandardOutput.ReadToEndAsync()
        }
        $stderr = $process.StandardError.ReadToEndAsync()
        if (!$process.WaitForExit($TimeoutSeconds * 1000)) {
            $process.Kill()
            throw 'ADB client timed out. Recheck device state before retrying, especially after an install.'
        }
        if ($Png) {
            [void]$stdout.GetAwaiter().GetResult()
            $result = ''
        } else {
            $result = $stdout.GetAwaiter().GetResult().Trim()
        }
        $errors = $stderr.GetAwaiter().GetResult()
        if ($process.ExitCode -ne 0) {
            $code = [regex]::Match("$result $errors", '(INSTALL|DELETE)_FAILED_[A-Z_]+').Value
            throw "ADB $($Arguments[0]) failed $code. Verify the selected connection and permissions."
        }
        if ($Png) { return ,$stream.ToArray() }
        return $result
    } finally {
        if ($Png -and $null -ne $stream) { $stream.Dispose() }
        $process.Dispose()
    }
}

function Get-TvField([string] $Value, [string] $Pattern) {
    $found = [regex]::Match($Value, $Pattern)
    if ($found.Success) { return $found.Groups[1].Value }
    return $null
}

function Get-TvComponent([string] $Value) {
    return Get-TvField $Value '(?m)^([\w.]+/[\w.$]+)\s*$'
}

function Get-TvApkHomeMode {
    param([string[]] $Lines)
    $aliases = @($Lines -match '^\s*E: activity-alias\b')
    $homeCategories = @($Lines -match '="android\.intent\.category\.HOME"')
    if ($aliases.Count -ne 1 -or $homeCategories.Count -ne 1) {
        throw 'Unexpected number of HOME declarations. Review the manifest.'
    }
    $indent = $aliases[0].Length - $aliases[0].TrimStart().Length
    $alias = foreach ($line in $Lines[([array]::IndexOf($Lines, $aliases[0]) + 1)..($Lines.Count - 1)]) {
        if ($line.Trim() -and ($line.Length - $line.TrimStart().Length) -le $indent) { break }
        $line
    }
    $block = $alias -join [Environment]::NewLine
    if ($block -cnotmatch ':name\([^)]+\)="dev\.barantv\.HomeEntry"' -or
        $block -cnotmatch ':targetActivity\([^)]+\)="dev\.barantv\.MainActivity"' -or
        $block -cnotmatch '="android\.intent\.category\.HOME"' -or
        $block -cnotmatch '(?m):enabled\([^)]+\)=(true|false)\s*$') {
        throw 'Cannot verify HOME alias. Review the manifest.'
    }
    return $Matches[1] -eq 'true'
}
