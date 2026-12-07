package com.timechecking.clock;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** 全屏时钟界面：点屏幕显示/隐藏按钮；按钮可切换样式、12/24 小时、主题，以及设为动态壁纸。 */
public class MainActivity extends Activity {
    private ClockSettings settings;
    private ClockView clock;
    private LinearLayout controls;
    private TextView modeBtn;
    private final TextView[] buttons = new TextView[4];

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); // 当桌面时钟用时不熄屏
        settings = ClockSettings.load(this);

        FrameLayout root = new FrameLayout(this);
        clock = new ClockView(this, settings);
        root.addView(clock, new FrameLayout.LayoutParams(-1, -1));

        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        modeBtn = addButton(0, "", new View.OnClickListener() {
            @Override public void onClick(View v) { settings.analog = !settings.analog; changed(); }
        });
        addButton(1, "12/24 小时", new View.OnClickListener() {
            @Override public void onClick(View v) { settings.use12h = !settings.use12h; changed(); }
        });
        addButton(2, "深色/浅色", new View.OnClickListener() {
            @Override public void onClick(View v) { settings.light = !settings.light; changed(); }
        });
        addButton(3, "设为壁纸", new View.OnClickListener() {
            @Override public void onClick(View v) { setAsWallpaper(); }
        });

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.bottomMargin = dp(28);
        root.addView(controls, lp);

        clock.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                controls.setVisibility(controls.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            }
        });

        setContentView(root);
        styleButtons();
    }

    private TextView addButton(int index, String label, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(9), dp(10), dp(9));
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = lp.rightMargin = dp(4);
        controls.addView(t, lp);
        buttons[index] = t;
        return t;
    }

    private void styleButtons() {
        modeBtn.setText(settings.analog ? "数字时钟" : "指针时钟");
        int fg = settings.light ? 0xFF15181E : 0xFFF2F4F8;
        int panel = settings.light ? 0xFFFFFFFF : 0xFF181B22;
        for (TextView t : buttons) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(panel);
            bg.setCornerRadius(dp(8));
            bg.setStroke(dp(1), 0x4D808080);
            t.setBackground(bg);
            t.setTextColor(fg);
        }
    }

    private void changed() {
        settings.save(this); // 壁纸会通过 SharedPreferences 监听自动更新
        clock.setSettings(settings);
        styleButtons();
    }

    private void setAsWallpaper() {
        Intent i = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, ClockWallpaperService.class));
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
                Toast.makeText(this, "请在列表中选择“时钟壁纸”", Toast.LENGTH_LONG).show();
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, "这台设备不支持动态壁纸", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        settings = ClockSettings.load(this);
        clock.setSettings(settings);
        styleButtons();
        hideSystemBars();
        clock.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        clock.stop();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
