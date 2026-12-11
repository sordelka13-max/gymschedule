package com.gymschedule.app;

import android.content.Context;
import android.content.SharedPreferences;

final class AppTheme {
    static final int[] ACCENTS = {
            0xFF5CE1FF, 0xFF4DA3FF, 0xFFFFD60A, 0xFFFF5C8A,
            0xFF32D74B, 0xFFB07CFF, 0xFFFF9F0A, 0xFFFF453A
    };

    boolean dark;
    int bg, hl, main, dim, accent;

    static AppTheme load(Context c) {
        return load(c, -1);
    }

    static AppTheme load(Context c, int wid) {
        SharedPreferences p = Store.p(c);
        AppTheme t = new AppTheme();
        t.dark = p.getBoolean("dark", true);
        int a = p.getInt("accent", 0);
        if (wid >= 0) {
            int dm = p.getInt("w" + wid + "_dark", 0);
            if (dm == 1) t.dark = true;
            else if (dm == 2) t.dark = false;
            int wa = p.getInt("w" + wid + "_accent", -1);
            if (wa >= 0) a = wa;
        }
        if (a < 0 || a >= ACCENTS.length) a = 0;
        t.accent = ACCENTS[a];
        if (t.dark) {
            t.bg = R.drawable.bg_dark;
            t.hl = R.drawable.hl_dark;
            t.main = 0xFFFFFFFF;
            t.dim = 0xFFA0A3AE;
        } else {
            t.bg = R.drawable.bg_light;
            t.hl = R.drawable.hl_light;
            t.main = 0xFF000000;
            t.dim = 0xFF6E6E73;
        }
        return t;
    }
}
