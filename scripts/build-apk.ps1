# 悦居安卓 APK 构建脚本（无 Gradle，直接调用 Android SDK 命令行工具）
# 姓名：高亚妮 | 学号：24001010432
# 说明：aapt2 对含空格/中文的工程路径兼容性差，因此统一复制到临时 ASCII 目录后构建。
param(
    [string]$OutApk = "E:\hight  page\大作业\yueju-android-24001010432.apk"
)

$ErrorActionPreference = "Stop"
$root = "E:\hight  page\大作业"
$android = Join-Path $root "android"
$sdk = "C:\Users\12836\AppData\Local\Android\Sdk"
$bt = Join-Path $sdk "build-tools\34.0.0"
$platform = Join-Path $sdk "platforms\android-34\android.jar"
$javaHome = "C:\Program Files\Java\jdk1.8.0_161"
$jbr = "E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\jbr"
$javac = Join-Path $javaHome "bin\javac.exe"
$jar = Join-Path $javaHome "bin\jar.exe"
$keytool = Join-Path $javaHome "bin\keytool.exe"
$aapt2 = Join-Path $bt "aapt2.exe"
$d8 = Join-Path $bt "d8.bat"
$zipalign = Join-Path $bt "zipalign.exe"
$apksigner = Join-Path $bt "apksigner.bat"
$storePass = "yueju2026"
$env:JAVA_HOME = $jbr
$env:PATH = "$jbr\bin;$javaHome\bin;$env:PATH"

foreach ($tool in @($javac, $jar, $keytool, $aapt2, $d8, $zipalign, $apksigner, $platform)) {
    if (-not (Test-Path $tool)) { throw "缺少构建工具：$tool" }
}

$stage = "C:\Users\12836\AppData\Local\Temp\yueju-apk-build"
if (Test-Path $stage) { Remove-Item -LiteralPath $stage -Recurse -Force }
New-Item -ItemType Directory -Path "$stage\java\com\yueju\app" -Force | Out-Null
New-Item -ItemType Directory -Path "$stage\classes" -Force | Out-Null
New-Item -ItemType Directory -Path "$stage\dex" -Force | Out-Null
New-Item -ItemType Directory -Path "$stage\gen" -Force | Out-Null
Copy-Item (Join-Path $android "app\src\main\res") "$stage\res" -Recurse
Copy-Item (Join-Path $android "app\src\main\assets") "$stage\assets" -Recurse
Copy-Item (Join-Path $android "app\src\main\AndroidManifest.xml") "$stage\AndroidManifest.xml"
Copy-Item (Join-Path $android "app\src\main\java\com\yueju\app\MainActivity.java") "$stage\java\com\yueju\app\MainActivity.java"

Write-Host "[1/7] 编译资源"
& $aapt2 compile --dir "$stage\res" -o "$stage\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile 失败" }

Write-Host "[2/7] 链接资源"
& $aapt2 link -o "$stage\unsigned.apk" -I $platform --manifest "$stage\AndroidManifest.xml" `
    --java "$stage\gen" --min-sdk-version 24 --target-sdk-version 34 `
    --version-code 4 --version-name 1.3.0 "$stage\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link 失败" }

Write-Host "[2/7] 写入 assets（统一使用正斜杠路径）"
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$stage\unsigned.apk", [System.IO.Compression.ZipArchiveMode]::Update)
try {
    foreach ($file in Get-ChildItem "$stage\assets" -Recurse -File) {
        $relative = $file.FullName.Substring("$stage\assets".Length).TrimStart('\').Replace('\', '/')
        $entry = $zip.CreateEntry("assets/$relative", [System.IO.Compression.CompressionLevel]::Optimal)
        $out = $entry.Open()
        $in = [System.IO.File]::OpenRead($file.FullName)
        try { $in.CopyTo($out) } finally { $in.Dispose(); $out.Dispose() }
    }
} finally {
    $zip.Dispose()
}

Write-Host "[3/7] 编译 Java"
& $javac -source 8 -target 8 -encoding UTF-8 -classpath $platform -d "$stage\classes" `
    "$stage\java\com\yueju\app\MainActivity.java" "$stage\gen\com\yueju\app\R.java"
if ($LASTEXITCODE -ne 0) { throw "javac 失败" }

Write-Host "[4/7] 生成 dex"
& $jar cf "$stage\classes.jar" -C "$stage\classes" .
if ($LASTEXITCODE -ne 0) { throw "打包 classes.jar 失败" }
& $d8 --lib $platform --min-api 24 --output "$stage\dex" "$stage\classes.jar"
if ($LASTEXITCODE -ne 0) { throw "d8 失败" }

Write-Host "[5/7] 合并 dex"
& $jar uf "$stage\unsigned.apk" -C "$stage\dex" classes.dex
if ($LASTEXITCODE -ne 0) { throw "jar 合并 dex 失败" }

Write-Host "[6/7] 对齐"
& $zipalign -f 4 "$stage\unsigned.apk" "$stage\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign 失败" }

$keystore = Join-Path $android "build\yueju-release-v2.keystore"
if (-not (Test-Path $keystore)) {
    Write-Host "[7/7] 生成签名证书"
    & $keytool -genkeypair -keystore $keystore -alias yueju -keyalg RSA -keysize 2048 -validity 3650 `
        -storepass $storePass -keypass $storePass `
        -dname "CN=Gao Yani, OU=Student, O=Dalian Neusoft University, L=Dalian, ST=Liaoning, C=CN"
    if ($LASTEXITCODE -ne 0) { throw "keytool 失败" }
}

Write-Host "[7/7] 签名 APK"
$signed = Join-Path $stage "yueju-android-signed.apk"
& $apksigner sign --ks $keystore --ks-key-alias yueju --ks-pass "pass:$storePass" --key-pass "pass:$storePass" --out $signed "$stage\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner 失败" }

Copy-Item $signed $OutApk -Force
& $apksigner verify --verbose $OutApk | Select-Object -First 8
$size = (Get-Item $OutApk).Length
Write-Host ("APK 完成：{0}  {1:N1} MB" -f $OutApk, ($size / 1MB))

