package com.gymschedule.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private int placedCount;

    @Override
    protected void onResume() {
        super.onResume();
        Store.ensureInit(this);
        buildUi();
    }

    private void buildUi() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 36), Ui.dp(this, 16), Ui.dp(this, 28));
        sv.addView(root);

        root.addView(Ui.label(this, "💪 Gym Schedule", 26, Ui.WHITE, true));
        root.addView(Ui.label(this, "Создавайте расписания, добавляйте виджеты и настраивайте каждый из них отдельно.",
                13, Ui.DIM, false), Ui.lp(this, 6));

        // ---------- расписания ----------
        root.addView(Ui.label(this, "Расписания", 18, Ui.WHITE, true), Ui.lp(this, 22));
        for (final Store.Schedule s : Store.all(this)) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(Ui.CARD);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.addView(Ui.label(this, s.name, 15, Ui.WHITE, true));
            info.addView(Ui.label(this, Store.TYPE_GYM.equals(s.type) ? "Зал" : "Школа / уроки", 12, Ui.DIM, false));
            row.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button edit = Ui.smallButton(this, "Править", 0xFF3A4C70, Ui.WHITE);
            Button del = Ui.smallButton(this, "Удалить", 0xFF4A2B2B, Ui.WHITE);
            row.addView(edit);
            row.addView(del);
            root.addView(row, Ui.lp(this, 8));

            edit.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, EditScheduleActivity.class).putExtra("id", s.id));
                }
            });
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Удалить «" + s.name + "»?")
                            .setPositiveButton("Удалить", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int which) {
                                    Store.delete(MainActivity.this, s.id);
                                    Widgets.updateAll(MainActivity.this);
                                    buildUi();
                                }
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                }
            });
        }

        Button newGym = Ui.button(this, "+ Новое расписание зала", AppTheme.ACCENTS[0], Color.BLACK);
        Button newSchool = Ui.button(this, "+ Новое расписание уроков", AppTheme.ACCENTS[1], Color.BLACK);
        root.addView(newGym, Ui.lp(this, 12));
        root.addView(newSchool, Ui.lp(this, 4));
        newGym.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, EditScheduleActivity.class)
                        .putExtra("new_type", Store.TYPE_GYM));
            }
        });
        newSchool.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, EditScheduleActivity.class)
                        .putExtra("new_type", Store.TYPE_SCHOOL));
            }
        });

        // ---------- новые виджеты ----------
        root.addView(Ui.label(this, "Добавить виджет", 18, Ui.WHITE, true), Ui.lp(this, 28));
        root.addView(Ui.label(this, "Телефон попросит подтвердить добавление на рабочий стол, затем откроется настройка виджета.",
                12, Ui.DIM, false), Ui.lp(this, 4));
        addPinButton(root, "Виджет «Зал: тренировки»", GymWidget.class);
        addPinButton(root, "Виджет «Расписание уроков»", SchoolWidget.class);
        addPinButton(root, "Виджет «Урок (компакт)»", LessonWidget.class);

        // ---------- собственные HTML-макеты ----------
        root.addView(Ui.label(this, "Мои кодовые макеты", 18, Ui.WHITE, true), Ui.lp(this, 24));
        root.addView(Ui.label(this, "Создавай и редактируй свои макеты на HTML, CSS и JavaScript. Предпросмотр работает внутри приложения.", 12, Ui.DIM, false), Ui.lp(this, 4));
        Button newCode = Ui.button(this, "+ Создать свой макет", 0xFF24445B, Ui.WHITE);
        root.addView(newCode, Ui.lp(this, 8));
        newCode.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, CodeWidgetActivity.class)));
        String codeIds = Store.p(this).getString("code_ids", "");
        if (!codeIds.isEmpty()) {
            for (final String codeId : codeIds.split(",")) {
                if (codeId.isEmpty()) continue;
                LinearLayout codeRow = new LinearLayout(this);
                codeRow.setOrientation(LinearLayout.HORIZONTAL);
                codeRow.setGravity(Gravity.CENTER_VERTICAL);
                codeRow.setBackgroundColor(Ui.CARD);
                codeRow.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
                String codeName = Store.p(this).getString("code_" + codeId + "_name", "Мой макет");
                codeRow.addView(Ui.label(this, codeName, 14, Ui.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
                Button editCode = Ui.smallButton(this, "Открыть", 0xFF3A4C70, Ui.WHITE);
                Button deleteCode = Ui.smallButton(this, "Удалить", 0xFF4A2B2B, Ui.WHITE);
                codeRow.addView(editCode); codeRow.addView(deleteCode);
                root.addView(codeRow, Ui.lp(this, 6));
                editCode.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, CodeWidgetActivity.class).putExtra("code_id", codeId)));
                deleteCode.setOnClickListener(v -> new AlertDialog.Builder(MainActivity.this).setTitle("Удалить макет?")
                    .setPositiveButton("Удалить", (d, w) -> {
                        StringBuilder keep = new StringBuilder();
                        for (String x : Store.p(MainActivity.this).getString("code_ids", "").split(",")) {
                            if (x.isEmpty() || x.equals(codeId)) continue;
                            if (keep.length() > 0) keep.append(','); keep.append(x);
                        }
                        Store.p(MainActivity.this).edit().putString("code_ids", keep.toString())
                            .remove("code_" + codeId + "_name").remove("code_" + codeId + "_html").apply();
                        buildUi();
                    }).setNegativeButton("Отмена", null).show());
            }
        }

        // ---------- уже на рабочем столе ----------
        root.addView(Ui.label(this, "Виджеты на рабочем столе", 18, Ui.WHITE, true), Ui.lp(this, 28));
        placedCount = 0;
        AppWidgetManager am = AppWidgetManager.getInstance(this);
        addPlaced(root, am, GymWidget.class, "Зал", Store.TYPE_GYM);
        addPlaced(root, am, SchoolWidget.class, "Расписание", Store.TYPE_SCHOOL);
        addPlaced(root, am, LessonWidget.class, "Урок", Store.TYPE_SCHOOL);
        if (placedCount == 0) {
            root.addView(Ui.label(this, "Пока нет ни одного виджета.", 13, Ui.DIM, false), Ui.lp(this, 6));
        }

        // ---------- оформление по умолчанию ----------
        root.addView(Ui.label(this, "Оформление по умолчанию", 18, Ui.WHITE, true), Ui.lp(this, 28));
        root.addView(Ui.label(this, "Применяется к виджетам, у которых выбрано «как в приложении».", 12, Ui.DIM, false), Ui.lp(this, 4));
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        Button dark = Ui.button(this, "Тёмная", 0xFF3A4C70, Ui.WHITE);
        Button light = Ui.button(this, "Светлая", 0xFFE5E5EA, Color.BLACK);
        themeRow.addView(dark, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        themeRow.addView(light, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(themeRow, Ui.lp(this, 8));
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

        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < AppTheme.ACCENTS.length; i++) {
            final int idx = i;
            Button c = new Button(this);
            c.setBackgroundColor(AppTheme.ACCENTS[i]);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1);
            p.rightMargin = Ui.dp(this, 4);
            colorRow.addView(c, p);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Store.p(MainActivity.this).edit().putInt("accent", idx).apply();
                    Widgets.updateAll(MainActivity.this);
                    Toast.makeText(MainActivity.this, "Цвет применён", Toast.LENGTH_SHORT).show();
                }
            });
        }
        root.addView(colorRow, Ui.lp(this, 10));

        setContentView(sv);
    }

    private void addPinButton(LinearLayout root, String text, final Class<?> cls) {
        Button b = Ui.button(this, text, 0xFF2B2C33, Ui.WHITE);
        root.addView(b, Ui.lp(this, 8));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pin(cls);
            }
        });
    }

    private void pin(Class<?> cls) {
        try {
            AppWidgetManager am = AppWidgetManager.getInstance(this);
            if (Build.VERSION.SDK_INT >= 26 && am.isRequestPinAppWidgetSupported()) {
                am.requestPinAppWidget(new ComponentName(this, cls), null, null);
                return;
            }
        } catch (Exception ignored) {
        }
        Toast.makeText(this, "Лаунчер не умеет добавлять сам. Удерживайте пустое место на рабочем столе → «Виджеты» → Gym Schedule.",
                Toast.LENGTH_LONG).show();
    }

    private void addPlaced(LinearLayout root, AppWidgetManager am, Class<?> cls, String kind, String type) {
        for (final int id : am.getAppWidgetIds(new ComponentName(this, cls))) {
            placedCount++;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(Ui.CARD);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.addView(Ui.label(this, kind, 15, Ui.WHITE, true));
            info.addView(Ui.label(this, "Расписание: " + Store.nameFor(this, id, type), 12, Ui.DIM, false));
            row.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button cfg = Ui.smallButton(this, "Настроить", 0xFF3A4C70, Ui.WHITE);
            row.addView(cfg);
            root.addView(row, Ui.lp(this, 8));
            cfg.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, WidgetConfigActivity.class)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
                }
            });
        }
    }

    private void setDark(boolean dark) {
        Store.p(this).edit().putBoolean("dark", dark).apply();
        Widgets.updateAll(this);
        Toast.makeText(this, dark ? "Тёмная тема" : "Светлая тема", Toast.LENGTH_SHORT).show();
    }
}
