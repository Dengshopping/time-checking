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
