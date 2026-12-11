package com.gymschedule.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

public class EditScheduleActivity extends Activity {
    private Store.Schedule schedule;
    private String type;
    private EditText nameEt;
    private EditText textEt;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String id = getIntent().getStringExtra("id");
        if (id != null) schedule = Store.get(this, id);
        if (schedule != null) {
            type = schedule.type;
        } else {
            type = getIntent().getStringExtra("new_type");
            if (type == null) type = Store.TYPE_GYM;
        }
        boolean gym = Store.TYPE_GYM.equals(type);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 36), Ui.dp(this, 16), Ui.dp(this, 28));
        sv.addView(root);

        root.addView(Ui.label(this, schedule == null ? "Новое расписание" : "Правка расписания", 22, Ui.WHITE, true));
        root.addView(Ui.label(this, gym ? "Тип: зал" : "Тип: школа / уроки", 12, Ui.DIM, false), Ui.lp(this, 4));

        root.addView(Ui.label(this, "Название", 14, Ui.WHITE, true), Ui.lp(this, 18));
        String defName = schedule != null ? schedule.name : (gym ? "Новый зал" : "Новое расписание");
        nameEt = Ui.editor(this, defName, 1, false);
        root.addView(nameEt, Ui.lp(this, 6));

        root.addView(Ui.label(this, gym ? "Тренировки" : "Уроки", 14, Ui.WHITE, true), Ui.lp(this, 18));
        root.addView(Ui.label(this, gym
                ? "ДЕНЬ | Название · Подгруппа | эмодзи, ниже по строке упражнения"
                : "Строка с днём (ПН, ВТ...), ниже уроки: 09:00-09:40 Предмет | Коротко | Каб.",
                12, Ui.DIM, false), Ui.lp(this, 2));
        String defText = schedule != null ? schedule.text : (gym
                ? "ВТ | Грудь · Бицепс | 🔥\nЖим лёжа\nЖим гантелей\n"
                : "ПН\n09:00-09:40 Математика | Матем. | 12\n10:00-10:40 Русский язык | Рус.яз | 4\n");
        textEt = Ui.editor(this, defText, 12, true);
        root.addView(textEt, Ui.lp(this, 6));

        Button save = Ui.button(this, "Сохранить", AppTheme.ACCENTS[0], Color.BLACK);
        Button cancel = Ui.button(this, "Отмена", 0xFF2B2C33, Ui.WHITE);
        root.addView(save, Ui.lp(this, 20));
        root.addView(cancel, Ui.lp(this, 8));
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                save();
            }
        });
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });

        setContentView(sv);
    }

    private void save() {
        String name = nameEt.getText().toString().trim();
        if (name.isEmpty()) name = Store.TYPE_GYM.equals(type) ? "Зал" : "Расписание";
        String text = textEt.getText().toString();
        if (schedule == null) {
            Store.create(this, name, type, text);
        } else {
            schedule.name = name;
            schedule.text = text;
            Store.save(this, schedule);
        }
        Widgets.updateAll(this);
        Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
        finish();
    }
}
