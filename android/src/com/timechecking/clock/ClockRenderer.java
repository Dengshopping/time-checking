package com.timechecking.clock;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import java.util.Calendar;
import java.util.TimeZone;

/** 在 Canvas 上画时钟（数字/指针），外观与网页版一致。应用界面和动态壁纸共用。 */
final class ClockRenderer {
    private static final String[] WEEKDAYS = {"星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"};

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private int bg, fg, muted, accent, panel, border;

    ClockRenderer() {
        text.setTextAlign(Paint.Align.LEFT);
        text.setFontFeatureSettings("tnum"); // 等宽数字，秒数跳动时不晃
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        fill.setStyle(Paint.Style.FILL);
    }

    private void applyTheme(boolean light) {
        if (light) {
            bg = 0xFFF4F5F7; fg = 0xFF15181E; muted = 0xFF5D6575; accent = 0xFF1A6FD6; panel = 0xFFFFFFFF;
        } else {
            bg = 0xFF0F1115; fg = 0xFFF2F4F8; muted = 0xFF8A93A6; accent = 0xFF5AA9FF; panel = 0xFF181B22;
        }
        border = Color.argb(90, 128, 128, 128);
    }

    private static String pad(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    void draw(Canvas c, int w, int h, ClockSettings s) {
        applyTheme(s.light);
        c.drawColor(bg);

        Calendar now = Calendar.getInstance();
        int y = now.get(Calendar.YEAR);
        int mo = now.get(Calendar.MONTH) + 1;
        int d = now.get(Calendar.DAY_OF_MONTH);
        int h24 = now.get(Calendar.HOUR_OF_DAY);
        int m = now.get(Calendar.MINUTE);
        int sec = now.get(Calendar.SECOND);

        int hShow = h24;
        String ampm = "";
        if (s.use12h) {
            ampm = h24 < 12 ? "上午" : "下午";
            hShow = h24 % 12 == 0 ? 12 : h24 % 12;
        }

        String date = y + "年" + mo + "月" + d + "日  " + WEEKDAYS[now.get(Calendar.DAY_OF_WEEK) - 1];

        Calendar iso = Calendar.getInstance();
        iso.setFirstDayOfWeek(Calendar.MONDAY);
        iso.setMinimalDaysInFirstWeek(4); // ISO 8601 周数
        iso.setTimeInMillis(now.getTimeInMillis());
        String extra = "今年第 " + now.get(Calendar.DAY_OF_YEAR) + " / " + now.getActualMaximum(Calendar.DAY_OF_YEAR)
                + " 天 · 第 " + iso.get(Calendar.WEEK_OF_YEAR) + " 周 · " + TimeZone.getDefault().getID();

        float unit = Math.min(w, h);
        float dateSize = Math.min(unit * 0.065f, 64f * dp());
        float extraSize = dateSize * 0.55f;

        float blockTop, blockBottom;
        if (s.analog) {
            float dia = Math.min(w * 0.82f, h * 0.55f);
            float cx = w / 2f, cy = h / 2f;
            drawAnalog(c, cx, cy, dia, h24, m, sec, pad(hShow) + ":" + pad(m) + ":" + pad(sec) + (ampm.isEmpty() ? "" : " " + ampm));
            blockTop = cy - dia / 2f;
            blockBottom = cy + dia / 2f;
        } else {
            float[] box = drawDigital(c, w, h, pad(hShow), pad(m), pad(sec), ampm);
            blockTop = box[0];
            blockBottom = box[1];
        }

        // 日期在上方，附加信息在下方
        text.setTypeface(regular);
        text.setColor(muted);
        text.setTextSize(dateSize);
        fitWidth(date, w * 0.92f);
        drawCentered(c, date, w / 2f, blockTop - dateSize * 0.9f);

        text.setTextSize(extraSize);
        fitWidth(extra, w * 0.92f);
        drawCentered(c, extra, w / 2f, blockBottom + extraSize * 2.2f);
    }

    /** 文字太宽时缩小字号，保证不超出屏幕。 */
    private void fitWidth(String s, float maxW) {
        float tw = text.measureText(s);
        if (tw > maxW) text.setTextSize(text.getTextSize() * maxW / tw);
    }

    private float dp() {
        return android.content.res.Resources.getSystem().getDisplayMetrics().density;
    }

    private void drawCentered(Canvas c, String s, float cx, float baseline) {
        c.drawText(s, cx - text.measureText(s) / 2f, baseline, text);
    }

    /** 画数字时钟，返回 {顶部, 底部} 供排版日期等文字。 */
    private float[] drawDigital(Canvas c, int w, int h, String hh, String mm, String ss, String ampm) {
        text.setTypeface(medium);
        // 先按 100px 量宽度，再缩放到合适大小
        text.setTextSize(100f);
        float ampmScale = 0.25f;
        float base = text.measureText("88:88:88");
        if (!ampm.isEmpty()) {
            text.setTextSize(100f * ampmScale);
            base += text.measureText(" " + ampm);
        }
        float size = Math.min(100f * (w * 0.88f) / base, h * 0.28f);

        text.setTextSize(size);
        float colonW = text.measureText(":");
        float total = text.measureText(hh) + colonW + text.measureText(mm) + colonW + text.measureText(ss);
        float ampmW = 0;
        if (!ampm.isEmpty()) {
            text.setTextSize(size * ampmScale);
            ampmW = text.measureText(" " + ampm);
            text.setTextSize(size);
        }

        Paint.FontMetrics fm = text.getFontMetrics();
        float capH = -fm.ascent * 0.72f;            // 数字大约高度
        float baseline = h / 2f + capH / 2f;
        float x = w / 2f - (total + ampmW) / 2f;

        x = piece(c, hh, x, baseline, fg, 255);
        x = piece(c, ":", x, baseline, fg, 153);
        x = piece(c, mm, x, baseline, fg, 255);
        x = piece(c, ":", x, baseline, fg, 153);
        x = piece(c, ss, x, baseline, accent, 255);
        if (!ampm.isEmpty()) {
            text.setTextSize(size * ampmScale);
            text.setColor(muted);
            c.drawText(" " + ampm, x, baseline - capH * 0.55f, text);
        }
        return new float[]{baseline - capH - size * 0.12f, baseline + size * 0.12f};
    }

    private float piece(Canvas c, String s, float x, float baseline, int color, int alpha) {
        text.setColor(color);
        text.setAlpha(alpha);
        c.drawText(s, x, baseline, text);
        text.setAlpha(255);
        return x + text.measureText(s);
    }

    /** 画指针时钟。坐标按 200x200 设计，与网页版 SVG 相同。 */
    private void drawAnalog(Canvas c, float cx, float cy, float dia, int h24, int m, int s, String digital) {
        float k = dia / 200f;
        c.save();
        c.translate(cx - 100 * k, cy - 100 * k);
        c.scale(k, k);

        fill.setColor(panel);
        c.drawCircle(100, 100, 96, fill);
        stroke.setColor(border);
        stroke.setStrokeWidth(1.5f);
        c.drawCircle(100, 100, 96, stroke);

        text.setTypeface(medium);
        text.setTextSize(11f);
        text.setColor(fg);
        Paint.FontMetrics fm = text.getFontMetrics();
        float textMid = -(fm.ascent + fm.descent) / 2f;
        for (int i = 0; i < 60; i++) {
            boolean major = i % 5 == 0;
            double a = Math.toRadians(i * 6);
            float r1 = major ? 82 : 86, r2 = 90;
            float sin = (float) Math.sin(a), cos = (float) Math.cos(a);
            stroke.setColor(major ? fg : muted);
            stroke.setStrokeWidth(major ? 2.2f : 1f);
            c.drawLine(100 + r1 * sin, 100 - r1 * cos, 100 + r2 * sin, 100 - r2 * cos, stroke);
            if (major) {
                String n = String.valueOf(i == 0 ? 12 : i / 5);
                c.drawText(n, 100 + 71 * sin - text.measureText(n) / 2f, 100 - 71 * cos + textMid, text);
            }
        }

        text.setTypeface(regular);
        text.setTextSize(7f);
        text.setColor(muted);
        c.drawText(digital, 100 - text.measureText(digital) / 2f, 135, text);

        hand(c, (h24 % 12) * 30f + m * 0.5f + s * (0.5f / 60f), 12, 48, 5f, fg);
        hand(c, m * 6f + s * 0.1f, 16, 70, 3.2f, fg);
        hand(c, s * 6f, 22, 78, 1.4f, accent);

        fill.setColor(accent);
        c.drawCircle(100, 100, 3.5f, fill);
        c.restore();
    }

    /** tail：指针穿过圆心后露出的长度；len：指向刻度方向的长度。 */
    private void hand(Canvas c, float deg, float tail, float len, float width, int color) {
        c.save();
        c.rotate(deg, 100, 100);
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
        c.drawLine(100, 100 + tail, 100, 100 - len, stroke);
        c.restore();
    }
}
