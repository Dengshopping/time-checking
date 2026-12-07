package com.timechecking.clock;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

/** 动态壁纸：每秒重画一次时钟；不可见时（例如打开了其他应用）停止刷新以省电。 */
public class ClockWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new ClockEngine();
    }

    private final class ClockEngine extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final ClockRenderer renderer = new ClockRenderer();
        private ClockSettings settings;
        private boolean visible;
        private int width, height;

        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                drawFrame();
                if (visible) {
                    // 对齐到下一整秒
                    long delay = 1000 - (System.currentTimeMillis() % 1000) + 5;
                    handler.postAtTime(this, SystemClock.uptimeMillis() + delay);
                }
            }
        };

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            settings = ClockSettings.load(ClockWallpaperService.this);
            ClockSettings.prefs(ClockWallpaperService.this).registerOnSharedPreferenceChangeListener(this);
        }

        @Override
        public void onDestroy() {
            super.onDestroy();
            handler.removeCallbacks(tick);
            ClockSettings.prefs(ClockWallpaperService.this).unregisterOnSharedPreferenceChangeListener(this);
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences p, String key) {
            settings = ClockSettings.load(ClockWallpaperService.this);
            drawFrame();
        }

        @Override
        public void onVisibilityChanged(boolean v) {
            visible = v;
            handler.removeCallbacks(tick);
            if (v) tick.run();
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            width = w;
            height = h;
            drawFrame();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            visible = false;
            handler.removeCallbacks(tick);
        }

        private void drawFrame() {
            if (width == 0 || height == 0) return;
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) renderer.draw(c, width, height, settings);
            } catch (IllegalStateException ignored) {
                // Surface 正在销毁
            } finally {
                if (c != null) {
                    try { holder.unlockCanvasAndPost(c); } catch (IllegalStateException ignored) { }
                }
            }
        }
    }
}
