package com.gymschedule.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StrikethroughSpan;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class GymRender {
    static final String ACT_TOGGLE = "com.gymschedule.app.GYM_TOGGLE";
    static final String ACT_SELECT = "com.gymschedule.app.GYM_SELECT";
    static final String ACT_RESET = "com.gymschedule.app.GYM_RESET";
    static final int GREEN = 0xFF32D74B;

    static final int[] CHIPS = {R.id.g_c0, R.id.g_c1, R.id.g_c2, R.id.g_c3, R.id.g_c4, R.id.g_c5, R.id.g_c6};
    static final int[] ROWS = {R.id.g_r0, R.id.g_r1, R.id.g_r2, R.id.g_r3, R.id.g_r4, R.id.g_r5, R.id.g_r6, R.id.g_r7};

    static PendingIntent act(Context ctx, String action, int wid, int dow, int idx) {
        Intent i = new Intent(ctx, GymWidget.class);
        i.setAction(action);
        i.putExtra("wid", wid);
        i.putExtra("dow", dow);
        i.putExtra("idx", idx);
        i.setData(Uri.parse("gym://" + action + "/" + wid + "/" + dow + "/" + idx));
        return PendingIntent.getBroadcast(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static Bitmap chip(AppTheme th, String letter, boolean hasW, boolean selected, boolean today, boolean complete) {
        int S = 84;
        Bitmap b = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF(4, 4, S - 4, S - 4);
        int onAccent = th.dark ? 0xFF101218 : 0xFFFFFFFF;
        if (selected) {
            p.setColor(th.accent);
            c.drawRoundRect(r, 24, 24, p);
        } else if (hasW) {
            p.setColor(th.dark ? 0x26FFFFFF : 0x14000000);
            c.drawRoundRect(r, 24, 24, p);
        }
        if (today) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3);
            p.setColor(selected ? th.main : th.accent);
            c.drawRoundRect(new RectF(6, 6, S - 6, S - 6), 22, 22, p);
            p.setStyle(Paint.Style.FILL);
        }
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTextAlign(Paint.Align.CENTER);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(27);
        t.setColor(selected ? onAccent : (hasW ? th.main : th.dim));
        float y = S / 2f - (t.ascent() + t.descent()) / 2f - 5;
        c.drawText(letter, S / 2f, y, t);
        if (hasW) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(complete ? GREEN : (selected ? onAccent : th.accent));
            c.drawCircle(S / 2f, S - 15, 4f, p);
        }
        return b;
    }

    static Bitmap progress(AppTheme th, float frac, boolean complete) {
        int W = 600, H = 22;
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(th.dark ? 0x33FFFFFF : 0x22000000);
        c.drawRoundRect(new RectF(0, 0, W, H), H / 2f, H / 2f, p);
        if (frac > 0) {
            p.setColor(complete ? GREEN : th.accent);
            float fw = Math.max(H, W * Math.min(1f, frac));
            c.drawRoundRect(new RectF(0, 0, fw, H), H / 2f, H / 2f, p);
        }
        return b;
    }

    static RemoteViews build(Context ctx, int wid) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.gym_widget);
        AppTheme th = AppTheme.load(ctx, wid);
        rv.setInt(R.id.g_root, "setBackgroundResource", th.dark ? R.drawable.bg_gym_dark : R.drawable.bg_gym_light);
        rv.setInt(R.id.g_hero, "setBackgroundResource", th.dark ? R.drawable.card_dark : R.drawable.card_light);
        rv.setInt(R.id.g_list, "setBackgroundResource", th.dark ? R.drawable.card_dark : R.drawable.card_light);

        PendingIntent open = Widgets.openApp(ctx, 20);
        rv.setOnClickPendingIntent(R.id.g_brand, open);
        rv.setOnClickPendingIntent(R.id.g_caption, open);
        rv.setOnClickPendingIntent(R.id.g_hero, open);

        Calendar now = Calendar.getInstance();
        int today = now.get(Calendar.DAY_OF_WEEK) - 1;
        int hour = now.get(Calendar.HOUR_OF_DAY);
        Map<Integer, Model.Workout> map = Model.parseGym(Store.textFor(ctx, wid, Store.TYPE_GYM));

        Widgets.setText(rv, R.id.g_brand, "✦ MY GYM ✦", th.accent);
        String sch = Store.nameFor(ctx, wid, Store.TYPE_GYM).toUpperCase();
        Widgets.setText(rv, R.id.g_caption, sch + "  ·  TRAINING DASHBOARD", th.dim);

        Model.Workout next = null;
        int best = 99;
        for (Model.Workout x : map.values()) {
            int n = Widgets.untilDay(x.dow, today, hour);
            if (n < best) {
                best = n;
                next = x;
            }
        }

        for (int id : ROWS) rv.setViewVisibility(id, View.GONE);

        if (next == null) {
            Widgets.setText(rv, R.id.g_count_label, "НЕТ ТРЕНИРОВОК", th.dim);
            Widgets.setText(rv, R.id.g_count, "—", th.accent);
            Widgets.setText(rv, R.id.g_sub, "Добавьте их в приложении", th.main);
            for (int id : CHIPS) rv.setViewVisibility(id, View.GONE);
            Widgets.setText(rv, R.id.g_prog_label, "", th.dim);
            rv.setViewVisibility(R.id.g_prog, View.GONE);
            Widgets.setText(rv, R.id.g_wtitle, "", th.main);
            Widgets.setText(rv, R.id.g_wsub, "", th.dim);
            Widgets.setText(rv, R.id.g_fl, "", th.dim);
            Widgets.setText(rv, R.id.g_fr, "", th.dim);
            return rv;
        }

        int sel = Store.getSel(ctx, wid);
        Model.Workout w = (sel >= 0 && map.get(sel) != null) ? map.get(sel) : next;
        int n = Widgets.untilDay(w.dow, today, hour);

        // ---- главная карточка ----
        Widgets.setText(rv, R.id.g_count_label, n == 0 ? "ТРЕНИРОВОЧНЫЙ ДЕНЬ" : "ДО ТРЕНИРОВКИ", th.dim);
        Widgets.setText(rv, R.id.g_count, n == 0 ? "СЕГОДНЯ!" : (n + " " + Widgets.dayWord(n)).toUpperCase(), th.accent);
        Widgets.setText(rv, R.id.g_sub, w.emoji + " " + w.subtitle, th.main);

        // ---- неделя ----
        int total = w.ex.size();
        int mask = Store.doneMask(ctx, wid, w.dow);
        int fullMask = total >= 31 ? -1 : ((1 << total) - 1);
        int doneCount = Integer.bitCount(mask & fullMask);
        for (int k = 0; k < 7; k++) {
            int d = Widgets.ORDER[k];
            Model.Workout x = map.get(d);
            boolean has = x != null;
            boolean complete = false;
            if (has && !x.ex.isEmpty()) {
                int fm = x.ex.size() >= 31 ? -1 : ((1 << x.ex.size()) - 1);
                complete = (Store.doneMask(ctx, wid, d) & fm) == fm;
            }
            rv.setViewVisibility(CHIPS[k], View.VISIBLE);
            rv.setImageViewBitmap(CHIPS[k], chip(th, Model.SHORT[d], has, d == w.dow, d == today, complete));
            if (has) rv.setOnClickPendingIntent(CHIPS[k], act(ctx, ACT_SELECT, wid, d, 0));
        }

        // ---- прогресс ----
        boolean allDone = total > 0 && doneCount == total;
        int pct = total == 0 ? 0 : Math.round(100f * doneCount / total);
        Widgets.setText(rv, R.id.g_prog_label,
                "ВЫПОЛНЕНО  " + doneCount + "/" + total + "  ·  " + pct + "%", allDone ? GREEN : th.dim);
        rv.setViewVisibility(R.id.g_prog, View.VISIBLE);
        rv.setImageViewBitmap(R.id.g_prog, progress(th, total == 0 ? 0 : doneCount / (float) total, allDone));

        // ---- заголовок тренировки ----
        Widgets.setText(rv, R.id.g_wtitle, w.emoji + "  " + Model.FULL[w.dow].toUpperCase(), th.main);
        Widgets.setText(rv, R.id.g_wsub, w.subtitle.toUpperCase() + "  ·  " + total + " УПР.", th.dim);

        // ---- упражнения ----
        List<String> ex = w.ex;
        int shown = Math.min(total, ROWS.length);
        for (int i = 0; i < shown; i++) {
            rv.setViewVisibility(ROWS[i], View.VISIBLE);
            if (i == shown - 1 && total > shown) {
                Widgets.setText(rv, ROWS[i], "… ещё " + (total - shown + 1), th.dim);
                continue;
            }
            boolean done = ((mask >> i) & 1) == 1;
            SpannableStringBuilder sb;
            if (done) {
                String head = "✓  ";
                sb = new SpannableStringBuilder(head + ex.get(i));
                sb.setSpan(new ForegroundColorSpan(GREEN), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new ForegroundColorSpan(th.dim), head.length(), sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new StrikethroughSpan(), head.length(), sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else {
                String head = String.format(Locale.US, "%02d", i + 1) + "  ";
                sb = new SpannableStringBuilder(head + ex.get(i));
                sb.setSpan(new ForegroundColorSpan(th.accent), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new ForegroundColorSpan(th.main), head.length(), sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            rv.setTextViewText(ROWS[i], sb);
            rv.setOnClickPendingIntent(ROWS[i], act(ctx, ACT_TOGGLE, wid, w.dow, i));
        }

        // ---- футер ----
        String foot = allDone ? "🏆 ТРЕНИРОВКА ЗАКРЫТА" : (n == 0 ? "⚡ TODAY IS YOUR DAY" : "◆ STAY CONSISTENT");
        Widgets.setText(rv, R.id.g_fl, foot, allDone ? GREEN : th.accent);
        if (doneCount > 0) {
            Widgets.setText(rv, R.id.g_fr, "↺ сброс", th.dim);
            rv.setOnClickPendingIntent(R.id.g_fr, act(ctx, ACT_RESET, wid, w.dow, 0));
        } else {
            Widgets.setText(rv, R.id.g_fr, "тап = ✓", th.dim);
        }
        return rv;
    }
}
