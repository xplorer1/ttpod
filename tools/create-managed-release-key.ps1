$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$keytool = Join-Path $root '.tools\temurin21\jdk-21.0.12.1+1\bin\keytool.exe'
if (-not (Test-Path -LiteralPath $keytool)) { throw "Portable keytool not found: $keytool" }
$keyDir = Join-Path $env:USERPROFILE '.boomtrack'
$keyPath = Join-Path $keyDir 'boomtrack-release-v2.jks'
$secretPath = Join-Path $keyDir 'boomtrack-release-v2.password.dpapi'
if ((Test-Path -LiteralPath $keyPath) -or (Test-Path -LiteralPath $secretPath)) {
    throw 'The new key or protected password already exists. Refusing to overwrite it.'
}
New-Item -ItemType Directory -Path $keyDir -Force | Out-Null
$random = [byte[]]::new(32)
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($random) } finally { $rng.Dispose() }
$password = [Convert]::ToBase64String($random).TrimEnd('=').Replace('+', '-').Replace('/', '_')
[Array]::Clear($random, 0, $random.Length)
try {
    $env:BOOMTRACK_STORE_PASSWORD = $password
    $env:BOOMTRACK_KEY_PASSWORD = $password
    & $keytool -genkeypair -v -keystore $keyPath -storetype JKS -alias boomtrack `
        -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=boomtrack personal release' `
        -storepass:env BOOMTRACK_STORE_PASSWORD -keypass:env BOOMTRACK_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw 'New key generation failed.' }
    $password | ConvertTo-SecureString -AsPlainText -Force | ConvertFrom-SecureString |
        Set-Content -LiteralPath $secretPath -NoNewline
    Write-Output "NEW_KEY=$keyPath"
    Write-Output "PROTECTED_PASSWORD=$secretPath"
} catch {
    if (-not (Test-Path -LiteralPath $secretPath)) { Remove-Item -LiteralPath $keyPath -ErrorAction SilentlyContinue }
    throw
} finally {
    Remove-Item Env:BOOMTRACK_STORE_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:BOOMTRACK_KEY_PASSWORD -ErrorAction SilentlyContinue
    $password = $null
}
