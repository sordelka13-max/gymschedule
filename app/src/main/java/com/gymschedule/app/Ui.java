package com.gymschedule.app;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int WHITE = 0xFFFFFFFF;
    static final int DIM = 0xFFA0A3AE;
    static final int CARD = 0xFF23242B;

    static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static TextView label(Context c, String text, int size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static Button button(Context c, String text, int bg, int fg) {
        Button b = new Button(c);
        b.setText(text);
        b.setAllCaps(false);
        b.setBackgroundColor(bg);
        b.setTextColor(fg);
        return b;
    }

    static Button smallButton(Context c, String text, int bg, int fg) {
        Button b = button(c, text, bg, fg);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setTextSize(12);
        b.setPadding(dp(c, 10), 0, dp(c, 10), 0);
        return b;
    }

    static EditText editor(Context c, String value, int minLines, boolean multiline) {
        EditText e = new EditText(c);
        e.setText(value);
        e.setTextColor(WHITE);
        e.setBackgroundColor(CARD);
        e.setTextSize(13);
        e.setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10));
        if (multiline) {
            e.setTypeface(Typeface.MONOSPACE);
            e.setMinLines(minLines);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setHorizontallyScrolling(false);
        } else {
            e.setSingleLine(true);
        }
        return e;
    }

    static LinearLayout.LayoutParams lp(Context c, int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, topDp);
        return p;
    }
}
