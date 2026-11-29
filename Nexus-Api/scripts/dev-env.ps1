$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$env:JAVA_HOME = "D:\java programs"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:MAVEN_USER_HOME = Join-Path $root ".m2"
$env:TEMP = Join-Path $root ".tmp"
$env:TMP = $env:TEMP
$env:TMPDIR = $env:TEMP
New-Item -ItemType Directory -Force -Path $env:TEMP | Out-Null
$env:MAVEN_OPTS = "-Xmx512m -XX:+UseSerialGC -XX:MaxMetaspaceSize=384m -XX:ReservedCodeCacheSize=96m -XX:TieredStopAtLevel=1 -Djava.io.tmpdir=$env:TEMP"
$env:JAVA_TOOL_OPTIONS = "-Xss512k -XX:+UseSerialGC -XX:MaxMetaspaceSize=256m -XX:ReservedCodeCacheSize=96m -Djava.io.tmpdir=$env:TEMP"
