package com.rohan.greetingwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.TypedValue;
import android.widget.RemoteViews;

import java.util.Calendar;

public class GreetingWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "com.rohan.greetingwidget.ACTION_REFRESH";

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            ComponentName cn = new ComponentName(context, GreetingWidgetProvider.class);
            int[] ids = manager.getAppWidgetIds(cn);
            if (ids != null && ids.length > 0) {
                onUpdate(context, manager, ids);
            }
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        SharedPreferences prefs = WidgetPrefs.get(context);

        String name = prefs.getString(WidgetPrefs.KEY_NAME, WidgetPrefs.DEFAULT_NAME);
        if (name == null || name.trim().isEmpty()) {
            name = WidgetPrefs.DEFAULT_NAME;
        }
        int fontIndex = prefs.getInt(WidgetPrefs.KEY_FONT, WidgetPrefs.DEFAULT_FONT);

        int size1 = prefs.getInt(WidgetPrefs.KEY_SIZE_1, WidgetPrefs.DEFAULT_SIZE_1);
        int size2 = prefs.getInt(WidgetPrefs.KEY_SIZE_2, WidgetPrefs.DEFAULT_SIZE_2);
        int size3 = prefs.getInt(WidgetPrefs.KEY_SIZE_3, WidgetPrefs.DEFAULT_SIZE_3);

        int color1 = WidgetPrefs.parseColorSafe(
                prefs.getString(WidgetPrefs.KEY_COLOR_1, WidgetPrefs.DEFAULT_COLOR_1),
                WidgetPrefs.DEFAULT_COLOR_1
        );
        int color2 = WidgetPrefs.parseColorSafe(
                prefs.getString(WidgetPrefs.KEY_COLOR_2, WidgetPrefs.DEFAULT_COLOR_2),
                WidgetPrefs.DEFAULT_COLOR_2
        );
        int color3 = WidgetPrefs.parseColorSafe(
                prefs.getString(WidgetPrefs.KEY_COLOR_3, WidgetPrefs.DEFAULT_COLOR_3),
                WidgetPrefs.DEFAULT_COLOR_3
        );

        String greeting = getGreeting();
        int layoutId = WidgetPrefs.getWidgetLayout(fontIndex);

        for (int widgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), layoutId);

            views.setTextViewText(R.id.tv_hello, "Hello " + name.trim() + ",");
            views.setTextViewText(R.id.tv_greeting, greeting);

            views.setTextViewTextSize(R.id.tv_hello, TypedValue.COMPLEX_UNIT_SP, size1);
            views.setTextViewTextSize(R.id.tv_greeting, TypedValue.COMPLEX_UNIT_SP, size2);
            views.setTextViewTextSize(R.id.tv_datetime, TypedValue.COMPLEX_UNIT_SP, size3);

            views.setTextColor(R.id.tv_hello, color1);
            views.setTextColor(R.id.tv_greeting, color2);
            views.setTextColor(R.id.tv_datetime, color3);

            Intent refreshIntent = new Intent(context, GreetingWidgetProvider.class);
            refreshIntent.setAction(ACTION_REFRESH);
            PendingIntent pi = PendingIntent.getBroadcast(
                    context,
                    0,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            views.setOnClickPendingIntent(R.id.widget_root, pi);

            appWidgetManager.updateAppWidget(widgetId, views);
        }
    }

    public static String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good Morning";
        if (hour < 17) return "Good Afternoon";
        return "Good Evening";
    }
}
