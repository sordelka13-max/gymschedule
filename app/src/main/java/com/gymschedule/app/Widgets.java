package com.gymschedule.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class Widgets {
    static final String ACTION_REFRESH = "com.gymschedule.app.REFRESH";
    static final int FINISH_HOUR = 22; // после этого часа тренировка считается завершённой
    static final int[] ORDER = {1, 2, 3, 4, 5, 6, 0}; // пн ... вс

    static final int[] G_ROWS = {R.id.g_r0, R.id.g_r1, R.id.g_r2, R.id.g_r3, R.id.g_r4, R.id.g_r5, R.id.g_r6, R.id.g_r7};
    static final int[] G_W = {R.id.g_w0, R.id.g_w1, R.id.g_w2, R.id.g_w3, R.id.g_w4, R.id.g_w5, R.id.g_w6};
    static final int[] G_WL = {R.id.g_wl0, R.id.g_wl1, R.id.g_wl2, R.id.g_wl3, R.id.g_wl4, R.id.g_wl5, R.id.g_wl6};
    static final int[] G_WR = {R.id.g_wr0, R.id.g_wr1, R.id.g_wr2, R.id.g_wr3, R.id.g_wr4, R.id.g_wr5, R.id.g_wr6};
    static final int[] S_R = {R.id.s_r0, R.id.s_r1, R.id.s_r2, R.id.s_r3, R.id.s_r4, R.id.s_r5, R.id.s_r6, R.id.s_r7, R.id.s_r8};
    static final int[] S_N = {R.id.s_n0, R.id.s_n1, R.id.s_n2, R.id.s_n3, R.id.s_n4, R.id.s_n5, R.id.s_n6, R.id.s_n7, R.id.s_n8};
    static final int[] S_T = {R.id.s_t0, R.id.s_t1, R.id.s_t2, R.id.s_t3, R.id.s_t4, R.id.s_t5, R.id.s_t6, R.id.s_t7, R.id.s_t8};
    static final int[] S_S = {R.id.s_s0, R.id.s_s1, R.id.s_s2, R.id.s_s3, R.id.s_s4, R.id.s_s5, R.id.s_s6, R.id.s_s7, R.id.s_s8};
    static final int[] L_I = {R.id.l_i0, R.id.l_i1, R.id.l_i2, R.id.l_i3, R.id.l_i4, R.id.l_i5, R.id.l_i6};

    // ---------- общее ----------
    static void updateAll(Context ctx) {
        try {
            AppWidgetManager am = AppWidgetManager.getInstance(ctx);
            for (int id : am.getAppWidgetIds(new ComponentName(ctx, GymWidget.class))) {
                am.updateAppWidget(id, buildGym(ctx, id));
            }
            for (int id : am.getAppWidgetIds(new ComponentName(ctx, SchoolWidget.class))) {
                am.updateAppWidget(id, buildSchool(ctx, id));
            }
            for (int id : am.getAppWidgetIds(new ComponentName(ctx, LessonWidget.class))) {
                am.updateAppWidget(id, buildLesson(ctx, id));
            }
            scheduleNext(ctx);
        } catch (Exception ignored) {
        }
    }

    static PendingIntent openApp(Context ctx, int req) {
        Intent i = new Intent(ctx, MainActivity.class);
        return PendingIntent.getActivity(ctx, req, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void setText(RemoteViews rv, int id, CharSequence text, int color) {
        rv.setTextViewText(id, text);
        rv.setTextColor(id, color);
    }

    static String dayWord(int n) {
        if (n % 10 == 1 && n % 100 != 11) return "день";
        if (n % 10 >= 2 && n % 10 <= 4 && !(n % 100 >= 12 && n % 100 <= 14)) return "дня";
        return "дней";
    }

    static String dur(int minutes) {
        if (minutes < 60) return minutes + " мин";
        return (minutes / 60) + " ч " + String.format(Locale.US, "%02d", minutes % 60) + " мин";
    }

    static String hhmm(int m) {
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    // ---------- зал ----------
    static int untilDay(int d, int today, int hour) {
        int n = ((d - today) % 7 + 7) % 7;
        if (n == 0 && hour >= FINISH_HOUR) n = 7;
        return n;
    }

    static RemoteViews buildGym(Context ctx, int wid) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.gym_widget);
        AppTheme th = AppTheme.load(ctx, wid);
        rv.setInt(R.id.g_root, "setBackgroundResource", th.bg);
        rv.setOnClickPendingIntent(R.id.g_root, openApp(ctx, 10));

        Calendar now = Calendar.getInstance();
        int today = now.get(Calendar.DAY_OF_WEEK) - 1;
        int hour = now.get(Calendar.HOUR_OF_DAY);

        Map<Integer, Model.Workout> map = Model.parseGym(Store.textFor(ctx, wid, Store.TYPE_GYM));
        Model.Workout next = null;
        int best = 99;
        for (Model.Workout x : map.values()) {
            int n = untilDay(x.dow, today, hour);
            if (n < best) {
                best = n;
                next = x;
            }
        }

        setText(rv, R.id.g_fl, Store.nameFor(ctx, wid, Store.TYPE_GYM).toUpperCase(), th.dim);
        setText(rv, R.id.g_fr, "TRAINING SCHEDULE", th.dim);

        for (int id : G_ROWS) rv.setViewVisibility(id, View.GONE);
        for (int id : G_W) rv.setViewVisibility(id, View.GONE);

        if (next == null) {
            setText(rv, R.id.g_title, "💪 Тренировки", th.main);
            setText(rv, R.id.g_day, "", th.dim);
            setText(rv, R.id.g_count, "—", th.accent);
            setText(rv, R.id.g_count_label, "НЕТ ТРЕНИРОВОК", th.dim);
            setText(rv, R.id.g_sub, "Добавьте их в приложении", th.main);
            setText(rv, R.id.g_list_label, "", th.dim);
            setText(rv, R.id.g_week_label, "", th.dim);
            return rv;
        }

        setText(rv, R.id.g_title, next.emoji + " " + next.title, th.main);
        setText(rv, R.id.g_day, Model.FULL[next.dow], th.dim);
        setText(rv, R.id.g_count, best == 0 ? "Сегодня!" : best + " " + dayWord(best), th.accent);
        setText(rv, R.id.g_count_label, best == 0 ? "ТРЕНИРОВОЧНЫЙ ДЕНЬ" : "ДО ТРЕНИРОВКИ", th.dim);
        setText(rv, R.id.g_sub, next.subtitle, th.main);

        setText(rv, R.id.g_list_label, "УПРАЖНЕНИЯ · " + next.ex.size(), th.dim);
        int total = next.ex.size();
        int shown = Math.min(total, G_ROWS.length);
        for (int i = 0; i < shown; i++) {
            CharSequence t;
            if (i == shown - 1 && total > shown) {
                t = "… ещё " + (total - shown + 1);
                rv.setTextViewText(G_ROWS[i], t);
                rv.setTextColor(G_ROWS[i], th.dim);
            } else {
                String num = String.format(Locale.US, "%02d", i + 1);
                SpannableStringBuilder sb = new SpannableStringBuilder(num + "   " + next.ex.get(i));
                sb.setSpan(new ForegroundColorSpan(th.dim), 0, num.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new ForegroundColorSpan(th.main), num.length(), sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                rv.setTextViewText(G_ROWS[i], sb);
            }
            rv.setViewVisibility(G_ROWS[i], View.VISIBLE);
        }

        setText(rv, R.id.g_week_label, "ГРАФИК НЕДЕЛИ", th.dim);
        int k = 0;
        for (int d : ORDER) {
            Model.Workout x = map.get(d);
            if (x == null || k >= G_W.length) continue;
            boolean isNext = x == next;
            int n = untilDay(d, today, hour);

            String head = (isNext ? "●  " : "○  ") + Model.SHORT[d];
            String tail = "   " + x.emoji + " " + x.subtitle;
            SpannableStringBuilder sb = new SpannableStringBuilder(head + tail);
            sb.setSpan(new ForegroundColorSpan(isNext ? th.accent : th.dim), 0, head.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new ForegroundColorSpan(th.main), head.length(), sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            rv.setViewVisibility(G_W[k], View.VISIBLE);
            rv.setInt(G_W[k], "setBackgroundResource", isNext ? th.hl : 0);
            rv.setTextViewText(G_WL[k], sb);
            setText(rv, G_WR[k], n == 0 ? "сегодня" : "через " + n + " " + dayWord(n), isNext ? th.accent : th.dim);
            k++;
        }
        return rv;
    }

    // ---------- школа ----------
    static RemoteViews buildSchool(Context ctx, int wid) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.school_widget);
        AppTheme th = AppTheme.load(ctx, wid);
        rv.setInt(R.id.s_root, "setBackgroundResource", th.bg);
        rv.setOnClickPendingIntent(R.id.s_root, openApp(ctx, 11));

        Calendar now = Calendar.getInstance();
        int today = now.get(Calendar.DAY_OF_WEEK) - 1;
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);

        Map<Integer, List<Model.Lesson>> map = Model.parseSchool(Store.textFor(ctx, wid, Store.TYPE_SCHOOL));
        List<Model.Lesson> list = map.get(today);
        boolean future = false;
        int showDow = today;
        String dayLabel = Model.FULL[today];

        boolean allDone = list != null && !list.isEmpty();
        if (allDone) {
            for (Model.Lesson l : list) {
                if (!(l.end >= 0 && l.end <= nowMin)) {
                    allDone = false;
                    break;
                }
            }
        }
        if (list == null || list.isEmpty() || allDone) {
            for (int i = 1; i <= 7; i++) {
                int d = (today + i) % 7;
                List<Model.Lesson> nl = map.get(d);
                if (nl != null && !nl.isEmpty()) {
                    list = nl;
                    showDow = d;
                    future = true;
                    dayLabel = i == 1 ? "Завтра" : Model.FULL[d];
                    break;
                }
            }
        }

        setText(rv, R.id.s_title, "📚 " + Store.nameFor(ctx, wid, Store.TYPE_SCHOOL), th.main);
        setText(rv, R.id.s_day, dayLabel, th.dim);
        setText(rv, R.id.s_fl, Store.nameFor(ctx, wid, Store.TYPE_SCHOOL).toUpperCase(), th.dim);
        setText(rv, R.id.s_fr, "LESSON SCHEDULE", th.dim);
        for (int id : S_R) rv.setViewVisibility(id, View.GONE);

        if (list == null || list.isEmpty()) {
            setText(rv, R.id.s_status, "Нет уроков. Добавьте расписание в приложении", th.dim);
            return rv;
        }

        int cur = -1, up = -1;
        if (!future) {
            for (int i = 0; i < list.size(); i++) {
                Model.Lesson l = list.get(i);
                if (l.start >= 0 && l.start <= nowMin && nowMin < l.end) {
                    cur = i;
                    break;
                }
            }
            if (cur < 0) {
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).start > nowMin) {
                        up = i;
                        break;
                    }
                }
            }
        } else {
            up = 0;
        }
        int hi = cur >= 0 ? cur : up;

        String status;
        if (cur >= 0) {
            status = "Идёт: " + list.get(cur).name + " · ещё " + dur(list.get(cur).end - nowMin);
        } else if (up >= 0 && !future) {
            status = "Далее: " + list.get(up).name + " · через " + dur(list.get(up).start - nowMin);
        } else if (future) {
            Model.Lesson f = list.get(0);
            status = "Первый урок: " + f.name + (f.start >= 0 ? " · " + hhmm(f.start) : "");
        } else {
            status = "Уроки на сегодня закончились";
        }
        setText(rv, R.id.s_status, status, th.accent);

        int n = Math.min(list.size(), S_R.length);
        for (int i = 0; i < n; i++) {
            Model.Lesson l = list.get(i);
            boolean isHi = i == hi;
            boolean done = !future && l.end >= 0 && l.end <= nowMin;
            rv.setViewVisibility(S_R[i], View.VISIBLE);
            rv.setInt(S_R[i], "setBackgroundResource", isHi ? th.hl : 0);
            setText(rv, S_N[i], String.format(Locale.US, "%02d", i + 1), th.dim);
            setText(rv, S_T[i], l.start >= 0 ? hhmm(l.start) + "-" + hhmm(l.end) : "", done ? th.dim : th.accent);
            setText(rv, S_S[i], l.name, isHi ? th.main : (done ? th.dim : th.main));
        }
        return rv;
    }

    // ---------- компактный виджет «Урок» (как на видео) ----------
    static Bitmap ring(AppTheme th, float fraction, String center) {
        int S = 132;
        Bitmap b = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(13);
        p.setStrokeCap(Paint.Cap.ROUND);
        RectF r = new RectF(10, 10, S - 10, S - 10);
        p.setColor(th.dark ? 0xFF3A3B44 : 0xFFD1D1D6);
        c.drawArc(r, 0, 360, false, p);
        p.setColor(th.accent);
        float f = Math.max(0.03f, Math.min(1f, fraction));
        c.drawArc(r, -90, 360f * f, false, p);

        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setColor(th.main);
        t.setTextAlign(Paint.Align.CENTER);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(center.length() > 2 ? 40 : 54);
        float y = S / 2f - (t.ascent() + t.descent()) / 2f;
        c.drawText(center, S / 2f, y, t);
        return b;
    }

    static String roomText(Model.Lesson l) {
        return l.room == null || l.room.isEmpty() ? "" : l.room;
    }

    static RemoteViews buildLesson(Context ctx, int wid) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.lesson_widget);
        AppTheme th = AppTheme.load(ctx, wid);
        rv.setInt(R.id.l_root, "setBackgroundResource", th.bg);
        rv.setOnClickPendingIntent(R.id.l_root, openApp(ctx, 12));

        Calendar now = Calendar.getInstance();
        int today = now.get(Calendar.DAY_OF_WEEK) - 1;
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);

        Map<Integer, List<Model.Lesson>> map = Model.parseSchool(Store.textFor(ctx, wid, Store.TYPE_SCHOOL));
        List<Model.Lesson> list = map.get(today);
        boolean future = false;
        String dayLabel = "";

        boolean allDone = list != null && !list.isEmpty();
        if (allDone) {
            for (Model.Lesson l : list) {
                if (!(l.end >= 0 && l.end <= nowMin)) {
                    allDone = false;
                    break;
                }
            }
        }
        if (list == null || list.isEmpty() || allDone) {
            for (int i = 1; i <= 7; i++) {
                int d = (today + i) % 7;
                List<Model.Lesson> nl = map.get(d);
                if (nl != null && !nl.isEmpty()) {
                    list = nl;
                    future = true;
                    dayLabel = i == 1 ? "ЗАВТРА" : Model.SHORT[d];
                    break;
                }
            }
        }

        for (int id : L_I) rv.setViewVisibility(id, View.GONE);

        if (list == null || list.isEmpty()) {
            setText(rv, R.id.l_room, "", th.dim);
            setText(rv, R.id.l_num, "НЕТ УРОКОВ", th.accent);
            setText(rv, R.id.l_title, "📖 Свободно", th.main);
            setText(rv, R.id.l_next_label, "", th.dim);
            setText(rv, R.id.l_next, "Добавьте расписание в приложении", th.dim);
            rv.setImageViewBitmap(R.id.l_ring, ring(th, 1f, "–"));
            return rv;
        }

        int cur = -1, up = -1;
        if (!future) {
            for (int i = 0; i < list.size(); i++) {
                Model.Lesson l = list.get(i);
                if (l.start >= 0 && l.start <= nowMin && nowMin < l.end) {
                    cur = i;
                    break;
                }
            }
            if (cur < 0) {
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).start > nowMin) {
                        up = i;
                        break;
                    }
                }
            }
        } else {
            up = 0;
        }
        int hi = cur >= 0 ? cur : (up >= 0 ? up : list.size() - 1);
        Model.Lesson main = list.get(hi);

        String room = roomText(main);
        setText(rv, R.id.l_room, room.isEmpty() ? "" : "каб. " + room + " ", th.dim);
        String numText = "УРОК " + (hi + 1);
        if (future) numText = dayLabel + " · " + numText;
        else if (cur < 0 && up >= 0) numText = "СКОРО · " + numText;
        setText(rv, R.id.l_num, numText, th.accent);
        setText(rv, R.id.l_title, "📖 " + main.shortName, th.main);

        // кольцо
        float frac = 1f;
        String center = "–";
        if (cur >= 0) {
            int left = main.end - nowMin;
            int total = Math.max(1, main.end - main.start);
            frac = left / (float) total;
            center = String.valueOf(left);
        } else if (up >= 0 && !future && main.start >= 0) {
            int left = main.start - nowMin;
            int gap = left;
            if (up > 0 && list.get(up - 1).end >= 0) gap = Math.max(left, main.start - list.get(up - 1).end);
            frac = left / (float) Math.max(1, gap);
            center = String.valueOf(left);
        }
        rv.setImageViewBitmap(R.id.l_ring, ring(th, frac, center));

        // «Далее»
        if (hi + 1 < list.size()) {
            Model.Lesson nx = list.get(hi + 1);
            String r2 = roomText(nx);
            setText(rv, R.id.l_next_label, "Далее:", th.dim);
            setText(rv, R.id.l_next, "→ " + nx.shortName + (r2.isEmpty() ? "" : " (" + r2 + ")"), th.main);
        } else {
            setText(rv, R.id.l_next_label, cur >= 0 || up >= 0 ? "Это" : "", th.dim);
            setText(rv, R.id.l_next, cur >= 0 || up >= 0 ? "последний урок" : "Уроки закончились", th.main);
        }

        // список справа (окно из 7 уроков вокруг текущего)
        int n = list.size();
        int startIdx = Math.max(0, Math.min(hi - 3, n - L_I.length));
        for (int k = 0; k < L_I.length; k++) {
            int idx = startIdx + k;
            if (idx >= n) break;
            Model.Lesson l = list.get(idx);
            boolean isCur = idx == hi;
            boolean done = !future && l.end >= 0 && l.end <= nowMin;
            int col = isCur ? th.accent : (done ? th.dim : th.main);

            String r3 = roomText(l);
            String body = (idx + 1) + ".  " + l.shortName;
            SpannableStringBuilder sb = new SpannableStringBuilder(body + (r3.isEmpty() ? "" : " (" + r3 + ")"));
            sb.setSpan(new ForegroundColorSpan(col), 0, body.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (!r3.isEmpty()) {
                sb.setSpan(new ForegroundColorSpan(th.dim), body.length(), sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (isCur) sb.setSpan(new StyleSpan(Typeface.BOLD), 0, body.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            rv.setViewVisibility(L_I[k], View.VISIBLE);
            rv.setTextViewText(L_I[k], sb);
        }
        return rv;
    }

    // ---------- обновление по расписанию ----------
    static long at(Calendar base, int h, int m) {
        Calendar c = (Calendar) base.clone();
        c.set(Calendar.HOUR_OF_DAY, h);
        c.set(Calendar.MINUTE, m);
        c.set(Calendar.SECOND, 5);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static long nextMidnight(Calendar base) {
        Calendar c = (Calendar) base.clone();
        c.add(Calendar.DAY_OF_YEAR, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 5);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static void scheduleNext(Context ctx) {
        try {
            Calendar now = Calendar.getInstance();
            long nowMs = now.getTimeInMillis();
            long best = nextMidnight(now);
            long t22 = at(now, FINISH_HOUR, 0);
            if (t22 > nowMs) best = Math.min(best, t22);

            int today = now.get(Calendar.DAY_OF_WEEK) - 1;
            int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
            AppWidgetManager awm = AppWidgetManager.getInstance(ctx);
            boolean frequent = false;

            Class<?>[] classes = {SchoolWidget.class, LessonWidget.class};
            for (Class<?> cls : classes) {
                boolean isLesson = cls == LessonWidget.class;
                for (int id : awm.getAppWidgetIds(new ComponentName(ctx, cls))) {
                    List<Model.Lesson> l = Model.parseSchool(Store.textFor(ctx, id, Store.TYPE_SCHOOL)).get(today);
                    if (l == null || l.isEmpty()) continue;
                    int first = 24 * 60, last = -1;
                    for (Model.Lesson x : l) {
                        if (x.start >= 0 && x.start < first) first = x.start;
                        if (x.end > last) last = x.end;
                        int[] pts = {x.start, x.end};
                        for (int v : pts) {
                            if (v > nowMin) {
                                long t = at(now, v / 60, v % 60);
                                if (t < best) best = t;
                            }
                        }
                    }
                    if (isLesson && last > 0 && nowMin >= first - 5 && nowMin < last) frequent = true;
                }
            }
            if (frequent) best = Math.min(best, nowMs + 2 * 60 * 1000);
            if (best < nowMs + 30000) best = nowMs + 60000;

            Intent i = new Intent(ctx, GymWidget.class);
            i.setAction(ACTION_REFRESH);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, 1, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.set(AlarmManager.RTC, best, pi);
        } catch (Exception ignored) {
        }
    }
}
