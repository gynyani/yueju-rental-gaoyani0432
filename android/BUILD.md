# 悦居安卓 APP 构建说明

> 高亚妮｜24001010432｜2026-11-27

## 1. 工程结构

```text
android/
├─ app/src/main/
│  ├─ AndroidManifest.xml          # 包名 com.yueju.app，minSdk 24，targetSdk 34
│  ├─ java/com/yueju/app/MainActivity.java
│  ├─ res/drawable/ic_launcher.png
│  └─ assets/web/                  # 与 web/ 同步的离线页面与资源
├─ build/                          # 手工构建产物、签名证书
└─ BUILD.md
```

APP 不是另写一套原生页面，而是 `MainActivity` + `WebView` 加载：

```text
file:///android_asset/web/index.html?api=<后端地址>&city=dalian
```

WebView 已开启 JavaScript、DOM Storage、文件选择器、混合内容、本地文件访问。顶部原生栏的“服务器”可设置：

- Android 模拟器：`http://10.0.2.2:8080/api`
- 真机：`http://<电脑局域网 IP>:8080/api`，手机与电脑同一 Wi-Fi

网页与 APP 共用 `POST /api/ai/vision/analyze`，APP 内不另写识别逻辑。

## 2. 同步网页资源

只打包实际运行需要的资源，避免把候选图库和猫图带进 APK：

```powershell
$src='E:\hight  page\大作业\web'
$dst='E:\hight  page\大作业\android\app\src\main\assets\web'
if(Test-Path $dst){ Remove-Item -LiteralPath $dst -Recurse -Force }
New-Item -ItemType Directory -Path $dst | Out-Null
Copy-Item "$src\*.html" $dst
Copy-Item "$src\css" $dst -Recurse
Copy-Item "$src\js" $dst -Recurse

New-Item -ItemType Directory -Path "$dst\assets\images\listings" -Force | Out-Null
New-Item -ItemType Directory -Path "$dst\assets\images\cities-final" -Force | Out-Null
New-Item -ItemType Directory -Path "$dst\assets\images\rooms" -Force | Out-Null

Get-ChildItem "$src\assets\images" -File | Copy-Item -Destination "$dst\assets\images"
Get-ChildItem "$src\assets\images\cities-final" -File | Copy-Item -Destination "$dst\assets\images\cities-final"

$used=Get-Content 'E:\hight  page\大作业\server\src\main\resources\data\room-images.txt'
foreach($f in $used){ Copy-Item "$src\assets\images\listings\$f" "$dst\assets\images\listings" }
Copy-Item "$src\assets\images\listings\listing-001.jpg" "$dst\assets\images\listings"
Copy-Item "$src\assets\images\listings\credits.json" "$dst\assets\images\listings"
Copy-Item "$src\assets\images\rooms\room-026.jpg" "$dst\assets\images\rooms"
```

同步后 `assets/web` 约 22.7 MB、270 个文件；其中房源图 156 张（155 张在用 + `listing-001` 样例）、城市图 36 张。

## 3. 构建 APK

```powershell
powershell -ExecutionPolicy Bypass -File 'E:\hight  page\大作业\scripts\build-apk.ps1'
```

脚本做四件事：

1. 把 `res`、`assets`、Manifest、Java 复制到 `%TEMP%\yueju-apk-build`（aapt2 对含空格/中文的工程路径兼容性差）。
2. `aapt2 compile` + `aapt2 link` 生成基础 APK。
3. `javac` + `d8` + `jar` 合并 `classes.dex`，`zipalign` 对齐。
4. `apksigner` 使用 `android/build/yueju-release-v2.keystore` 签名，输出根目录 APK。

关键点：`aapt2 link` 在 Windows 上会把 `-A` 资源写成反斜杠路径，导致 `file:///android_asset/web/index.html` 找不到文件。脚本因此不用 `-A`，而是在链接后用 `System.IO.Compression.ZipArchive` 以正斜杠 `assets/web/...` 写入资源，再对齐签名。

## 4. 验证

```powershell
$apk='E:\hight  page\大作业\yueju-android-24001010432.apk'
& 'C:\Users\12836\AppData\Local\Android\Sdk\build-tools\34.0.0\aapt2.exe' dump badging $apk | Select-Object -First 5
& 'C:\Users\12836\AppData\Local\Android\Sdk\build-tools\34.0.0\apksigner.bat' verify --verbose $apk
```

预期：

- `package: name='com.yueju.app' versionCode='2' versionName='1.1.0'`
- `sdkVersion:'24'`、`targetSdkVersion:'34'`
- `Verifies`、v2/v3 scheme 为 `true`
- APK 内 `assets/web/index.html`、`assets/web/js/catalog.js`、`assets/web/assets/images/listings/listing-140.jpg` 均存在，路径使用 `/`

## 5. 当前限制

本机没有 `adb` / Android 模拟器，因此本轮完成的是编译、签名、APK 内资源路径与 Manifest 校验；未做真机安装截图。真机演示前请确认手机与电脑在同一 Wi-Fi，并允许明文 HTTP。
