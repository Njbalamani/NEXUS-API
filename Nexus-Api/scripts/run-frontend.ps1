. (Join-Path $PSScriptRoot "dev-env.ps1")
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$npm = (Get-Command npm.cmd -ErrorAction SilentlyContinue).Source
if (-not $npm) { $npm = "D:\nodejs\npm.cmd" }
& $npm --prefix (Join-Path $root "frontend") run dev
exit $LASTEXITCODE
