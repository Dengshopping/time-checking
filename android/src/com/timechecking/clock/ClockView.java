package com.timechecking.clock;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** 应用界面里显示时钟的 View，每秒刷新一次。 */
public class ClockView extends View {
    private final ClockRenderer renderer = new ClockRenderer();
    private ClockSettings settings;
    private boolean running;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            invalidate();
            if (running) postDelayed(this, 1000 - (System.currentTimeMillis() % 1000) + 5);
        }
    };

    public ClockView(Context c, ClockSettings s) {
        super(c);
        settings = s;
    }

    void setSettings(ClockSettings s) {
        settings = s;
        invalidate();
    }

    void start() {
        if (running) return;
        running = true;
        tick.run();
    }

    void stop() {
        running = false;
        removeCallbacks(tick);
    }

    @Override
    protected void onDraw(Canvas c) {
        renderer.draw(c, getWidth(), getHeight(), settings);
    }
}
