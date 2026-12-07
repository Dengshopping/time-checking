using System.Reflection;

namespace ClockWallpaper;

internal static class Program
{
    public static string WebDir { get; } = Path.Combine(Settings.DataDir, "web");

    [STAThread]
    private static void Main()
    {
        using var mutex = new Mutex(true, @"Local\ClockWallpaper.SingleInstance", out bool first);
        if (!first)
        {
            MessageBox.Show("时钟壁纸已经在运行了，请在任务栏右下角的托盘图标里操作。", "时钟壁纸",
                MessageBoxButtons.OK, MessageBoxIcon.Information);
            return;
        }

        ApplicationConfiguration.Initialize();
        ExtractWebFiles();
        Application.Run(new TrayApp());
    }

    /// <summary>把内嵌的时钟网页释放到本地文件夹，供 WebView2 加载。</summary>
    private static void ExtractWebFiles()
    {
        Directory.CreateDirectory(WebDir);
        using var src = Assembly.GetExecutingAssembly().GetManifestResourceStream("index.html")!;
        using var dst = File.Create(Path.Combine(WebDir, "index.html"));
        src.CopyTo(dst);
    }

    public static Icon LoadIcon()
    {
        using var s = Assembly.GetExecutingAssembly().GetManifestResourceStream("app.ico")!;
        return new Icon(s);
    }
}
