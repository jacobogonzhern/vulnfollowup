[CmdletBinding()]
param([switch]$RunDeviceTests)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$evidence = Join-Path $PSScriptRoot '..\docs\evidencias\C01'
New-Item -ItemType Directory -Path $evidence -Force | Out-Null
$studioJdk = 'C:\Program Files\Android\Android Studio\jbr'
if (!$env:JAVA_HOME -and (Test-Path -LiteralPath "$studioJdk\bin\java.exe")) {
    $env:JAVA_HOME = $studioJdk
}
$started = Get-Date -Format o
"Started: $started" | Set-Content -LiteralPath "$evidence\verification-status.txt" -Encoding utf8
function Invoke-GradleCheck([string[]]$Tasks, [string]$LogName) {
    & .\gradlew.bat --no-daemon @Tasks 2>&1 | Tee-Object -FilePath (Join-Path $evidence $LogName)
    if ($LASTEXITCODE -ne 0) {
        "FAILED: $LogName" | Add-Content -LiteralPath "$evidence\verification-status.txt"
        throw "Gradle failed. See ../docs/evidencias/C01/$LogName. Do not close C01."
    }
}
Invoke-GradleCheck -Tasks @(':app:assembleDebug', ':app:testDebugUnitTest', ':app:lintDebug', ':app:assembleDebugAndroidTest') -LogName 'build-tests-lint.log'
"PASS: debug build, unit tests, lint and test APK" | Add-Content -LiteralPath "$evidence\verification-status.txt"
$unitResults = Join-Path $PSScriptRoot 'app\build\test-results\testDebugUnitTest'
if (Test-Path -LiteralPath $unitResults) {
    Copy-Item -LiteralPath $unitResults -Destination "$evidence\unit-test-results" -Recurse -Force
}
$lintReport = Join-Path $PSScriptRoot 'app\build\reports\lint-results-debug.html'
if (Test-Path -LiteralPath $lintReport) { Copy-Item -LiteralPath $lintReport -Destination $evidence -Force }
if ($RunDeviceTests) {
    $sdk = $env:ANDROID_HOME
    if (!$sdk) { $sdk = $env:ANDROID_SDK_ROOT }
    $localSettings = Join-Path $PSScriptRoot 'local.properties'
    if (!$sdk -and (Test-Path -LiteralPath $localSettings)) {
        $sdkLine = Get-Content -LiteralPath $localSettings | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($sdkLine) { $sdk = $sdkLine.Substring(8).Replace('\:', ':').Replace('\\', '\') }
    }
    if (!$sdk) { throw 'Set ANDROID_HOME or configure sdk.dir in local.properties.' }
    $adb = Join-Path $sdk 'platform-tools\adb.exe'
    $devices = @(& $adb devices | Where-Object { $_ -match '^\S+\s+device$' })
    if ($devices.Count -ne 1) {
        throw 'Start one emulator or connect one authorized phone, then rerun with -RunDeviceTests.'
    }
    $serial = ($devices[0] -split '\s+')[0]
    & $adb -s $serial shell getprop ro.product.model | Set-Content -LiteralPath "$evidence\device.txt"
    & $adb -s $serial shell getprop ro.build.version.sdk | Add-Content -LiteralPath "$evidence\device.txt"
    Invoke-GradleCheck -Tasks @(':app:connectedDebugAndroidTest') -LogName 'device-tests.log'
    $instrumentedResults = Join-Path $PSScriptRoot 'app\build\outputs\androidTest-results\connected'
    if (Test-Path -LiteralPath $instrumentedResults) {
        Copy-Item -LiteralPath $instrumentedResults -Destination "$evidence\device-test-results" -Recurse -Force
    }
    foreach ($name in @('c01-home.png', 'c01-about.png')) {
        & $adb -s $serial pull "/sdcard/Android/data/com.vulnfollowup.android/files/$name" (Join-Path $evidence $name)
        if ($LASTEXITCODE -ne 0) { throw "Tests passed but screenshot $name could not be retrieved." }
    }
    "PASS: device tests and screenshots" | Add-Content -LiteralPath "$evidence\verification-status.txt"
    & $adb -s $serial shell am start -W -n com.vulnfollowup.android/.MainActivity | Set-Content -LiteralPath "$evidence\launch.txt"
} else {
    'PENDING: device tests, real launch and screenshots. Rerun with -RunDeviceTests.' | Add-Content -LiteralPath "$evidence\verification-status.txt"
}
# Busco también la ubicación utilizada por la ejecución desde Android Studio.
$apkPath = 'app\build\outputs\apk\debug\app-debug.apk'
if (!(Test-Path -LiteralPath $apkPath)) { $apkPath = 'app\build\intermediates\apk\debug\app-debug.apk' }
Get-FileHash -LiteralPath $apkPath -Algorithm SHA256 |
    Format-List | Out-File -FilePath "$evidence\apk-sha256.txt" -Encoding utf8
"Finished: $(Get-Date -Format o)" | Add-Content -LiteralPath "$evidence\verification-status.txt"
Write-Host 'Evidence saved in ../docs/evidencias/C01. Review the status file before closing #26.'
