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
        if (a == null) return;

        if (a.equals(GymRender.ACT_TOGGLE) || a.equals(GymRender.ACT_SELECT) || a.equals(GymRender.ACT_RESET)) {
            int wid = intent.getIntExtra("wid", -1);
            int dow = intent.getIntExtra("dow", -1);
            int idx = intent.getIntExtra("idx", 0);
            if (wid < 0 || dow < 0) return;
            if (a.equals(GymRender.ACT_TOGGLE)) {
                Store.toggleDone(context, wid, dow, idx);
            } else if (a.equals(GymRender.ACT_SELECT)) {
                Store.setSel(context, wid, dow);
            } else {
                Store.setDoneMask(context, wid, dow, 0);
            }
            try {
                AppWidgetManager.getInstance(context).updateAppWidget(wid, GymRender.build(context, wid));
            } catch (Exception ignored) {
            }
            return;
        }

        if (a.equals(Widgets.ACTION_REFRESH)
                || a.equals(Intent.ACTION_BOOT_COMPLETED)
                || a.equals(Intent.ACTION_TIME_CHANGED)
                || a.equals(Intent.ACTION_TIMEZONE_CHANGED)
                || a.equals(Intent.ACTION_DATE_CHANGED)
                || a.equals(Intent.ACTION_MY_PACKAGE_REPLACED)) {
            Widgets.updateAll(context);
        }
    }
}
