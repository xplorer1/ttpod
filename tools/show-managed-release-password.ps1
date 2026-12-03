$ErrorActionPreference = 'Stop'
$secretPath = Join-Path $env:USERPROFILE '.boomtrack\boomtrack-release-v2.password.dpapi'
if (-not (Test-Path -LiteralPath $secretPath)) { throw "Protected password not found: $secretPath" }
$secure = Get-Content -LiteralPath $secretPath -Raw | ConvertTo-SecureString
$pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    Write-Output ([Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer))
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    $secure.Dispose()
}
