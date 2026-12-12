package com.gymschedule.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.graphics.Bitmap;
import android.widget.RemoteViews;

public class CustomWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        Widgets.updateAll(context);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        Store.forgetWidgets(context, ids);
    }

    @Override
    public void onEnabled(Context context) {
        Widgets.updateAll(context);
    }

    static RemoteViews build(Context ctx, int wid) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.custom_widget);
        AppTheme th = AppTheme.load(ctx, wid);
        Store.Template t = Store.templateFor(ctx, wid);
        String code = t == null ? Examples.GYM : t.code;
        ScriptEngine.Result r = ScriptEngine.render(ctx, code, wid, th);
        Bitmap b = r.bitmap != null ? r.bitmap : ScriptEngine.errorBitmap(r.error);
        rv.setImageViewBitmap(R.id.c_img, b);
        rv.setOnClickPendingIntent(R.id.c_root, Widgets.openApp(ctx, 30));
        return rv;
    }
}
