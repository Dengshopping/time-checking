using System.Text;
using static ClockWallpaper.NativeMethods;

namespace ClockWallpaper;

/// <summary>
/// 把窗口放到"桌面图标后面、系统壁纸前面"，这样它看起来就是壁纸。
/// 同时支持 Windows 10 / 早期 Windows 11 和 Windows 11 24H2 及以后的桌面结构。
/// </summary>
internal static class Desktop
{
    public sealed record Host(IntPtr Parent, IntPtr InsertAfter, bool IsRaisedDesktop);

    public static Host FindHost()
    {
        IntPtr progman = FindWindow("Progman", null);

        // 让资源管理器在桌面图标后面创建一个 WorkerW 窗口（动态壁纸软件通用做法）
        SendMessageTimeout(progman, 0x052C, new IntPtr(0xD), new IntPtr(0x1), SMTO_NORMAL, 1000, out _);
        SendMessageTimeout(progman, 0x052C, IntPtr.Zero, IntPtr.Zero, SMTO_NORMAL, 1000, out _);

        // Windows 11 24H2+：桌面图标(SHELLDLL_DefView) 和 WorkerW 都是 Progman 的子窗口。
        // 我们的窗口要成为 Progman 的子窗口，并排在图标下面、WorkerW 上面。
        IntPtr defView = FindWindowEx(progman, IntPtr.Zero, "SHELLDLL_DefView", null);
        IntPtr childWorkerW = FindWindowEx(progman, IntPtr.Zero, "WorkerW", null);
        if (defView != IntPtr.Zero && childWorkerW != IntPtr.Zero)
            return new Host(progman, defView, true);

        // 旧结构：找到包含桌面图标的顶层 WorkerW，它后面的那个 WorkerW 就是壁纸层。
        IntPtr workerW = IntPtr.Zero;
        EnumWindows((top, _) =>
        {
            if (FindWindowEx(top, IntPtr.Zero, "SHELLDLL_DefView", null) != IntPtr.Zero)
                workerW = FindWindowEx(IntPtr.Zero, top, "WorkerW", null);
            return true;
        }, IntPtr.Zero);

        if (workerW != IntPtr.Zero)
            return new Host(workerW, IntPtr.Zero, false);

        // 兜底：直接放进 Progman
        return new Host(progman, defView, defView != IntPtr.Zero);
    }

    /// <summary>把 form 嵌入桌面，并铺满 screenBounds（屏幕坐标）。</summary>
    public static void Attach(Form form, Host host, Rectangle screenBounds)
    {
        IntPtr h = form.Handle;

        long style = GetWindowLongPtr(h, GWL_STYLE).ToInt64();
        style &= ~(WS_POPUP | WS_CAPTION | WS_THICKFRAME);
        style |= WS_CHILD;
        SetWindowLongPtr(h, GWL_STYLE, new IntPtr(style));

        long ex = GetWindowLongPtr(h, GWL_EXSTYLE).ToInt64();
        ex &= ~WS_EX_APPWINDOW;
        ex |= WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE;
        if (host.IsRaisedDesktop) ex |= WS_EX_LAYERED; // 24H2 的 Progman 只合成分层子窗口
        SetWindowLongPtr(h, GWL_EXSTYLE, new IntPtr(ex));
        if (host.IsRaisedDesktop)
            SetLayeredWindowAttributes(h, 0, 255, LWA_ALPHA);

        SetParent(h, host.Parent);

        // 屏幕坐标 -> 父窗口客户区坐标
        var r = new RECT
        {
            Left = screenBounds.Left, Top = screenBounds.Top,
            Right = screenBounds.Right, Bottom = screenBounds.Bottom
        };
        MapWindowPoints(IntPtr.Zero, host.Parent, ref r, 2);

        SetWindowPos(h, host.InsertAfter, r.Left, r.Top, r.Right - r.Left, r.Bottom - r.Top,
            SWP_NOACTIVATE | SWP_SHOWWINDOW | SWP_FRAMECHANGED);
    }

    /// <summary>重新设置一次当前壁纸，让系统重绘，去掉退出后残留的时钟画面。</summary>
    public static void RefreshSystemWallpaper()
    {
        var sb = new StringBuilder(520);
        string? path = SystemParametersInfo(SPI_GETDESKWALLPAPER, (uint)sb.Capacity, sb, 0) ? sb.ToString() : null;
        SystemParametersInfo(SPI_SETDESKWALLPAPER, 0, string.IsNullOrEmpty(path) ? null : path, SPIF_UPDATEINIFILE);
    }
}
