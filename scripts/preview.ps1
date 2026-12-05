param([string]$Device, [string]$Avd = 'Pixel_8')

$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskSdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
if ($env:ANDROID_HOME) { $taskSdk = $env:ANDROID_HOME }
$taskAdb = Join-Path $taskSdk 'platform-tools\adb.exe'
$taskEmulator = Join-Path $taskSdk 'emulator\emulator.exe'
$taskJbr = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'
if (Test-Path -LiteralPath $taskJbr) { $env:JAVA_HOME = $taskJbr }
$env:GRADLE_USER_HOME = Join-Path $env:USERPROFILE '.gradle'
$env:ANDROID_USER_HOME = Join-Path $env:USERPROFILE '.android'
if (-not (Test-Path -LiteralPath $taskAdb)) { throw "Android SDK platform-tools not found at $taskSdk" }

Push-Location $taskRoot
try {
    & .\gradlew.bat :app:assembleDebug --console=plain --no-configuration-cache
    if ($LASTEXITCODE -ne 0) { throw 'APK build failed.' }
    if (-not $Device) {
        $taskOnline = @(& $taskAdb devices | Where-Object { $_ -match '^\S+\s+device$' })
        if ($taskOnline.Count -gt 0) { $Device = ($taskOnline[0] -split '\s+')[0] }
        else {
            $taskAvds = @(& $taskEmulator -list-avds | Where-Object { $_.Trim() -ne '' })
            if ($taskAvds.Count -eq 0) { throw 'No Android Virtual Devices (AVD) found. Create one in Android Studio Device Manager.' }
            if ($Avd -notin $taskAvds) {
                Write-Host "AVD '$Avd' not found; falling back to '$($taskAvds[0])'."
                $Avd = $taskAvds[0]
            }
            Start-Process -FilePath $taskEmulator -ArgumentList '-avd', $Avd, '-memory', '4096', '-no-snapshot-save' -WindowStyle Hidden
            $taskDeadline = (Get-Date).AddSeconds(120)
            do {
                Start-Sleep -Seconds 2
                $taskOnline = @(& $taskAdb devices | Where-Object { $_ -match '^emulator-\d+\s+device$' })
                if ((Get-Date) -gt $taskDeadline) { throw 'Emulator startup timed out.' }
            } until ($taskOnline.Count -gt 0)
            $Device = ($taskOnline[0] -split '\s+')[0]
        }
    }
    $taskDeadline = (Get-Date).AddSeconds(120)
    while (([string](& $taskAdb -s $Device shell getprop sys.boot_completed)).Trim() -ne '1') {
        if ((Get-Date) -gt $taskDeadline) { throw 'Device boot timed out.' }
        Start-Sleep -Seconds 2
    }
    & $taskAdb -s $Device install -r app\build\outputs\apk\debug\app-debug.apk
    if ($LASTEXITCODE -ne 0) { throw 'APK install failed.' }
    & $taskAdb -s $Device reverse tcp:3000 tcp:3000
    if ($LASTEXITCODE -ne 0) { throw 'Could not forward the FoodieGo backend port.' }
    & $taskAdb -s $Device shell input keyevent KEYCODE_WAKEUP
    & $taskAdb -s $Device shell wm dismiss-keyguard
    & $taskAdb -s $Device shell am start -W -S -n com.app.foodiego/.MainActivity
    if ($LASTEXITCODE -ne 0) { throw 'App launch failed.' }
    Write-Host "FoodieGo is running on $Device."
} finally { Pop-Location }
