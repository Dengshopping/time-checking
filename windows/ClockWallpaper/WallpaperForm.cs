using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace ClockWallpaper;

/// <summary>一块显示器上的时钟壁纸窗口，里面是显示时钟网页的 WebView2。</summary>
internal sealed class WallpaperForm : Form
{
    public const string HostName = "clock.wallpaper";

    private readonly WebView2 _web = new() { Dock = DockStyle.Fill };
    private readonly CoreWebView2Environment _env;
    private readonly Func<string> _settingsJson;
    private bool _ready;

    public WallpaperForm(CoreWebView2Environment env, Func<string> settingsJson)
    {
        _env = env;
        _settingsJson = settingsJson;
        FormBorderStyle = FormBorderStyle.None;
        ShowInTaskbar = false;
        StartPosition = FormStartPosition.Manual;
        BackColor = Color.FromArgb(0x0f, 0x11, 0x15);
        _web.DefaultBackgroundColor = BackColor;
        Controls.Add(_web);
    }

    // 不抢焦点
    protected override bool ShowWithoutActivation => true;

    public async Task InitAsync()
    {
        await _web.EnsureCoreWebView2Async(_env);
        var core = _web.CoreWebView2;
        core.Settings.AreDefaultContextMenusEnabled = false;
        core.Settings.AreDevToolsEnabled = false;
        core.Settings.IsStatusBarEnabled = false;
        core.Settings.IsZoomControlEnabled = false;
        core.Settings.AreBrowserAcceleratorKeysEnabled = false;
        core.SetVirtualHostNameToFolderMapping(HostName, Program.WebDir, CoreWebView2HostResourceAccessKind.Deny);
        core.NavigationCompleted += (_, _) => { _ready = true; ApplySettings(); };
        core.Navigate($"https://{HostName}/index.html?wallpaper=1");
    }

    public void ApplySettings()
    {
        if (_ready && _web.CoreWebView2 != null)
            _ = _web.CoreWebView2.ExecuteScriptAsync($"window.applySettings && window.applySettings({_settingsJson()})");
    }
}
