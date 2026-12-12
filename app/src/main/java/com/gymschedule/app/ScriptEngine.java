package com.gymschedule.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Мини-язык для шаблонов виджетов: команды рисуют на холсте, результат показывается как картинка. */
final class ScriptEngine {

    static class Result {
        Bitmap bitmap;
        String error;
    }

    static class ScriptException extends RuntimeException {
        final int line;

        ScriptException(int line, String msg) {
            super(msg);
            this.line = line;
        }
    }

    static class Tok {
        String s;
        boolean quoted;
    }

    static class Args {
        List<String> pos = new ArrayList<>();
        Map<String, String> opt = new HashMap<>();
    }

    static class Loop {
        int startPc;
        String var;
        double end;
    }

    private final Map<String, Object> vars;
    private final AppTheme th;
    private Canvas canvas;
    private float k = 1f;
    private int cw = 360, ch = 360;
    private int curLine = 0;

    private ScriptEngine(Map<String, Object> vars, AppTheme th) {
        this.vars = vars;
        this.th = th;
    }

    static String dataType(String code) {
        for (String raw : code.split("\n")) {
            String l = raw.trim();
            if (l.startsWith("data ")) {
                String v = l.substring(5).trim().toLowerCase(Locale.ROOT);
                return v.startsWith("school") ? Store.TYPE_SCHOOL : Store.TYPE_GYM;
            }
        }
        return Store.TYPE_GYM;
    }

    static Result render(Context ctx, String code, int wid, AppTheme th) {
        Result r = new Result();
        try {
            String type = dataType(code);
            Map<String, Object> vars = ScriptData.build(ctx, wid, type, th);
            ScriptEngine e = new ScriptEngine(vars, th);
            r.bitmap = e.run(code);
        } catch (ScriptException ex) {
            r.error = "Строка " + ex.line + ": " + ex.getMessage();
        } catch (Throwable t) {
            r.error = "Ошибка: " + t;
        }
        return r;
    }

    static Bitmap errorBitmap(String msg) {
        int W = 720, H = 360;
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(0xFF2A1518);
        c.drawRoundRect(new RectF(0, 0, W, H), 40, 40, bg);
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xFFFF6B6B);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setTextSize(36);
        c.drawText("Ошибка в шаблоне", 36, 70, tp);
        tp.setColor(0xFFFFFFFF);
        tp.setTypeface(Typeface.DEFAULT);
        tp.setTextSize(28);
        StaticLayout sl = new StaticLayout(String.valueOf(msg), tp, W - 72, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
        c.save();
        c.translate(36, 100);
        sl.draw(c);
        c.restore();
        return b;
    }

    // ---------- разбор строк ----------
    private ScriptException err(String m) {
        return new ScriptException(curLine, m);
    }

    static List<Tok> tokens(String line) {
        List<Tok> out = new ArrayList<>();
        int i = 0, n = line.length();
        while (i < n) {
            while (i < n && Character.isWhitespace(line.charAt(i))) i++;
            if (i >= n) break;
            Tok t = new Tok();
            t.quoted = line.charAt(i) == '"';
            StringBuilder sb = new StringBuilder();
            boolean inQ = false;
            while (i < n) {
                char c = line.charAt(i);
                if (c == '"') {
                    inQ = !inQ;
                    i++;
                    continue;
                }
                if (!inQ && Character.isWhitespace(c)) break;
                sb.append(c);
                i++;
            }
            t.s = sb.toString();
            out.add(t);
        }
        return out;
    }

    private Args args(String line) {
        List<Tok> t = tokens(line);
        Args a = new Args();
        for (int i = 1; i < t.size(); i++) {
            Tok x = t.get(i);
            if (!x.quoted && x.s.matches("^[a-z][a-z0-9_]*=.*")) {
                int eq = x.s.indexOf('=');
                a.opt.put(x.s.substring(0, eq), x.s.substring(eq + 1));
            } else {
                a.pos.add(x.s);
            }
        }
        return a;
    }

