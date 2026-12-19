[CmdletBinding()]
param([switch]$BuildOnly, [string]$Serial, [switch]$Offline, [switch]$Voice)
$ErrorActionPreference = 'Stop'
function Assert-LumaExit([string]$Task) {
    if ($LASTEXITCODE -ne 0) { throw "$Task failed ($LASTEXITCODE)." }
}
Push-Location $PSScriptRoot
$originalJava = $env:JAVA_HOME
$originalAndroid = $env:ANDROID_HOME
try {
    if (!$env:JAVA_HOME) { $env:JAVA_HOME = [Environment]::GetEnvironmentVariable('JAVA_HOME','Machine') }
    if (!$env:ANDROID_HOME) { $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" }
    $adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
    if (!$BuildOnly) {
        $devices = & $adb devices -l
        Assert-LumaExit 'ADB'
        $devices | Out-Host
        $ready = @($devices | ForEach-Object { if ($_ -match '^(\S+)\s+device\s') { $Matches[1] } })
        if (!$Serial -and $ready.Count -eq 1) { $Serial = $ready[0] }
        if (!$Serial -or $Serial -notin $ready) { throw 'Connect and authorize a phone. Choose one with -Serial <id>.' }
    }
    $tasks = @('--build-cache','--console=plain',':app:testDebugUnitTest',':app:assembleDebug')
    if ($Voice) { $tasks += @(':voice:assembleOnDebug', ':voice:assembleOffDebug') }
    if ($Offline) { $tasks += '--offline' }
    & .\gradlew.bat @tasks
    Assert-LumaExit 'Build or tests'
    $apks = @("$PSScriptRoot\app\build\outputs\apk\debug\app-debug.apk")
    if ($Voice) {
        foreach ($command in @('on','off')) {
            $apks += "$PSScriptRoot\voice\build\outputs\apk\$command\debug\voice-$command-debug.apk"
        }
    }
    foreach ($apk in $apks) {
        & "$env:JAVA_HOME\bin\java.exe" -jar "$env:ANDROID_HOME\build-tools\34.0.0\lib\apksigner.jar" verify $apk
        Assert-LumaExit 'Signature verification'
        Write-Host "Luma debug APK: $apk"
    }
    if (!$BuildOnly) {
        foreach ($apk in $apks) {
            & $adb -s $Serial install -r $apk
            Assert-LumaExit "Install $apk"
        }
        & $adb -s $Serial shell am start -W -n ro.aurasj.luma/.MainActivity
        Assert-LumaExit 'Launch'
        Start-Sleep -Seconds 2
        & $adb -s $Serial shell pidof ro.aurasj.luma
        Assert-LumaExit 'Process check'
    }
} finally {
    $env:JAVA_HOME = $originalJava
    $env:ANDROID_HOME = $originalAndroid
    Pop-Location
}
