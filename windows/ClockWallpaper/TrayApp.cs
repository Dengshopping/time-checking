using Microsoft.Web.WebView2.Core;
using Microsoft.Win32;

namespace ClockWallpaper;

/// <summary>托盘程序：管理每块显示器上的时钟壁纸，并提供右键菜单。</summary>
internal sealed class TrayApp : ApplicationContext
{
    private readonly Settings _settings = Settings.Load();
    private readonly NotifyIcon _tray;
    private readonly List<WallpaperForm> _forms = new();
    private readonly SynchronizationContext _ui;
    private readonly ExplorerWatcher _explorerWatcher;
    private CoreWebView2Environment? _env;
    private bool _paused;
    private int _generation;

    private readonly ToolStripMenuItem _digital = new("数字时钟");
    private readonly ToolStripMenuItem _analog = new("指针时钟");
    private readonly ToolStripMenuItem _h12 = new("12 小时制");
    private readonly ToolStripMenuItem _dark = new("深色");
    private readonly ToolStripMenuItem _light = new("浅色");
    private readonly ToolStripMenuItem _pause = new("暂时隐藏时钟壁纸");
    private readonly ToolStripMenuItem _autostart = new("开机自动启动");

    public TrayApp()
    {
        _ui = SynchronizationContext.Current ?? new WindowsFormsSynchronizationContext();

        _digital.Click += (_, _) => Change(s => s.Mode = "digital");
        _analog.Click += (_, _) => Change(s => s.Mode = "analog");
        _h12.Click += (_, _) => Change(s => s.Use12h = !s.Use12h);
        _dark.Click += (_, _) => Change(s => s.Theme = "dark");
        _light.Click += (_, _) => Change(s => s.Theme = "light");
        _pause.Click += (_, _) => TogglePause();
        _autostart.Click += (_, _) =>
        {
            try { AutoStart.Set(!AutoStart.IsEnabled); }
            catch (Exception ex) { MessageBox.Show("设置开机启动失败：" + ex.Message, "时钟壁纸"); }
            UpdateMenu();
        };

        var menu = new ContextMenuStrip();
        menu.Items.Add(new ToolStripMenuItem("显示样式", null, _digital, _analog));
        menu.Items.Add(_h12);
        menu.Items.Add(new ToolStripMenuItem("主题", null, _dark, _light));
        menu.Items.Add(new ToolStripSeparator());
        menu.Items.Add(_pause);
        menu.Items.Add(_autostart);
        menu.Items.Add(new ToolStripSeparator());
        menu.Items.Add("退出", null, (_, _) => Exit());

        _tray = new NotifyIcon
        {
            Icon = Program.LoadIcon(),
            Text = "时钟壁纸",
            ContextMenuStrip = menu,
            Visible = true
        };
        _tray.MouseClick += (_, e) =>
        {
            if (e.Button == MouseButtons.Left) // 左键单击：切换 数字/指针
                Change(s => s.Mode = s.Mode == "analog" ? "digital" : "analog");
        };

        UpdateMenu();

        // 显示器增减、分辨率变化、资源管理器重启后，重新铺设壁纸
        SystemEvents.DisplaySettingsChanged += OnDisplayChanged;
        _explorerWatcher = new ExplorerWatcher(() => RebuildLater(2000));

        _ = StartAsync();
    }

    private async Task StartAsync()
    {
        try
        {
            _env = await CoreWebView2Environment.CreateAsync(null, Path.Combine(Settings.DataDir, "WebView2"));
        }
        catch (WebView2RuntimeNotFoundException)
        {
            MessageBox.Show(
                "没有找到 Microsoft Edge WebView2 运行库。\n\nWindows 11 通常自带，请在微软官网搜索“WebView2 Runtime”下载安装后再运行。",
                "时钟壁纸", MessageBoxButtons.OK, MessageBoxIcon.Error);
            Exit();
            return;
        }
        await RebuildAsync();
        _tray.ShowBalloonTip(3000, "时钟壁纸已启动", "右键托盘图标可切换数字/指针时钟、主题和开机启动；左键单击快速切换样式。", ToolTipIcon.Info);
    }

    private void OnDisplayChanged(object? sender, EventArgs e) => RebuildLater(1000);

    private void RebuildLater(int delayMs) =>
        _ui.Post(async _ => { await Task.Delay(delayMs); await RebuildAsync(); }, null);

    private async Task RebuildAsync()
    {
        int gen = ++_generation;
        CloseForms();
        if (_paused || _env == null) return;

        var host = Desktop.FindHost();
        foreach (var screen in Screen.AllScreens)
        {
            if (gen != _generation) return; // 期间又触发了新的重建
            var form = new WallpaperForm(_env, _settings.ToJson)
            {
                // 先放到屏幕外，嵌入桌面后再移到正确位置，避免闪一下
                Location = new Point(-32000, -32000),
                Size = screen.Bounds.Size
            };
            form.Show();
            Desktop.Attach(form, host, screen.Bounds);
            _forms.Add(form);
            try { await form.InitAsync(); }
            catch (Exception ex) { _tray.ShowBalloonTip(3000, "时钟壁纸", "加载时钟失败：" + ex.Message, ToolTipIcon.Error); }
        }
    }

    private void CloseForms()
    {
        bool had = _forms.Count > 0;
        foreach (var f in _forms) { f.Close(); f.Dispose(); }
        _forms.Clear();
        if (had) Desktop.RefreshSystemWallpaper();
    }

    private void Change(Action<Settings> change)
    {
        change(_settings);
        _settings.Save();
        foreach (var f in _forms) f.ApplySettings();
        UpdateMenu();
    }

    private void TogglePause()
    {
        _paused = !_paused;
        UpdateMenu();
        _ = RebuildAsync();
    }

    private void UpdateMenu()
    {
        _digital.Checked = _settings.Mode != "analog";
        _analog.Checked = _settings.Mode == "analog";
        _h12.Checked = _settings.Use12h;
        _dark.Checked = _settings.Theme != "light";
        _light.Checked = _settings.Theme == "light";
        _pause.Text = _paused ? "显示时钟壁纸" : "暂时隐藏时钟壁纸";
        try { _autostart.Checked = AutoStart.IsEnabled; } catch { }
    }

    private void Exit()
    {
        SystemEvents.DisplaySettingsChanged -= OnDisplayChanged;
        _explorerWatcher.DestroyHandle();
        CloseForms();
        _tray.Visible = false;
        _tray.Dispose();
        ExitThread();
    }

    /// <summary>监听 "TaskbarCreated" 消息：资源管理器重启后桌面窗口会被重建，需要重新嵌入。</summary>
    private sealed class ExplorerWatcher : NativeWindow
    {
        private readonly uint _msg = NativeMethods.RegisterWindowMessage("TaskbarCreated");
        private readonly Action _onRestart;

        public ExplorerWatcher(Action onRestart)
        {
            _onRestart = onRestart;
            CreateHandle(new CreateParams());
        }

        protected override void WndProc(ref Message m)
        {
            if (_msg != 0 && m.Msg == (int)_msg) _onRestart();
            base.WndProc(ref m);
        }
    }
}
