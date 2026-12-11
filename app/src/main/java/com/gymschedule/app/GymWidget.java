package com.gymschedule.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

public class GymWidget extends AppWidgetProvider {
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

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String a = intent == null ? null : intent.getAction();
        if (a != null && (a.equals(Widgets.ACTION_REFRESH)
                || a.equals(Intent.ACTION_BOOT_COMPLETED)
                || a.equals(Intent.ACTION_TIME_CHANGED)
                || a.equals(Intent.ACTION_TIMEZONE_CHANGED)
                || a.equals(Intent.ACTION_DATE_CHANGED)
                || a.equals(Intent.ACTION_MY_PACKAGE_REPLACED))) {
            Widgets.updateAll(context);
        }
    }
}
