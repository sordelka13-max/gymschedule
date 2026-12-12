package com.gymschedule.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class TemplateEditActivity extends Activity {
    private Store.Template tpl;
    private EditText nameEt;
    private EditText codeEt;
    private ImageView preview;
    private TextView errTv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String id = getIntent().getStringExtra("id");
        if (id != null) tpl = Store.getTemplate(this, id);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 36), Ui.dp(this, 16), Ui.dp(this, 28));
        sv.addView(root);

        root.addView(Ui.label(this, tpl == null ? "Новый шаблон" : "Правка шаблона", 22, Ui.WHITE, true));
        root.addView(Ui.label(this, "Вставьте или напишите код, нажмите «Проверить» и смотрите результат ниже.", 12, Ui.DIM, false), Ui.lp(this, 4));

        root.addView(Ui.label(this, "Название", 14, Ui.WHITE, true), Ui.lp(this, 16));
        nameEt = Ui.editor(this, tpl == null ? "Мой виджет" : tpl.name, 1, false);
        root.addView(nameEt, Ui.lp(this, 6));

        root.addView(Ui.label(this, "Код шаблона", 14, Ui.WHITE, true), Ui.lp(this, 16));
        codeEt = Ui.editor(this, tpl == null ? Examples.GYM : tpl.code, 14, true);
        codeEt.setTextSize(12);
        root.addView(codeEt, Ui.lp(this, 6));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button check = Ui.button(this, "Проверить", AppTheme.ACCENTS[0], Color.BLACK);
        Button help = Ui.button(this, "Справка", 0xFF3A4C70, Ui.WHITE);
        row1.addView(check, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row1.addView(help, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(row1, Ui.lp(this, 10));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button exGym = Ui.button(this, "Пример: зал", 0xFF2B2C33, Ui.WHITE);
        Button exSchool = Ui.button(this, "Пример: уроки", 0xFF2B2C33, Ui.WHITE);
        row2.addView(exGym, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row2.addView(exSchool, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(row2, Ui.lp(this, 4));

        errTv = Ui.label(this, "", 13, 0xFFFF6B6B, true);
        root.addView(errTv, Ui.lp(this, 12));

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackgroundColor(0xFF0A0B0E);
        preview.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        root.addView(preview, Ui.lp(this, 6));

        Button save = Ui.button(this, "Сохранить", AppTheme.ACCENTS[4], Color.BLACK);
        Button cancel = Ui.button(this, "Закрыть", 0xFF2B2C33, Ui.WHITE);
        root.addView(save, Ui.lp(this, 18));
        root.addView(cancel, Ui.lp(this, 8));

        check.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                doPreview();
            }
        });
        help.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showHelp();
            }
        });
        exGym.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                codeEt.setText(Examples.GYM);
                doPreview();
            }
        });
        exSchool.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                codeEt.setText(Examples.SCHOOL);
                doPreview();
            }
        });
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
        doPreview();
    }

    private void doPreview() {
        ScriptEngine.Result r = ScriptEngine.render(this, codeEt.getText().toString(), -1, AppTheme.load(this, -1));
        if (r.error != null) {
            errTv.setText(r.error);
            preview.setImageBitmap(ScriptEngine.errorBitmap(r.error));
        } else {
            errTv.setText("");
            preview.setImageBitmap(r.bitmap);
        }
    }

    private void showHelp() {
        ScrollView s = new ScrollView(this);
        TextView t = new TextView(this);
        t.setText(Examples.HELP);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextSize(12);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        s.addView(t);
        new AlertDialog.Builder(this).setTitle("Справка по шаблонам").setView(s).setPositiveButton("Закрыть", null).show();
    }

    private void save() {
        String name = nameEt.getText().toString().trim();
        if (name.isEmpty()) name = "Мой виджет";
        String code = codeEt.getText().toString();
        if (tpl == null) {
            tpl = Store.createTemplate(this, name, code);
        } else {
            tpl.name = name;
            tpl.code = code;
            Store.saveTemplate(this, tpl);
        }
        Widgets.updateAll(this);
        Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
    }
}
