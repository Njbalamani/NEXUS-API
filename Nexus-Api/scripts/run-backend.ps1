. (Join-Path $PSScriptRoot "dev-env.ps1")
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$jar = Get-ChildItem -LiteralPath (Join-Path $root "backend\app\target") -Filter "nexusapi.jar" | Select-Object -First 1
if (-not $jar) { throw "nexusapi.jar not found; run scripts\build.ps1 first" }
& java -Xmx384m -Xss512k -XX:+UseSerialGC -XX:MaxMetaspaceSize=256m -XX:ReservedCodeCacheSize=96m -jar $jar.FullName
exit $LASTEXITCODE
