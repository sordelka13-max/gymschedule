package com.gymschedule.app;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;

import java.util.List;

public class WidgetConfigActivity extends Activity {
    private int wid = AppWidgetManager.INVALID_APPWIDGET_ID;
    private String type = Store.TYPE_SCHOOL;
    private String chosenSched;
    private String chosenTpl;
    private boolean custom;
    private int darkMode;
    private int accent;
    private Button[] accentButtons;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setResult(RESULT_CANCELED);

        Intent in = getIntent();
        if (in != null && in.getExtras() != null) {
            wid = in.getExtras().getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }
        if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        try {
            AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(wid);
            if (info != null && info.provider.getClassName().endsWith("GymWidget")) type = Store.TYPE_GYM;
            if (info != null && info.provider.getClassName().endsWith("CustomWidget")) custom = true;
        } catch (Exception ignored) {
        }

        if (custom) {
            Store.Template ct = Store.templateFor(this, wid);
            chosenTpl = ct == null ? null : ct.id;
            chosenSched = Store.p(this).getString("w" + wid + "_sched", null);
        } else {
            Store.Schedule cur = Store.scheduleFor(this, wid, type);
            chosenSched = cur == null ? null : cur.id;
        }
        darkMode = Store.p(this).getInt("w" + wid + "_dark", 0);
        accent = Store.p(this).getInt("w" + wid + "_accent", -1);
        buildUi();
    }

    private void buildUi() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 36), Ui.dp(this, 16), Ui.dp(this, 28));
        sv.addView(root);

        root.addView(Ui.label(this, "Настройка виджета", 22, Ui.WHITE, true));

        if (custom) {
            root.addView(Ui.label(this, "Шаблон (код)", 14, Ui.WHITE, true), Ui.lp(this, 20));
            RadioGroup tg0 = new RadioGroup(this);
            for (Store.Template t : Store.templates(this)) {
                RadioButton rb = new RadioButton(this);
                rb.setId(View.generateViewId());
                rb.setText(t.name);
                rb.setTextColor(Ui.WHITE);
                rb.setTag(t.id);
                tg0.addView(rb);
                if (t.id.equals(chosenTpl)) rb.setChecked(true);
            }
            root.addView(tg0, Ui.lp(this, 6));
            tg0.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
                public void onCheckedChanged(RadioGroup g, int checkedId) {
                    View v = g.findViewById(checkedId);
                    if (v != null && v.getTag() != null) chosenTpl = (String) v.getTag();
                }
            });
        }

        // расписание
        root.addView(Ui.label(this, "Какое расписание показывать", 14, Ui.WHITE, true), Ui.lp(this, 20));
        List<Store.Schedule> all = Store.all(this);
        RadioGroup rg = new RadioGroup(this);
        int count = 0;
        for (Store.Schedule s : all) {
            if (!custom && !s.type.equals(type)) continue;
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(custom ? s.name + (Store.TYPE_GYM.equals(s.type) ? "  (зал)" : "  (уроки)") : s.name);
            rb.setTextColor(Ui.WHITE);
            rb.setTag(s.id);
            rg.addView(rb);
            if (s.id.equals(chosenSched)) rb.setChecked(true);
            count++;
        }
        if (count == 0) {
            root.addView(Ui.label(this, "Нет подходящих расписаний. Создайте расписание в приложении.", 13, Ui.DIM, false), Ui.lp(this, 6));
        } else {
            root.addView(rg, Ui.lp(this, 6));
            rg.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
                public void onCheckedChanged(RadioGroup g, int checkedId) {
                    View v = g.findViewById(checkedId);
                    if (v != null && v.getTag() != null) chosenSched = (String) v.getTag();
                }
            });
        }

        // тема
        root.addView(Ui.label(this, "Тема", 14, Ui.WHITE, true), Ui.lp(this, 20));
        RadioGroup tg = new RadioGroup(this);
        String[] names = {"Как в приложении", "Тёмная", "Светлая"};
        for (int i = 0; i < names.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(names[i]);
            rb.setTextColor(Ui.WHITE);
            rb.setTag(i);
            tg.addView(rb);
            if (i == darkMode) rb.setChecked(true);
        }
        root.addView(tg, Ui.lp(this, 6));
        tg.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            public void onCheckedChanged(RadioGroup g, int checkedId) {
                View v = g.findViewById(checkedId);
                if (v != null && v.getTag() != null) darkMode = (Integer) v.getTag();
            }
        });

        // цвет
        root.addView(Ui.label(this, "Цвет акцента", 14, Ui.WHITE, true), Ui.lp(this, 20));
        Button auto = Ui.button(this, "Как в приложении", 0xFF2B2C33, Ui.WHITE);
        root.addView(auto, Ui.lp(this, 6));
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        accentButtons = new Button[AppTheme.ACCENTS.length];
        for (int i = 0; i < AppTheme.ACCENTS.length; i++) {
            final int idx = i;
            Button c = new Button(this);
            c.setBackgroundColor(AppTheme.ACCENTS[i]);
            c.setTextColor(Color.BLACK);
            accentButtons[i] = c;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1);
            p.rightMargin = Ui.dp(this, 4);
            colorRow.addView(c, p);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    accent = idx;
                    refreshAccent();
                }
            });
        }
        root.addView(colorRow, Ui.lp(this, 8));
        auto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                accent = -1;
                refreshAccent();
            }
        });
        refreshAccent();

        Button done = Ui.button(this, "Готово", AppTheme.ACCENTS[0], Color.BLACK);
        root.addView(done, Ui.lp(this, 24));
        done.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Store.saveWidget(WidgetConfigActivity.this, wid, chosenSched, darkMode, accent);
                if (custom) Store.setTemplate(WidgetConfigActivity.this, wid, chosenTpl);
                Widgets.updateAll(WidgetConfigActivity.this);
                Intent r = new Intent();
                r.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid);
                setResult(RESULT_OK, r);
                finish();
            }
        });

        setContentView(sv);
    }

    private void refreshAccent() {
        if (accentButtons == null) return;
        for (int i = 0; i < accentButtons.length; i++) {
            accentButtons[i].setText(i == accent ? "✓" : "");
        }
    }
}
