# Active Student - Emulator Launcher & APK Updater
$ErrorActionPreference = "Stop"

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$emulator = "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe"
$apk = Join-Path $PSScriptRoot "android-app\ActiveStudent.apk"

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host " Active Student - Updating Emulator App" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

# 1. Check if an emulator is currently running
$devices = (& $adb devices | Where-Object { $_ -match "\bdevice\b" -and $_ -notmatch "List of devices" })

if (-not $devices) {
    Write-Host "[1/4] No active emulator detected. Starting ActiveStudent_API24..." -ForegroundColor Yellow
    Start-Process -FilePath $emulator -ArgumentList "-avd", "ActiveStudent_API24", "-memory", "1536"
    
    Write-Host "Waiting for emulator to initialize..." -ForegroundColor Gray
    & $adb wait-for-device
    
    # Wait for boot completion
    $booted = $false
    for ($i = 0; $i -lt 40; $i++) {
        Start-Sleep -Seconds 2
        $status = (& $adb shell getprop sys.boot_completed 2>$null).Trim()
        if ($status -eq "1") {
            $booted = $true
            break
        }
        Write-Host "." -NoNewline
    }
    Write-Host ""
} else {
    Write-Host "[1/4] Active emulator detected: $devices" -ForegroundColor Green
}

# 2. Completely uninstall stale cached version
Write-Host "[2/4] Uninstalling old cached build to clear stale state..." -ForegroundColor Yellow
& $adb uninstall com.anurag.activestudent 2>$null

# 3. Install fresh build
Write-Host "[3/4] Installing fresh ActiveStudent.apk (with KONKT, Canteen QR Scanner & Poll & Quiz)..." -ForegroundColor Yellow
$installResult = (& $adb install -r $apk)
Write-Host $installResult -ForegroundColor Green

# 4. Launch the updated MainActivity
Write-Host "[4/4] Launching ActiveStudent..." -ForegroundColor Yellow
& $adb shell am start -n com.anurag.activestudent/.MainActivity

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host " SUCCESS! Check your emulator window now." -ForegroundColor Green
Write-Host " Tabs available: KONKT, Poll & Quiz, Tracurrency, Canteen" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

