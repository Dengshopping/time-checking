# 时间查看器

## 网页版
直接用浏览器打开 `index.html`：显示年月日、星期和时分秒，可切换数字/指针时钟、12/24 小时制、深色/浅色主题，支持全屏。

## Windows 11 时钟壁纸（`windows/ClockWallpaper`）
把时钟变成桌面壁纸（显示在桌面图标后面），多显示器时每块屏幕都会显示。

**使用方法**
1. 双击 `ClockWallpaper.exe`（无需安装，自带运行库）。首次运行如果出现 SmartScreen 提示，点"更多信息" → "仍要运行"。
2. 任务栏右下角会出现时钟托盘图标：
   - 左键单击：在数字时钟 / 指针时钟之间切换
   - 右键：显示样式、12 小时制、深色/浅色主题、暂时隐藏、开机自动启动、退出
3. 退出后会自动恢复原来的系统壁纸。

设置保存在 `%LOCALAPPDATA%\ClockWallpaper\settings.json`。

**自己编译**（需要 .NET 8 SDK）
```
dotnet publish windows/ClockWallpaper/ClockWallpaper.csproj -c Release -o publish
```
推送代码后，GitHub Actions 也会在 Windows 上自动编译，在 Actions 页面的 `ClockWallpaper-win-x64` 中下载 exe。

需要 Microsoft Edge WebView2 运行库（Windows 11 自带）。

## 安卓版（`android/`）
支持 Android 5.0 及以上（包括 arm64 手机和平板），纯 Java 实现，不含原生代码，任何 CPU 架构都能运行。

- **时钟界面**：打开 App 即为全屏时钟（不自动熄屏），点屏幕显示/隐藏按钮：数字/指针时钟、12/24 小时、深色/浅色、设为壁纸。
- **动态壁纸**：点"设为壁纸"后在系统页面确认，可选主屏幕和/或锁屏。App 里改的样式会同步到壁纸。
- 壁纸只在可见时每秒刷新，被其他应用遮住时停止，以节省电量。

**安装**：把 `ClockWallpaper.apk` 传到手机上打开，按提示允许"安装未知应用"。

**自己编译**（Ubuntu/Debian，不需要 Android Studio）：
```
sudo apt install aapt dalvik-exchange zipalign apksigner android-sdk-platform-23 default-jdk
android/build.sh
```
首次编译会在 `~/.android/clockwallpaper.jks` 生成签名密钥，以后要覆盖更新 App 必须使用同一个密钥。
