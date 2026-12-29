#requires -Version 7.2
# Offline viewer for one reviewed run. No screen capture or browser launch.
[CmdletBinding()]
param(
    [Parameter(Mandatory)] [ValidatePattern('^[A-Za-z0-9][A-Za-z0-9_-]{0,63}$')] [string] $RunId
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$run = Join-Path $root "captures\$RunId"
if (!(Test-Path -LiteralPath $run -PathType Container)) { throw 'Missing capture directory.' }

$files = '01_home','02_all_apps','03_search','04_app_management','05_settings','06_recovery'
$panes = foreach ($screen in $files) {
    $reference = Join-Path $root "docs\ui-design\launcher\$screen.png"
    $capture = Join-Path $run "$screen.png"
    foreach ($file in $reference, $capture) {
        if (!(Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing $file" }
        $stream = [IO.File]::OpenRead($file)
        try {
            $bytes = [byte[]]::new(24)
            if ($stream.Read($bytes, 0, 24) -ne 24 -or
                [BitConverter]::ToString($bytes,0,8) -ne '89-50-4E-47-0D-0A-1A-0A') {
                throw "Expected PNG for $screen"
            }
            $width = [Net.IPAddress]::NetworkToHostOrder([BitConverter]::ToInt32($bytes,16))
            $height = [Net.IPAddress]::NetworkToHostOrder([BitConverter]::ToInt32($bytes,20))
            if ($width -le 0 -or $height -le 0 -or [Math]::Abs($width / $height - 16/9) -gt .01) {
                throw "Expected full landscape frame for $screen"
            }
        } finally { $stream.Dispose() }
    }
    @"
<section>
<h2>$($screen.Replace('_', ' '))</h2>
<div><figure><figcaption>Approved design</figcaption>
<img alt="$screen reference" src="../../docs/ui-design/launcher/$screen.png"></figure>
<figure><figcaption>Device · $width × $height</figcaption>
<img alt="$screen device" src="$screen.png"></figure></div>
</section>
"@
}
$out = Join-Path $run 'comparison.html'
@"
<!doctype html><html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>BaranTV · $RunId</title>
<style>
body{font:16px system-ui;margin:2vw;background:#050e19;color:#f4f7fa}
h1{font-size:1.35rem} h2{color:#00ddeb;font-size:1.1rem;text-transform:capitalize}
section{margin:2rem 0;break-inside:avoid}div{display:grid;grid-template-columns:1fr 1fr;gap:1vw}
figure{margin:0}figcaption{margin-bottom:.5em;color:#bac6d2}
img{display:block;width:100%;aspect-ratio:16/9;object-fit:contain}
</style>
<h1>BaranTV · $RunId</h1>
$($panes -join [Environment]::NewLine)
</html>
"@ | Set-Content -LiteralPath $out -Encoding utf8
$out
