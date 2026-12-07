package com.timechecking.clock;

import android.content.Context;
import android.content.SharedPreferences;

/** 显示设置：样式、12/24 小时制、主题。应用界面和壁纸共用。 */
final class ClockSettings {
    static final String PREFS = "clock_settings";
    static final String KEY_ANALOG = "analog";
    static final String KEY_12H = "use12h";
    static final String KEY_LIGHT = "light";

    boolean analog;
    boolean use12h;
    boolean light;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static ClockSettings load(Context c) {
        SharedPreferences p = prefs(c);
        ClockSettings s = new ClockSettings();
        s.analog = p.getBoolean(KEY_ANALOG, false);
        s.use12h = p.getBoolean(KEY_12H, false);
        s.light = p.getBoolean(KEY_LIGHT, false);
        return s;
    }

    void save(Context c) {
        prefs(c).edit()
                .putBoolean(KEY_ANALOG, analog)
                .putBoolean(KEY_12H, use12h)
                .putBoolean(KEY_LIGHT, light)
                .apply();
    }
}
