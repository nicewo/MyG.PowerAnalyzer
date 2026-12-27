# Test + APK. claude-runner da bunu kullanir (cikis 0 = tamam, 2 = arac yok).
$jdk = "C:\Program Files\Android\openjdk\jdk-21.0.13.1"
if (-not (Test-Path $jdk)) { Write-Output "JDK 21 yok"; exit 2 }
$env:JAVA_HOME = $jdk
Set-Location $PSScriptRoot
cmd /c "gradlew.bat testDebugUnitTest assembleRelease --console=plain 2>&1" | Select-String '^e:|error:|FAILED|BUILD|AnalizTest|Could not|^>|platforms|build-tools|Test\.kt' | Where-Object { "$_" -notmatch 'UP-TO-DATE|NO-SOURCE|FROM-CACHE' } | Select-Object -Last 30 | ForEach-Object { "$_" }
exit $LASTEXITCODE
