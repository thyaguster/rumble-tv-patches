param(
    [Parameter(Mandatory = $true)][string]$Apk,
    [Parameter(Mandatory = $true)][string]$Serial,
    [ValidateSet('FeedFilterProbe','FilterRulesProbe')][string]$Probe = 'FeedFilterProbe'
)
$ErrorActionPreference = 'Stop'
if (!$env:JAVA_HOME -or !$env:ANDROID_HOME) { throw 'Set JAVA_HOME (21+) and ANDROID_HOME first' }
$apkPath = (Resolve-Path -LiteralPath $Apk).Path
$testDir = Join-Path $PSScriptRoot 'build/feed-filter-art'
New-Item -ItemType Directory "$testDir/classes", "$testDir/dex" -Force | Out-Null
$java = Join-Path $env:JAVA_HOME 'bin/java.exe'
$android = Join-Path $env:ANDROID_HOME 'platforms/android-36/android.jar'
$d8 = Join-Path $env:ANDROID_HOME 'build-tools/36.0.0/lib/d8.jar'
$adb = Join-Path $env:ANDROID_HOME 'platform-tools/adb.exe'
function Check-Exit([string]$Step) { if ($LASTEXITCODE -ne 0) { throw "$Step failed: $LASTEXITCODE" } }
& "$env:JAVA_HOME/bin/javac.exe" --release 8 -Xlint:-options -cp $android -d "$testDir/classes" "$PSScriptRoot/tests/$Probe.java"
Check-Exit 'javac'
$classes=@(Get-ChildItem "$testDir/classes" -Filter "$Probe*.class" | ForEach-Object FullName)
& $java -cp $d8 com.android.tools.r8.D8 --min-api 24 --lib $android --output "$testDir/dex" @classes
Check-Exit 'D8'
& "$env:JAVA_HOME/bin/jar.exe" cf "$testDir/probe.jar" -C "$testDir/dex" classes.dex
Check-Exit 'jar'
# Does not install/launch the app or change its data. Run only on a development emulator.
& $adb -s $Serial push "$testDir/probe.jar" /data/local/tmp/rumble-feed-probe.jar
Check-Exit 'push probe'
& $adb -s $Serial push $apkPath /data/local/tmp/rumble-feed-test.apk
Check-Exit 'push APK'
& $adb -s $Serial shell "mkdir -p /data/local/tmp/rumble-feed-cache && chmod 444 /data/local/tmp/rumble-feed-test.apk /data/local/tmp/rumble-feed-probe.jar && CLASSPATH=/data/local/tmp/rumble-feed-probe.jar app_process /system/bin $Probe /data/local/tmp/rumble-feed-test.apk /data/local/tmp/rumble-feed-cache"
Check-Exit 'ART probe'
