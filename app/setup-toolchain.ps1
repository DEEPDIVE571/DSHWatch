# DSH Watch 工具链安装脚本（Windows，一次性）
# 下载 JDK 17 / Android SDK / Gradle 8.9 到 .tools 目录并配置 SDK 组件。
# 需要 Node.js（本脚本走 Node 下载，规避沙箱/代理下 PowerShell TLS 不可用的问题）。
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

function Find-Tools {
    foreach ($cand in @(
        (Join-Path $root "..\..\.tools"),
        (Join-Path $root "..\.tools"),
        (Join-Path $root ".tools"),
        (Join-Path $env:USERPROFILE ".tools")
    )) {
        $resolved = [System.IO.Path]::GetFullPath($cand)
        if (-not (Test-Path $resolved)) { New-Item -ItemType Directory -Force -Path $resolved | Out-Null }
        return $resolved
    }
}
$tools = Find-Tools
$dl = Join-Path $tools "download.mjs"
if (-not (Test-Path $dl)) { throw "缺少 $dl（下载辅助脚本）" }

function Get-File($url, $out) {
    if (Test-Path $out) { Write-Host "已存在: $out"; return }
    Write-Host "下载 $url"
    node $dl $url $out
    if ($LASTEXITCODE -ne 0) { throw "下载失败: $url" }
}

# 1. JDK 17
Get-File "https://mirrors.huaweicloud.com/openjdk/17.0.2/openjdk-17.0.2_windows-x64_bin.zip" (Join-Path $tools "jdk17.zip")
if (-not (Get-ChildItem (Join-Path $tools "jdk17") -Directory -ErrorAction SilentlyContinue)) {
    Expand-Archive (Join-Path $tools "jdk17.zip") (Join-Path $tools "jdk17") -Force
}

# 2. Android cmdline-tools
Get-File "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip" (Join-Path $tools "cmdline-tools.zip")
if (-not (Test-Path (Join-Path $tools "android-sdk\cmdline-tools"))) {
    Expand-Archive (Join-Path $tools "cmdline-tools.zip") (Join-Path $tools "android-sdk\cmdline-tools-tmp") -Force
    New-Item -ItemType Directory -Force -Path (Join-Path $tools "android-sdk\cmdline-tools") | Out-Null
    Move-Item (Join-Path $tools "android-sdk\cmdline-tools-tmp\cmdline-tools\*") (Join-Path $tools "android-sdk\cmdline-tools") -Force
    Remove-Item (Join-Path $tools "android-sdk\cmdline-tools-tmp") -Recurse -Force
}

# 3. Gradle 8.9
Get-File "https://mirrors.cloud.tencent.com/gradle/gradle-8.9-bin.zip" (Join-Path $tools "gradle-8.9.zip")
if (-not (Test-Path (Join-Path $tools "gradle-8.9"))) {
    Expand-Archive (Join-Path $tools "gradle-8.9.zip") $tools -Force
}

# 4. Android SDK 组件（platform-tools / platforms;android-34 / build-tools;34.0.0）
$sdk = Join-Path $tools "android-sdk"
Get-File "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" (Join-Path $tools "platform-tools.zip")
Get-File "https://dl.google.com/android/repository/platform-34-ext7_r03.zip" (Join-Path $tools "platform-34.zip")
Get-File "https://dl.google.com/android/repository/build-tools_r34-windows.zip" (Join-Path $tools "build-tools-34.zip")

if (-not (Test-Path (Join-Path $sdk "platform-tools"))) {
    Expand-Archive (Join-Path $tools "platform-tools.zip") $sdk -Force
}
if (-not (Test-Path (Join-Path $sdk "platforms\android-34"))) {
    Expand-Archive (Join-Path $tools "platform-34.zip") (Join-Path $sdk "platforms-tmp") -Force
    New-Item -ItemType Directory -Force -Path (Join-Path $sdk "platforms") | Out-Null
    $inner = Get-ChildItem (Join-Path $sdk "platforms-tmp") -Directory | Select-Object -First 1
    Move-Item $inner.FullName (Join-Path $sdk "platforms\android-34") -Force
    Remove-Item (Join-Path $sdk "platforms-tmp") -Recurse -Force
}
if (-not (Test-Path (Join-Path $sdk "build-tools\34.0.0"))) {
    Expand-Archive (Join-Path $tools "build-tools-34.zip") (Join-Path $sdk "build-tools-tmp") -Force
    New-Item -ItemType Directory -Force -Path (Join-Path $sdk "build-tools") | Out-Null
    $inner = Get-ChildItem (Join-Path $sdk "build-tools-tmp") -Directory | Select-Object -First 1
    Move-Item $inner.FullName (Join-Path $sdk "build-tools\34.0.0") -Force
    Remove-Item (Join-Path $sdk "build-tools-tmp") -Recurse -Force
}

# 5. 写入许可证（AGP 构建需要）
$licDir = Join-Path $sdk "licenses"
New-Item -ItemType Directory -Force -Path $licDir | Out-Null
Set-Content -Path (Join-Path $licDir "android-sdk-license") -Value @"
8933bad161af4178b1185d1a37fbf41ea5269c55
d56f5187479451eabf01fb78af6dfcb131a6481e
"@ -Encoding ASCII
Set-Content -Path (Join-Path $licDir "android-sdk-preview-license") -Value "84831b9409646a918e30573bab4c9c91346d8abd" -Encoding ASCII

Write-Host ""
Write-Host "工具链安装完成:"
Write-Host "  JDK    : $tools\jdk17"
Write-Host "  SDK    : $sdk"
Write-Host "  Gradle : $tools\gradle-8.9"
Write-Host "接下来运行 .\build.ps1 构建 APK。"