    private static String firstWord(String line) {
        int i = 0;
        while (i < line.length() && !Character.isWhitespace(line.charAt(i))) i++;
        return line.substring(0, i);
    }

    // ---------- выражения ----------
    private class Ev {
        final String s;
        int pos = 0;

        Ev(String s) {
            this.s = s;
        }

        void ws() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        double expr() {
            double v = term();
            while (true) {
                ws();
                if (pos < s.length()) {
                    char c = s.charAt(pos);
                    if (c == '+') { pos++; v += term(); continue; }
                    if (c == '-') { pos++; v -= term(); continue; }
                }
                break;
            }
            return v;
        }

        double term() {
            double v = factor();
            while (true) {
                ws();
                if (pos < s.length()) {
                    char c = s.charAt(pos);
                    if (c == '*') { pos++; v *= factor(); continue; }
                    if (c == '/') { pos++; double d = factor(); v = d == 0 ? 0 : v / d; continue; }
                    if (c == '%') { pos++; double d = factor(); v = d == 0 ? 0 : v % d; continue; }
                }
                break;
            }
            return v;
        }

        double factor() {
            ws();
            if (pos >= s.length()) throw err("выражение оборвано: «" + s + "»");
            char c = s.charAt(pos);
            if (c == '-') { pos++; return -factor(); }
            if (c == '+') { pos++; return factor(); }
            if (c == '(' || c == '{') {
                pos++;
                double v = expr();
                ws();
                if (pos < s.length() && (s.charAt(pos) == ')' || s.charAt(pos) == '}')) pos++;
                else throw err("нет закрывающей скобки в «" + s + "»");
                return v;
            }
            if (Character.isDigit(c) || c == '.') {
                int st = pos;
                while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) pos++;
                try {
                    return Double.parseDouble(s.substring(st, pos));
                } catch (Exception e) {
                    throw err("неверное число «" + s.substring(st, pos) + "»");
                }
            }
            if (Character.isLetter(c) || c == '_') {
                int st = pos;
                while (pos < s.length() && (Character.isLetterOrDigit(s.charAt(pos)) || s.charAt(pos) == '_')) pos++;
                String name = s.substring(st, pos);
                ws();
                if (pos < s.length() && s.charAt(pos) == '[') {
                    pos++;
                    double idx = expr();
                    ws();
                    if (pos < s.length() && s.charAt(pos) == ']') pos++;
                    else throw err("нет «]» в «" + s + "»");
                    name = name + "[" + (long) idx + "]";
                }
                return numVar(name);
            }
            throw err("непонятный символ «" + c + "» в «" + s + "»");
        }
    }

    private double numVar(String name) {
        Object v = vars.get(name);
        if (v == null) throw err("неизвестная переменная «" + name + "»");
        if (v instanceof Double) return (Double) v;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return 0;
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            throw err("«" + name + "» не число: " + s);
        }
    }

    private double num(String expr) {
        Ev e = new Ev(expr);
        double v = e.expr();
        e.ws();
        if (e.pos < e.s.length()) throw err("лишнее в выражении: «" + expr + "»");
        return v;
    }

    private double optNum(Args a, String key, double def) {
        String v = a.opt.get(key);
        return v == null ? def : num(v);
    }

    private static String fmt(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
        return String.format(Locale.US, "%.2f", d);
    }

    private static String str(Object o) {
        if (o == null) return "";
        if (o instanceof Double) return fmt((Double) o);
        return String.valueOf(o);
    }

    private String textOf(String inner) {
        int b = inner.indexOf('[');
        if (b > 0 && inner.endsWith("]")) {
            String name = inner.substring(0, b);
            long idx = (long) num(inner.substring(b + 1, inner.length() - 1));
            return str(vars.get(name + "[" + idx + "]"));
        }
        if (vars.containsKey(inner)) return str(vars.get(inner));
        try {
            return fmt(num(inner));
        } catch (ScriptException e) {
            return "";
        }
    }

    private String subst(String s) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '{') {
                int j = s.indexOf('}', i);
                if (j < 0) {
                    sb.append(s.substring(i));
                    break;
                }
                sb.append(textOf(s.substring(i + 1, j).trim()));
                i = j + 1;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    private static boolean isVarRef(String s) {
        return s.matches("^[\\p{L}_][\\p{L}\\p{N}_]*(\\[.+\\])?$");
    }

    private Object value(String raw) {
        String s = raw.trim();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) return subst(s.substring(1, s.length() - 1));
        if (isVarRef(s)) {
            String key = s;
            int b = s.indexOf('[');
            if (b > 0) key = s.substring(0, b) + "[" + (long) num(s.substring(b + 1, s.length() - 1)) + "]";
            Object v = vars.get(key);
            return v == null ? "" : v;
        }
        try {
            return num(s);
        } catch (ScriptException e) {
            return subst(s);
        }
    }

    private boolean cond(String rest) {
        boolean inQ = false;
        int opAt = -1;
        String op = null;
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '"') inQ = !inQ;
            if (inQ) continue;
            String two = i + 1 < rest.length() ? rest.substring(i, i + 2) : "";
            if (two.equals("==") || two.equals("!=") || two.equals("<=") || two.equals(">=")) {
                opAt = i;
                op = two;
                break;
            }
            if (c == '<' || c == '>') {
                opAt = i;
                op = String.valueOf(c);
                break;
            }
        }
        if (op == null) {
            Object v = value(rest);
            if (v instanceof Double) return ((Double) v) != 0;
            String t = str(v);
            return !t.isEmpty() && !t.equals("0");
        }
        Object a = value(rest.substring(0, opAt));
        Object b = value(rest.substring(opAt + op.length()));
        int cmp;
        if (a instanceof Double && b instanceof Double) {
            cmp = Double.compare((Double) a, (Double) b);
        } else {
            cmp = str(a).compareTo(str(b));
        }
        switch (op) {
            case "==": return cmp == 0;
            case "!=": return cmp != 0;
            case "<": return cmp < 0;
            case ">": return cmp > 0;
            case "<=": return cmp <= 0;
            default: return cmp >= 0;
        }
    }

    // ---------- цвета ----------
    private int color(String raw) {
        String s = subst(raw).trim().toLowerCase(Locale.ROOT);
        int alpha = -1;
        int at = s.indexOf('@');
        if (at > 0) {
            try {
                alpha = (int) Math.round(Double.parseDouble(s.substring(at + 1)) * 2.55);
            } catch (Exception ignored) {
            }
            s = s.substring(0, at);
        }
        int c;
        switch (s) {
            case "accent": c = th.accent; break;
            case "main": c = th.main; break;
            case "dim": c = th.dim; break;
            case "white": c = 0xFFFFFFFF; break;
            case "black": c = 0xFF000000; break;
            case "red": c = 0xFFFF453A; break;
            case "green": c = 0xFF32D74B; break;
            case "blue": c = 0xFF4DA3FF; break;
            case "yellow": c = 0xFFFFD60A; break;
            case "orange": c = 0xFFFF9F0A; break;
            case "pink": c = 0xFFFF5C8A; break;
            case "purple": c = 0xFFB07CFF; break;
            case "cyan": c = 0xFF5CE1FF; break;
            case "gray": c = 0xFF8E8E93; break;
            case "transparent": c = 0; break;
            default: c = hex(s);
        }
        if (alpha >= 0) c = (c & 0x00FFFFFF) | (Math.min(255, alpha) << 24);
        return c;
    }

    private int hex(String s) {
        if (!s.startsWith("#")) throw err("неизвестный цвет «" + s + "»");
        String h = s.substring(1);
        if (h.length() == 3) {
            h = "" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2);
        }
        try {
            return Color.parseColor("#" + h);
        } catch (IllegalArgumentException e) {
            throw err("неверный цвет «" + s + "»");
        }
    }

    private int optColor(Args a, String key, int def) {
        String v = a.opt.get(key);
        return v == null ? def : color(v);
    }

    // ---------- выполнение ----------
    private static boolean isActive(List<boolean[]> ifs) {
        for (boolean[] f : ifs) {
            boolean on = f[1] ? !f[0] : f[0];
            if (!on) return false;
        }
        return true;
    }

    private int matchEndfor(String[] lines, int from) {
        int depth = 1;
        for (int i = from; i < lines.length; i++) {
            String w0 = firstWord(lines[i].trim());
            if (w0.equals("for")) depth++;
            else if (w0.equals("endfor")) {
                depth--;
                if (depth == 0) return i + 1;
            }
        }
        throw new ScriptException(from, "для for нет endfor");
    }

    private Bitmap run(String code) {
        String[] lines = code.split("\n", -1);

        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.startsWith("canvas ")) {
                curLine = i + 1;
                List<Tok> t = tokens(l);
                if (t.size() < 3) throw err("canvas W H");
                cw = (int) num(t.get(1).s);
                ch = (int) num(t.get(2).s);
                break;
            }
        }
        if (cw < 40 || ch < 40 || cw > 2000 || ch > 2000) {
            curLine = 1;
            throw err("размер холста от 40 до 2000");
        }
        k = Math.min(720f / cw, 1400f / ch);
        Bitmap bmp = Bitmap.createBitmap(Math.max(1, Math.round(cw * k)), Math.max(1, Math.round(ch * k)), Bitmap.Config.ARGB_8888);
        canvas = new Canvas(bmp);

        List<boolean[]> ifs = new ArrayList<>();
        List<Loop> loops = new ArrayList<>();
        int steps = 0;
        int pc = 0;
        while (pc < lines.length) {
            if (++steps > 20000) throw new ScriptException(pc + 1, "слишком много шагов (бесконечный цикл?)");
            curLine = pc + 1;
            String line = lines[pc].trim();
            pc++;
            if (line.isEmpty() || line.startsWith("#")) continue;
            String cmd = firstWord(line);
            String rest = line.substring(cmd.length()).trim();
            boolean active = isActive(ifs);

            if (cmd.equals("if")) {
                boolean c = active && cond(rest);
                ifs.add(new boolean[]{c, false});
                continue;
            }
            if (cmd.equals("else")) {
                if (ifs.isEmpty()) throw err("else без if");
                ifs.get(ifs.size() - 1)[1] = true;
                continue;
            }
            if (cmd.equals("endif")) {
                if (ifs.isEmpty()) throw err("endif без if");
                ifs.remove(ifs.size() - 1);
                continue;
            }
            if (cmd.equals("for")) {
                if (!active) {
                    pc = matchEndfor(lines, pc);
                    continue;
                }
                List<Tok> t = tokens(line);
                if (t.size() < 4) throw err("for имя от до");
                String var = t.get(1).s;
                double from = num(t.get(2).s);
                double to = num(t.get(3).s);
                if (from > to) {
                    pc = matchEndfor(lines, pc);
                    continue;
                }
                vars.put(var, from);
                Loop lp = new Loop();
                lp.startPc = pc;
                lp.var = var;
                lp.end = to;
                loops.add(lp);
                continue;
            }
            if (cmd.equals("endfor")) {
                if (loops.isEmpty()) throw err("endfor без for");
                Loop lp = loops.get(loops.size() - 1);
                double v = numVar(lp.var) + 1;
                if (v <= lp.end) {
                    vars.put(lp.var, v);
                    pc = lp.startPc;
                } else {
                    loops.remove(loops.size() - 1);
                }
                continue;
            }
            if (!active) continue;

            switch (cmd) {
                case "data":
                case "canvas":
                    break;
                case "set": {
                    int eq = rest.indexOf('=');
                    if (eq <= 0) throw err("set имя = значение");
                    vars.put(rest.substring(0, eq).trim(), value(rest.substring(eq + 1)));
                    break;
                }
                case "bg": cmdBg(args(line)); break;
                case "rect": cmdRect(args(line)); break;
                case "circle": cmdCircle(args(line)); break;
                case "line": cmdLine(args(line)); break;
                case "text": cmdText(args(line)); break;
                case "ring": cmdRing(args(line)); break;
                case "bar": cmdBar(args(line)); break;
                default:
                    throw err("неизвестная команда «" + cmd + "»");
            }
        }
        curLine = lines.length;
        if (!loops.isEmpty()) throw err("for без endfor");
        if (!ifs.isEmpty()) throw err("if без endif");
        return bmp;
    }

    private float posNum(Args a, int i, String what) {
        if (a.pos.size() <= i) throw err("не хватает параметра: " + what);
        return (float) num(a.pos.get(i));
    }

    private Paint fillPaint(float x, float y, float w, float h, Args a, int def) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int c1 = optColor(a, "fill", def);
        if (a.opt.containsKey("fill2")) {
            int c2 = optColor(a, "fill2", c1);
            p.setShader(new LinearGradient(x * k, y * k, x * k, (y + h) * k, c1, c2, Shader.TileMode.CLAMP));
        } else {
            p.setColor(c1);
        }
        return p;
    }

    private void cmdBg(Args a) {
        int c1 = th.dark ? 0xFF1B1C22 : 0xFFFFFFFF;
        int c2 = 0;
        boolean has2 = false;
        float r = 22;
        int ci = 0;
        for (String s : a.pos) {
            try {
                r = (float) num(s);
            } catch (ScriptException ex) {
                int col = color(s);
                if (ci == 0) c1 = col;
                else {
                    c2 = col;
                    has2 = true;
                }
                ci++;
            }
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (has2) p.setShader(new LinearGradient(0, 0, 0, ch * k, c1, c2, Shader.TileMode.CLAMP));
        else p.setColor(c1);
        RectF rf = new RectF(0, 0, cw * k, ch * k);
        canvas.drawRoundRect(rf, r * k, r * k, p);
        if (a.opt.containsKey("stroke")) {
            Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
            s.setStyle(Paint.Style.STROKE);
            s.setStrokeWidth((float) optNum(a, "sw", 1) * k);
            s.setColor(optColor(a, "stroke", 0x22FFFFFF));
            float h = s.getStrokeWidth() / 2;
            canvas.drawRoundRect(new RectF(h, h, cw * k - h, ch * k - h), r * k, r * k, s);
        }
    }

    private void cmdRect(Args a) {
        float x = posNum(a, 0, "X"), y = posNum(a, 1, "Y"), w = posNum(a, 2, "W"), h = posNum(a, 3, "H");
        float r = (float) optNum(a, "r", 0) * k;
        RectF rf = new RectF(x * k, y * k, (x + w) * k, (y + h) * k);
        boolean hasStroke = a.opt.containsKey("stroke");
        if (a.opt.containsKey("fill") || !hasStroke) {
            canvas.drawRoundRect(rf, r, r, fillPaint(x, y, w, h, a, th.accent));
        }
        if (hasStroke) {
            Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
            s.setStyle(Paint.Style.STROKE);
            s.setStrokeWidth((float) optNum(a, "sw", 1) * k);
            s.setColor(optColor(a, "stroke", th.dim));
            canvas.drawRoundRect(rf, r, r, s);
        }
    }

    private void cmdCircle(Args a) {
        float cx = posNum(a, 0, "CX"), cy = posNum(a, 1, "CY"), r = posNum(a, 2, "R");
        boolean hasStroke = a.opt.containsKey("stroke");
        if (a.opt.containsKey("fill") || !hasStroke) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(optColor(a, "fill", th.accent));
            canvas.drawCircle(cx * k, cy * k, r * k, p);
        }
        if (hasStroke) {
            Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
            s.setStyle(Paint.Style.STROKE);
            s.setStrokeWidth((float) optNum(a, "sw", 1) * k);
            s.setColor(optColor(a, "stroke", th.dim));
            canvas.drawCircle(cx * k, cy * k, r * k, s);
        }
    }

    private void cmdLine(Args a) {
        float x1 = posNum(a, 0, "X1"), y1 = posNum(a, 1, "Y1"), x2 = posNum(a, 2, "X2"), y2 = posNum(a, 3, "Y2");
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth((float) optNum(a, "sw", 1) * k);
        p.setColor(optColor(a, "color", th.dim));
        canvas.drawLine(x1 * k, y1 * k, x2 * k, y2 * k, p);
    }

    private void cmdText(Args a) {
        float x = posNum(a, 0, "X"), y = posNum(a, 1, "Y");
        if (a.pos.size() < 3) throw err("text X Y \"текст\"");
        String text = subst(a.pos.get(2));
        float size = (float) optNum(a, "size", 14);
        boolean bold = a.opt.containsKey("bold");
        for (int i = 3; i < a.pos.size(); i++) {
            if (a.pos.get(i).equalsIgnoreCase("bold")) bold = true;
        }
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTextSize(size * k);
        tp.setColor(optColor(a, "color", th.main));
        tp.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        float w = a.opt.containsKey("w") ? (float) optNum(a, "w", 0) : -1f;
        String shown = text;
        if (w > 0) shown = TextUtils.ellipsize(text, tp, w * k, TextUtils.TruncateAt.END).toString();
        String align = a.opt.containsKey("align") ? subst(a.opt.get("align")).toLowerCase(Locale.ROOT) : "left";
        float px = x * k;
        if (align.equals("center")) {
            tp.setTextAlign(Paint.Align.CENTER);
            px = (x + (w > 0 ? w / 2 : 0)) * k;
        } else if (align.equals("right")) {
            tp.setTextAlign(Paint.Align.RIGHT);
            px = (x + (w > 0 ? w : 0)) * k;
        }
        canvas.drawText(shown, px, y * k - tp.ascent(), tp);
    }

    private void cmdRing(Args a) {
        float cx = posNum(a, 0, "CX"), cy = posNum(a, 1, "CY"), r = posNum(a, 2, "R");
        float frac = (float) Math.max(0, Math.min(1, optNum(a, "fraction", 1)));
        float sw = (float) optNum(a, "sw", 8);
        RectF oval = new RectF((cx - r) * k, (cy - r) * k, (cx + r) * k, (cy + r) * k);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(sw * k);
        p.setColor(optColor(a, "track", th.dark ? 0x33FFFFFF : 0x22000000));
        canvas.drawArc(oval, 0, 360, false, p);
        p.setColor(optColor(a, "color", th.accent));
        if (frac > 0) canvas.drawArc(oval, -90, 360f * Math.max(frac, 0.02f), false, p);
        if (a.opt.containsKey("text")) {
            String text = subst(a.opt.get("text"));
            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTypeface(Typeface.DEFAULT_BOLD);
            tp.setTextSize((float) optNum(a, "size", r * 0.8) * k);
            tp.setColor(optColor(a, "tcolor", th.main));
            canvas.drawText(text, cx * k, cy * k - (tp.ascent() + tp.descent()) / 2f, tp);
        }
    }

    private void cmdBar(Args a) {
        float x = posNum(a, 0, "X"), y = posNum(a, 1, "Y"), w = posNum(a, 2, "W"), h = posNum(a, 3, "H");
        float frac = (float) Math.max(0, Math.min(1, optNum(a, "fraction", 1)));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(optColor(a, "track", th.dark ? 0x33FFFFFF : 0x22000000));
        canvas.drawRoundRect(new RectF(x * k, y * k, (x + w) * k, (y + h) * k), h * k / 2, h * k / 2, p);
        if (frac > 0) {
            p.setColor(optColor(a, "color", th.accent));
            float fw = Math.max(h, w * frac);
            canvas.drawRoundRect(new RectF(x * k, y * k, (x + fw) * k, (y + h) * k), h * k / 2, h * k / 2, p);
        }
    }
}
