Write-Host "Building PyVakitci Android APK..." -ForegroundColor Cyan
Set-Location -Path $PSScriptRoot
$env:GRADLE_USER_HOME = "C:\Users\Rahman\source\apps\_cache\gradle"
$env:JAVA_HOME        = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME     = "C:\Users\Rahman\AppData\Local\Android\Sdk"

.\gradlew.bat assembleRelease

if ($LASTEXITCODE -ne 0) {
    Write-Host "`n==========================================" -ForegroundColor Red
    Write-Host "[ERROR] Gradle build failed!" -ForegroundColor Red
    Write-Host "==========================================" -ForegroundColor Red
    Write-Host "`nPress any key to exit..."
    $null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
    exit $LASTEXITCODE
}

$apkPath = "app\build\outputs\apk\release\app-release.apk"
$releaseDir = Join-Path (Split-Path -Parent $PSScriptRoot) "release"
New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null
$destPath = Join-Path $releaseDir "com.rahmanyazgan.pyvakitci.apk"

if (Test-Path $apkPath) {
    Copy-Item -Path $apkPath -Destination $destPath -Force
    Write-Host "`n==========================================" -ForegroundColor Cyan
    Write-Host "[SUCCESS] APK created successfully!" -ForegroundColor Green
    Write-Host "File: $destPath" -ForegroundColor Yellow
    Write-Host "==========================================" -ForegroundColor Cyan

    # Automatic WhatsApp Delivery
    $sendScript = "$PSScriptRoot\scripts\send_whatsapp.py"
    if (Test-Path $sendScript) {
        Write-Host "`n[WHATSAPP] Sending APK via WhatsApp (@rahmanyazgan)..." -ForegroundColor Cyan
        C:\Python314\python.exe "$sendScript" "$destPath" "@rahmanyazgan"
    }
} else {
    Write-Host "`n==========================================" -ForegroundColor Red
    Write-Host "[ERROR] APK file not found: $apkPath" -ForegroundColor Red
    Write-Host "==========================================" -ForegroundColor Red
}

Write-Host "`nDone."
