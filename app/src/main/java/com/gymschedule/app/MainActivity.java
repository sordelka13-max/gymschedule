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

        // ---------- шаблоны виджетов (код) ----------
        root.addView(Ui.label(this, "Свои виджеты (код)", 18, Ui.WHITE, true), Ui.lp(this, 28));
        root.addView(Ui.label(this, "Вставляйте код шаблона, смотрите предпросмотр и создавайте любые виджеты. Справка и примеры внутри редактора.",
                12, Ui.DIM, false), Ui.lp(this, 4));
        for (final Store.Template t : Store.templates(this)) {
            LinearLayout trow = new LinearLayout(this);
            trow.setOrientation(LinearLayout.HORIZONTAL);
            trow.setGravity(Gravity.CENTER_VERTICAL);
            trow.setBackgroundColor(Ui.CARD);
            trow.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
            LinearLayout tinfo = new LinearLayout(this);
            tinfo.setOrientation(LinearLayout.VERTICAL);
            tinfo.addView(Ui.label(this, t.name, 15, Ui.WHITE, true));
            tinfo.addView(Ui.label(this, "Шаблон · " + (Store.TYPE_SCHOOL.equals(ScriptEngine.dataType(t.code)) ? "данные уроков" : "данные зала"),
                    12, Ui.DIM, false));
            trow.addView(tinfo, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            Button tedit = Ui.smallButton(this, "Править", 0xFF3A4C70, Ui.WHITE);
            Button tdel = Ui.smallButton(this, "Удалить", 0xFF4A2B2B, Ui.WHITE);
            trow.addView(tedit);
            trow.addView(tdel);
            root.addView(trow, Ui.lp(this, 8));
            tedit.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, TemplateEditActivity.class).putExtra("id", t.id));
                }
            });
            tdel.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Удалить шаблон «" + t.name + "»?")
                            .setPositiveButton("Удалить", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int which) {
                                    Store.deleteTemplate(MainActivity.this, t.id);
                                    Widgets.updateAll(MainActivity.this);
                                    buildUi();
                                }
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                }
            });
        }
        Button newTpl = Ui.button(this, "+ Новый шаблон (код)", AppTheme.ACCENTS[5], Color.BLACK);
        root.addView(newTpl, Ui.lp(this, 12));
        newTpl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TemplateEditActivity.class));
            }
        });

        // ---------- новые виджеты ----------
        root.addView(Ui.label(this, "Добавить виджет", 18, Ui.WHITE, true), Ui.lp(this, 28));
        root.addView(Ui.label(this, "Телефон попросит подтвердить добавление на рабочий стол, затем откроется настройка виджета.",
                12, Ui.DIM, false), Ui.lp(this, 4));
        addPinButton(root, "Виджет «Зал: тренировки»", GymWidget.class);
        addPinButton(root, "Виджет «Расписание уроков»", SchoolWidget.class);
        addPinButton(root, "Виджет «Урок (компакт)»", LessonWidget.class);
        addPinButton(root, "Виджет «Свой (код)»", CustomWidget.class);

        // ---------- уже на рабочем столе ----------
        root.addView(Ui.label(this, "Виджеты на рабочем столе", 18, Ui.WHITE, true), Ui.lp(this, 28));
        placedCount = 0;
        AppWidgetManager am = AppWidgetManager.getInstance(this);
        addPlaced(root, am, GymWidget.class, "Зал", Store.TYPE_GYM);
        addPlaced(root, am, SchoolWidget.class, "Расписание", Store.TYPE_SCHOOL);
        addPlaced(root, am, LessonWidget.class, "Урок", Store.TYPE_SCHOOL);
        addPlaced(root, am, CustomWidget.class, "Свой (код)", "custom");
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
            info.addView(Ui.label(this, "custom".equals(type) ? "Шаблон: " + Store.templateNameFor(this, id)
                    : "Расписание: " + Store.nameFor(this, id, type), 12, Ui.DIM, false));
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
