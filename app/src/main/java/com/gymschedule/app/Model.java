package com.gymschedule.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Model {
    // индекс = день недели как в Calendar.DAY_OF_WEEK - 1 (0 = воскресенье)
    static final String[] SHORT = {"ВС", "ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ"};
    static final String[] FULL = {"Воскресенье", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"};

    static class Workout {
        int dow;
        String title;
        String subtitle;
        String emoji;
        List<String> ex = new ArrayList<>();
    }

    static class Lesson {
        int start = -1;
        int end = -1;
        String name;
        String shortName;
        String room;
    }

    static int dowOf(String s) {
        if (s == null) return -1;
        String t = s.trim().toUpperCase(Locale.ROOT);
        while (t.endsWith(":")) t = t.substring(0, t.length() - 1).trim();
        for (int i = 0; i < 7; i++) {
            if (t.equals(SHORT[i]) || t.equals(FULL[i].toUpperCase(Locale.ROOT))) return i;
        }
        return -1;
    }

    static LinkedHashMap<Integer, Workout> parseGym(String text) {
        LinkedHashMap<Integer, Workout> m = new LinkedHashMap<>();
        Workout cur = null;
        if (text == null) return m;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.contains("|")) {
                String[] p = line.split("\\|");
                int d = dowOf(p[0]);
                if (d < 0) {
                    cur = null;
                    continue;
                }
                Workout w = new Workout();
                w.dow = d;
                w.subtitle = p.length > 1 && !p[1].trim().isEmpty() ? p[1].trim() : FULL[d];
                w.emoji = p.length > 2 && !p[2].trim().isEmpty() ? p[2].trim() : "💪";
                int i = w.subtitle.indexOf('·');
                w.title = (i > 0 ? w.subtitle.substring(0, i) : w.subtitle).trim();
                m.put(d, w);
                cur = w;
            } else if (cur != null) {
                line = line.replaceFirst("^[-•*]\\s*", "");
                line = line.replaceFirst("^\\d+[.)]\\s*", "");
                if (!line.isEmpty()) cur.ex.add(line);
            }
        }
        return m;
    }

    static final Pattern ROOM = Pattern.compile("^(.*?)\\s*\\(([^()]{1,6})\\)$");

    // формат: Название | Короткое название | Кабинет   (всё после названия необязательно)
    // кабинет можно писать и в скобках: Литература (4)
    static void fillNames(Lesson l, String text) {
        String[] p = text.split("\\|");
        String n = p[0].trim();
        String sh = p.length > 1 ? p[1].trim() : "";
        String room = p.length > 2 ? p[2].trim() : "";
        if (room.isEmpty()) {
            Matcher m = ROOM.matcher(n);
            if (m.matches()) {
                n = m.group(1).trim();
                room = m.group(2).trim();
            }
        }
        l.name = n;
        l.shortName = sh.isEmpty() ? n : sh;
        l.room = room;
    }

    static final Pattern LESSON = Pattern.compile(
            "^(\\d{1,2})[:.](\\d{2})\\s*[-–—]\\s*(\\d{1,2})[:.](\\d{2})\\s+(.+)$");

    static LinkedHashMap<Integer, List<Lesson>> parseSchool(String text) {
        LinkedHashMap<Integer, List<Lesson>> m = new LinkedHashMap<>();
        List<Lesson> cur = null;
        if (text == null) return m;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int d = dowOf(line);
            if (d >= 0) {
                cur = new ArrayList<>();
                m.put(d, cur);
                continue;
            }
            if (cur == null) continue;
            Lesson l = new Lesson();
            Matcher mt = LESSON.matcher(line);
            if (mt.matches()) {
                l.start = Integer.parseInt(mt.group(1)) * 60 + Integer.parseInt(mt.group(2));
                l.end = Integer.parseInt(mt.group(3)) * 60 + Integer.parseInt(mt.group(4));
                fillNames(l, mt.group(5).trim());
            } else {
                fillNames(l, line);
            }
            cur.add(l);
        }
        return m;
    }
}
