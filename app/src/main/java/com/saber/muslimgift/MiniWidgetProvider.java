package com.saber.muslimgift;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class MiniWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        MiniStatusUtil.refreshWidget(context);
    }

    @Override
    public void onEnabled(Context context) {
        MiniStatusScheduler.schedule(context);
        MiniStatusUtil.refresh(context);
    }

    @Override
    public void onDisabled(Context context) {
        MiniStatusScheduler.cancel(context);
    }

    public static boolean pin(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                AppWidgetManager manager = AppWidgetManager.getInstance(context);
                if (manager != null && manager.isRequestPinAppWidgetSupported()) {
                    ComponentName provider = new ComponentName(context, MiniWidgetProvider.class);
                    return manager.requestPinAppWidget(provider, null, null);
                }
            } catch (Exception ignored) {}
        }
        return false;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && MiniStatusScheduler.ACTION_REFRESH.equals(intent.getAction())) {
            MiniStatusScheduler.schedule(context);
            MiniStatusUtil.refresh(context);
        }
    }
}
