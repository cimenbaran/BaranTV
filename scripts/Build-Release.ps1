#requires -Version 7.2
# Local signing on Windows. Never print the password or pass it on the command line.
[CmdletBinding()]
param([switch] $InitializeKey, [switch] $EnableHome)
$ErrorActionPreference = 'Stop'
if (!$IsWindows) { throw 'This signing helper requires Windows DPAPI.' }
if (!$env:JAVA_HOME) { throw 'Set JAVA_HOME to the JDK 17 installation.' }
if ($env:BARANTV_SIGNING_PASSWORD) { throw 'Remove any inherited signing environment before using the local vault.' }
Push-Location (Join-Path $PSScriptRoot '..')
try {
    $key = 'private/barantv.p12'
    $secret = 'private/barantv.dpapi'
    if ($InitializeKey) {
        if ((Test-Path $key) -or (Test-Path $secret)) { throw 'Signing files exist. This script never replaces them.' }
        New-Item -ItemType Directory -Path 'private' -Force | Out-Null
        $env:BARANTV_SIGNING_PASSWORD = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
        ConvertTo-SecureString $env:BARANTV_SIGNING_PASSWORD -AsPlainText -Force |
            ConvertFrom-SecureString | Set-Content -LiteralPath $secret -Encoding ascii
        & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -keystore $key -storetype PKCS12 -alias barantv `
            -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=BaranTV' -storepass:env BARANTV_SIGNING_PASSWORD
        if ($LASTEXITCODE) { throw 'Key creation failed. Inspect private/ before continuing.' }
    } else {
        if (!(Test-Path $key) -or !(Test-Path $secret)) { throw 'Restore private signing files, or use -InitializeKey for a new installation.' }
        $password = Get-Content -LiteralPath $secret | ConvertTo-SecureString
        $env:BARANTV_SIGNING_PASSWORD = [Net.NetworkCredential]::new('', $password).Password
    }
    $candidate = $EnableHome.IsPresent.ToString().ToLowerInvariant()
    & .\gradlew.bat --console=plain ":app:assembleRelease" "-PenableHome=$candidate"
    if ($LASTEXITCODE) { throw 'Release build failed.' }
    $apk = 'app/build/outputs/apk/release/app-release.apk'
    $sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
    & "$env:JAVA_HOME\bin\java.exe" -jar "$sdk\build-tools\35.0.0\lib\apksigner.jar" verify --verbose $apk
    if ($LASTEXITCODE) { throw 'Signature check failed.' }
    Get-FileHash -LiteralPath $apk -Algorithm SHA256
} finally {
    Remove-Item Env:BARANTV_SIGNING_PASSWORD -ErrorAction SilentlyContinue
    Pop-Location
}
