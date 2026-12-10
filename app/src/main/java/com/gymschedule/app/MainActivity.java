package com.gymschedule.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private EditText gymEt;
    private EditText schoolEt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private Button button(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setBackgroundColor(bg);
        b.setTextColor(fg);
        return b;
    }

    private EditText editor(String value) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setTextColor(Color.WHITE);
        e.setBackgroundColor(0xFF2B2C33);
        e.setTypeface(Typeface.MONOSPACE);
        e.setTextSize(13);
        e.setMinLines(8);
        e.setGravity(Gravity.TOP | Gravity.START);
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setHorizontallyScrolling(false);
        return e;
    }

    private LinearLayout.LayoutParams lp(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        return p;
    }

    private void buildUi() {
        int white = Color.WHITE;
        int dim = 0xFFA0A3AE;

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(36), dp(16), dp(28));
        sv.addView(root);

        root.addView(label("💪 Gym Schedule", 26, white, true));
        root.addView(label("Как добавить виджет: удерживайте пустое место на рабочем столе → «Виджеты» → "
                + "«Gym Schedule» → «Зал: тренировки» или «Расписание уроков».", 13, dim, false), lp(6));

        // оформление
        root.addView(label("Оформление", 16, white, true), lp(22));
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        Button dark = button("Тёмная", 0xFF3A4C70, white);
        Button light = button("Светлая", 0xFFE5E5EA, Color.BLACK);
        themeRow.addView(dark, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        themeRow.addView(light, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(themeRow, lp(8));
        dark.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                setDark(true);
            }
        });
        light.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                setDark(false);
            }
        });

        root.addView(label("Цвет акцента", 13, dim, false), lp(12));
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < AppTheme.ACCENTS.length; i++) {
            final int idx = i;
            Button c = new Button(this);
            c.setBackgroundColor(AppTheme.ACCENTS[i]);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(40), 1);
            p.rightMargin = dp(4);
            colorRow.addView(c, p);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Store.p(MainActivity.this).edit().putInt("accent", idx).apply();
                    Widgets.updateAll(MainActivity.this);
                    Toast.makeText(MainActivity.this, "Цвет применён", Toast.LENGTH_SHORT).show();
                }
            });
        }
        root.addView(colorRow, lp(6));

        // зал
        root.addView(label("🏋️ Зал", 16, white, true), lp(24));
        root.addView(label("ДЕНЬ | Название · Подгруппа | эмодзи, ниже по строке упражнения", 12, dim, false), lp(2));
        gymEt = editor(Store.gym(this));
        root.addView(gymEt, lp(8));

        // школа
        root.addView(label("📚 Школа", 16, white, true), lp(24));
        root.addView(label("Строка с днём (ПН, ВТ...), ниже уроки: 09:00-09:40 Предмет", 12, dim, false), lp(2));
        schoolEt = editor(Store.school(this));
        root.addView(schoolEt, lp(8));

        Button save = button("Сохранить и обновить виджеты", AppTheme.ACCENTS[0], Color.BLACK);
        root.addView(save, lp(20));
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Store.p(MainActivity.this).edit()
                        .putString("gym", gymEt.getText().toString())
                        .putString("school", schoolEt.getText().toString())
                        .apply();
                Widgets.updateAll(MainActivity.this);
                Toast.makeText(MainActivity.this, "Сохранено", Toast.LENGTH_SHORT).show();
            }
        });

        Button reset = button("Сбросить к примеру", 0xFF2B2C33, white);
        root.addView(reset, lp(8));
        reset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                gymEt.setText(Store.DEFAULT_GYM);
                schoolEt.setText(Store.DEFAULT_SCHOOL);
                Toast.makeText(MainActivity.this, "Нажмите «Сохранить»", Toast.LENGTH_SHORT).show();
            }
        });

        setContentView(sv);
    }

    private void setDark(boolean dark) {
        Store.p(this).edit().putBoolean("dark", dark).apply();
        Widgets.updateAll(this);
        Toast.makeText(this, dark ? "Тёмная тема" : "Светлая тема", Toast.LENGTH_SHORT).show();
    }
}
