# DSH Watch 构建脚本（Windows）
# 用法: .\build.ps1   （可选参数: -Clean 清理后构建）
param(
    [switch]$Clean
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

# 定位工具目录（JDK/SDK/Gradle 等，通常放在项目外的 .tools 目录）
function Find-Tools {
    foreach ($cand in @(
        (Join-Path $root "..\..\..\.tools"),
        (Join-Path $root "..\..\.tools"),
        (Join-Path $root "..\.tools"),
        (Join-Path $root ".tools"),
        (Join-Path $env:USERPROFILE ".tools")
    )) {
        $resolved = [System.IO.Path]::GetFullPath($cand)
        if (Test-Path $resolved) { return $resolved }
    }
    throw "未找到 .tools 目录，请先运行 setup-toolchain.ps1"
}
$tools = Find-Tools

$jdkDir = Get-ChildItem (Join-Path $tools "jdk17") -Directory | Select-Object -First 1
if (-not $jdkDir) { throw "未找到 JDK 17（$tools\jdk17）" }
$env:JAVA_HOME = $jdkDir.FullName
$env:ANDROID_HOME = Join-Path $tools "android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME

# local.properties
$sdkPath = $env:ANDROID_HOME.Replace("\", "\\")
Set-Content -Path (Join-Path $root "local.properties") -Value "sdk.dir=$sdkPath" -Encoding ASCII

$gradle = Join-Path $tools "gradle-8.9\bin\gradle.bat"
if (-not (Test-Path $gradle)) { throw "未找到 Gradle（$gradle）" }

# 沙箱环境下系统临时目录可能不可写，把 Gradle 的家目录与临时目录放到工作区内
$env:GRADLE_USER_HOME = Join-Path $root ".gradle-home"
New-Item -ItemType Directory -Force -Path $env:GRADLE_USER_HOME | Out-Null
$gradleTmp = Join-Path $root ".gradle-tmp"
New-Item -ItemType Directory -Force -Path $gradleTmp | Out-Null

Push-Location $root
try {
    if ($Clean) { & $gradle clean "-Djava.io.tmpdir=$gradleTmp" }
    & $gradle assembleDebug --no-daemon "-Djava.io.tmpdir=$gradleTmp"
    if ($LASTEXITCODE -ne 0) { throw "构建失败（exit $LASTEXITCODE）" }
    $apk = Join-Path $root "app\build\outputs\apk\debug\app-debug.apk"
    if (Test-Path $apk) {
        Write-Host ""
        Write-Host "构建成功: $apk"
        Write-Host ("大小: {0:N1} MB" -f ((Get-Item $apk).Length / 1MB))
    }
} finally {
    Pop-Location
}
