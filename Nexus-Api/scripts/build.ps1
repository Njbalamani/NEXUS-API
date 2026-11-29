. (Join-Path $PSScriptRoot "dev-env.ps1")
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
& (Join-Path $root "mvnw.cmd") clean package
if (-not $?) { exit $LASTEXITCODE }
$npm = (Get-Command npm.cmd -ErrorAction SilentlyContinue).Source
if (-not $npm) { $npm = "D:\nodejs\npm.cmd" }
& $npm --prefix (Join-Path $root "frontend") install --no-audit --no-fund
if (-not $?) { exit $LASTEXITCODE }
& $npm --prefix (Join-Path $root "frontend") run build
if (-not $?) { exit $LASTEXITCODE }
& $npm --prefix (Join-Path $root "frontend") test
exit $LASTEXITCODE
