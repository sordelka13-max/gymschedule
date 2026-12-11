package com.gymschedule.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

public class LessonWidget extends AppWidgetProvider {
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
}
