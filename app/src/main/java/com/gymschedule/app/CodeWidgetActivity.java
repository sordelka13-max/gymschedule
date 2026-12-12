package com.gymschedule.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;

/** A sandboxed HTML/CSS/JS layout editor. These are in-app prototypes, not launcher AppWidgets. */
public class CodeWidgetActivity extends Activity {
    private EditText nameInput, codeInput;
    private WebView preview;
    private String itemId;

    private static final String STARTER = "<!doctype html>\n<html><head><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><style>\n"
            + "*{box-sizing:border-box}body{margin:0;padding:18px;background:linear-gradient(145deg,#171a22,#343b4b);color:#f5f7ff;font-family:Arial,sans-serif}\n"
            + ".accent{color:#75d8ff} .card{border:1px solid #536176;border-radius:18px;padding:16px;background:#ffffff0b}\n"
            + "</style></head><body><div class=\"card\"><div class=\"accent\">✦ MY WIDGET ✦</div>\n"
            + "<h1>Привет!</h1><p>Это твой собственный виджет.</p><button onclick=\"document.querySelector('p').textContent='Работает!'\">Нажми меня</button></div>\n"
            + "</body></html>";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        itemId = getIntent().getStringExtra("code_id");
        buildUi();
        if (itemId != null) {
            nameInput.setText(Store.p(this).getString("code_" + itemId + "_name", "Мой виджет"));
            codeInput.setText(Store.p(this).getString("code_" + itemId + "_html", STARTER));
        } else {
            codeInput.setText(STARTER);
        }
        updatePreview();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this,16), Ui.dp(this,24), Ui.dp(this,16), Ui.dp(this,24));
        scroll.addView(root);
        root.addView(Ui.label(this, "Редактор виджетов", 24, Ui.WHITE, true));
        root.addView(Ui.label(this, "HTML · CSS · JavaScript · предварительный просмотр", 12, Ui.DIM, false), Ui.lp(this,4));
        root.addView(Ui.label(this, "Название", 14, Ui.WHITE, true), Ui.lp(this,18));
        nameInput = Ui.editor(this, "Мой виджет", 1, false);
        root.addView(nameInput, Ui.lp(this,6));
        root.addView(Ui.label(this, "Код", 14, Ui.WHITE, true), Ui.lp(this,16));
        codeInput = Ui.editor(this, "", 18, true);
        codeInput.setTextSize(12);
        root.addView(codeInput, Ui.lp(this,6));
        Button previewButton = Ui.button(this, "▶ Обновить предпросмотр", 0xFF24445B, Ui.WHITE);
        root.addView(previewButton, Ui.lp(this,10));
        root.addView(Ui.label(this, "Предпросмотр", 14, Ui.WHITE, true), Ui.lp(this,16));
        preview = new WebView(this);
        preview.setBackgroundColor(0xFF171A22);
        preview.getSettings().setJavaScriptEnabled(true);
        preview.getSettings().setAllowFileAccess(false);
        preview.getSettings().setAllowContentAccess(false);
        preview.getSettings().setDomStorageEnabled(false);
        preview.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) { return true; }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String scheme = request.getUrl().getScheme();
                if (scheme != null && (scheme.equals("http") || scheme.equals("https") || scheme.equals("file") || scheme.equals("content"))) {
                    return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view, request);
            }
        });
        root.addView(preview, new LinearLayout.LayoutParams(-1, Ui.dp(this,300)));
        Button save = Ui.button(this, "Сохранить макет", AppTheme.ACCENTS[0], 0xFF07131A);
        root.addView(save, Ui.lp(this,14));
        previewButton.setOnClickListener(v -> updatePreview());
        save.setOnClickListener(v -> saveItem());
        setContentView(scroll);
    }

    private void updatePreview() {
        String html = codeInput.getText().toString();
        if (html.trim().isEmpty()) html = "<html><body style='background:#20242d;color:white;padding:20px'>Пустой макет</body></html>";
        String policy = "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; img-src data: blob:; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'none'; font-src data:; media-src data:; frame-src 'none'; form-action 'none'; base-uri 'none'\">";
        int head = html.toLowerCase(java.util.Locale.ROOT).indexOf("<head>");
        if (head >= 0) html = html.substring(0, head + 6) + policy + html.substring(head + 6);
        else html = policy + html;
        preview.loadDataWithBaseURL("https://local.invalid/", html, "text/html", "UTF-8", null);
    }

    private void saveItem() {
        String name = nameInput.getText().toString().trim();
        String html = codeInput.getText().toString();
        if (name.isEmpty() || html.trim().isEmpty()) {
            Toast.makeText(this, "Укажи название и добавь код", Toast.LENGTH_SHORT).show();
            return;
        }
        if (html.length() > 60000) {
            Toast.makeText(this, "Код слишком большой: максимум 60 000 символов", Toast.LENGTH_LONG).show();
            return;
        }
        android.content.SharedPreferences p = Store.p(this);
        if (itemId == null) {
            int n = p.getInt("code_next", 1);
            itemId = String.valueOf(n);
            String ids = p.getString("code_ids", "");
            p.edit().putInt("code_next", n + 1).putString("code_ids", ids.isEmpty() ? itemId : ids + "," + itemId).apply();
        }
        p.edit().putString("code_" + itemId + "_name", name).putString("code_" + itemId + "_html", html).apply();
        Toast.makeText(this, "Макет сохранён", Toast.LENGTH_SHORT).show();
        finish();
    }
}
