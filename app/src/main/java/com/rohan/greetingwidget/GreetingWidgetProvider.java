package com.rohan.greetingwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.View;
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

        int bgMode = prefs.getInt(WidgetPrefs.KEY_BG_MODE, WidgetPrefs.BG_TRANSPARENT);
        int bgColor = Color.TRANSPARENT;
        if (bgMode == WidgetPrefs.BG_AUTO_THEME) {
            bgColor = WidgetPrefs.resolveAutoBgColor(context);
        } else if (bgMode == WidgetPrefs.BG_CUSTOM) {
            bgColor = prefs.getInt(WidgetPrefs.KEY_BG_COLOR, Color.parseColor("#CC1E242E"));
        }

        int fontIndex = prefs.getInt(WidgetPrefs.KEY_FONT, 0);
        int layoutId = WidgetPrefs.getWidgetLayout(fontIndex);
        String greeting = getGreeting();

        String text1 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_1, "Hello Rohan,"), greeting);
        String text2 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_2, "{greeting}"), greeting);
        String text3 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_3, ""), greeting);

        boolean showDate = prefs.getBoolean(WidgetPrefs.KEY_SHOW_DATE, true);
        boolean showTime = prefs.getBoolean(WidgetPrefs.KEY_SHOW_TIME, true);

        for (int widgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), layoutId);

            // Background with rounded corners
            if (bgMode == WidgetPrefs.BG_TRANSPARENT) {
                views.setViewVisibility(R.id.widget_bg, View.GONE);
            } else {
                views.setViewVisibility(R.id.widget_bg, View.VISIBLE);
                views.setImageViewResource(R.id.widget_bg, R.drawable.widget_bg_rounded);
                views.setInt(R.id.widget_bg, "setColorFilter", bgColor);
                views.setInt(R.id.widget_bg, "setImageAlpha", Color.alpha(bgColor));
            }

            // Lines 1–3 with full Bold / Italic / Underline / Normal support via SpannableString
            applyTextLine(views, R.id.tv_line1, text1, prefs, "l1");
            applyTextLine(views, R.id.tv_line2, text2, prefs, "l2");
            applyTextLine(views, R.id.tv_line3, text3, prefs, "l3");

            // Date TextClock
            views.setViewVisibility(R.id.tv_date, showDate ? View.VISIBLE : View.GONE);
            if (showDate) {
                applyClockStyle(views, R.id.tv_date, prefs, "date");
            }

            // Time TextClock
            views.setViewVisibility(R.id.tv_time, showTime ? View.VISIBLE : View.GONE);
            if (showTime) {
                applyClockStyle(views, R.id.tv_time, prefs, "time");
            }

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

    private void applyTextLine(RemoteViews views, int viewId, String text, SharedPreferences prefs, String slot) {
        if (text == null || text.trim().isEmpty()) {
            views.setViewVisibility(viewId, View.GONE);
            return;
        }
        views.setViewVisibility(viewId, View.VISIBLE);

        boolean bold = WidgetPrefs.isBold(prefs, slot, WidgetPrefs.defaultBoldFor(slot));
        boolean italic = WidgetPrefs.isItalic(prefs, slot, false);
        boolean underline = WidgetPrefs.isUnderline(prefs, slot, false);

        SpannableString span = new SpannableString(text);
        if (bold && italic) {
            span.setSpan(new StyleSpan(Typeface.BOLD_ITALIC), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (bold) {
            span.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (italic) {
            span.setSpan(new StyleSpan(Typeface.ITALIC), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (underline) {
            span.setSpan(new UnderlineSpan(), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        views.setTextViewText(viewId, span);
        views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP,
                WidgetPrefs.getSize(prefs, slot, WidgetPrefs.defaultSizeFor(slot)));
        views.setTextColor(viewId,
                WidgetPrefs.getColor(prefs, slot, WidgetPrefs.defaultColorFor(slot)));
    }

    private void applyClockStyle(RemoteViews views, int viewId, SharedPreferences prefs, String slot) {
        boolean bold = WidgetPrefs.isBold(prefs, slot, WidgetPrefs.defaultBoldFor(slot));
        boolean underline = WidgetPrefs.isUnderline(prefs, slot, false);

        int flags = Paint.ANTI_ALIAS_FLAG;
        if (bold) flags |= Paint.FAKE_BOLD_TEXT_FLAG;
        if (underline) flags |= Paint.UNDERLINE_TEXT_FLAG;

        views.setInt(viewId, "setPaintFlags", flags);
        views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP,
                WidgetPrefs.getSize(prefs, slot, WidgetPrefs.defaultSizeFor(slot)));
        views.setTextColor(viewId,
                WidgetPrefs.getColor(prefs, slot, WidgetPrefs.defaultColorFor(slot)));
    }

    public static String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good Morning";
        if (hour < 17) return "Good Afternoon";
        return "Good Evening";
    }
}
