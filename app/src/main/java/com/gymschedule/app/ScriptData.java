package com.gymschedule.app;

import android.content.Context;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Переменные, доступные в шаблонах. */
final class ScriptData {

    static Map<String, Object> build(Context ctx, int wid, String type, AppTheme th) {
        Map<String, Object> v = new HashMap<>();
        Calendar now = Calendar.getInstance();
        int today = now.get(Calendar.DAY_OF_WEEK) - 1;
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);
        v.put("time", String.format(Locale.US, "%02d:%02d", hour, minute));
        v.put("hour", (double) hour);
        v.put("minute", (double) minute);
        v.put("date", String.format(Locale.US, "%02d.%02d.%04d", now.get(Calendar.DAY_OF_MONTH),
                now.get(Calendar.MONTH) + 1, now.get(Calendar.YEAR)));
        v.put("dow", Model.FULL[today]);
        v.put("dowshort", Model.SHORT[today]);
        Store.Schedule sc = Store.scheduleFor(ctx, wid, type);
        v.put("schedule", sc == null ? "" : sc.name);
        String text = sc == null ? "" : sc.text;
        if (Store.TYPE_SCHOOL.equals(type)) school(v, text, today, hour * 60 + minute);
        else gym(v, text, today, hour);
        return v;
    }

    private static void gym(Map<String, Object> v, String text, int today, int hour) {
        Map<Integer, Model.Workout> map = Model.parseGym(text);
        Model.Workout next = null;
        int best = 99;
        for (Model.Workout x : map.values()) {
            int n = Widgets.untilDay(x.dow, today, hour);
            if (n < best) {
                best = n;
                next = x;
            }
        }
        if (next == null) {
            v.put("title", "Нет тренировок");
            v.put("subtitle", "");
            v.put("emoji", "💪");
            v.put("dayname", "");
            v.put("dayshort", "");
            v.put("daysnum", 0.0);
            v.put("days", "—");
            v.put("count", 0.0);
            v.put("frac", 0.0);
        } else {
            v.put("title", next.title);
            v.put("subtitle", next.subtitle);
            v.put("emoji", next.emoji);
            v.put("dayname", Model.FULL[next.dow]);
            v.put("dayshort", Model.SHORT[next.dow]);
            v.put("daysnum", (double) best);
            v.put("days", best == 0 ? "Сегодня!" : best + " " + Widgets.dayWord(best));
            v.put("count", (double) next.ex.size());
            int prevGap = 7;
            for (int i = 1; i <= 7; i++) {
                int d = ((next.dow - i) % 7 + 7) % 7;
                if (map.containsKey(d)) {
                    prevGap = i;
                    break;
                }
            }
            v.put("frac", (double) Math.max(0, Math.min(1f, (prevGap - best) / (float) prevGap)));
        }
        for (int i = 1; i <= 12; i++) {
            v.put("ex[" + i + "]", next != null && i <= next.ex.size() ? next.ex.get(i - 1) : "");
        }
        for (int i = 1; i <= 7; i++) {
            int d = Widgets.ORDER[i - 1];
            Model.Workout x = map.get(d);
            v.put("wd[" + i + "]", Model.SHORT[d]);
            v.put("wk[" + i + "]", x != null ? 1.0 : 0.0);
            v.put("wn[" + i + "]", (x != null && x == next) ? 1.0 : 0.0);
            v.put("wt[" + i + "]", x != null ? x.title : "");
        }
    }

    private static void school(Map<String, Object> v, String text, int today, int nowMin) {
        Map<Integer, List<Model.Lesson>> map = Model.parseSchool(text);
        List<Model.Lesson> list = map.get(today);
        boolean future = false;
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
                    future = true;
                    dayLabel = i == 1 ? "Завтра" : Model.FULL[d];
                    break;
                }
            }
        }
        v.put("day", dayLabel);
        for (int i = 1; i <= 12; i++) {
            v.put("l[" + i + "]", "");
            v.put("lf[" + i + "]", "");
            v.put("t[" + i + "]", "");
            v.put("r[" + i + "]", "");
            v.put("st[" + i + "]", "");
        }
        if (list == null || list.isEmpty()) {
            v.put("n", 0.0);
            v.put("lesson", "Свободно");
            v.put("lessonfull", "Свободно");
            v.put("room", "");
            v.put("num", 0.0);
            v.put("status", "Нет уроков");
            v.put("left", 0.0);
            v.put("frac", 1.0);
            v.put("next", "");
            v.put("nextroom", "");
            v.put("iscur", 0.0);
            return;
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

        v.put("n", (double) list.size());
        v.put("lesson", main.shortName);
        v.put("lessonfull", main.name);
        v.put("room", main.room == null ? "" : main.room);
        v.put("num", (double) (hi + 1));
        v.put("iscur", cur >= 0 ? 1.0 : 0.0);

        double frac = 1;
        double left = 0;
        if (cur >= 0) {
            left = main.end - nowMin;
            frac = left / Math.max(1, main.end - main.start);
        } else if (up >= 0 && !future && main.start >= 0) {
            left = main.start - nowMin;
            int gap = (int) left;
            if (up > 0 && list.get(up - 1).end >= 0) gap = Math.max((int) left, main.start - list.get(up - 1).end);
            frac = left / Math.max(1, gap);
        }
        v.put("left", left);
        v.put("frac", frac);

        String status;
        if (cur >= 0) status = "Идёт: " + main.shortName + " · ещё " + Widgets.dur((int) left);
        else if (up >= 0 && !future) status = "Далее: " + main.shortName + " · через " + Widgets.dur((int) left);
        else if (future) status = "Первый урок: " + main.shortName;
        else status = "Уроки закончились";
        v.put("status", status);

        if (hi + 1 < list.size()) {
            v.put("next", list.get(hi + 1).shortName);
            v.put("nextroom", list.get(hi + 1).room == null ? "" : list.get(hi + 1).room);
        } else {
            v.put("next", "");
            v.put("nextroom", "");
        }
        for (int i = 0; i < Math.min(12, list.size()); i++) {
            Model.Lesson l = list.get(i);
            int k = i + 1;
            v.put("l[" + k + "]", l.shortName);
            v.put("lf[" + k + "]", l.name);
            v.put("t[" + k + "]", l.start >= 0 ? Widgets.hhmm(l.start) + "-" + Widgets.hhmm(l.end) : "");
            v.put("r[" + k + "]", l.room == null ? "" : l.room);
            String st;
            if (future) st = "todo";
            else if (l.end >= 0 && l.end <= nowMin) st = "done";
            else if (i == cur) st = "cur";
            else if (i == up) st = "next";
            else st = "todo";
            v.put("st[" + k + "]", st);
        }
    }
}
