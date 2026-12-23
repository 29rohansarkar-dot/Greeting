package com.rohan.greetingwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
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
    private static final int ALARM_REQ_CODE = 7001;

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
    public void onDisabled(Context context) {
        super.onDisabled(context);
        cancelMinuteAlarm(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        SharedPreferences prefs = WidgetPrefs.get(context);

        int bgMode = prefs.getInt(WidgetPrefs.KEY_BG_MODE, WidgetPrefs.BG_TRANSPARENT);
        int bgColor = Color.TRANSPARENT;
        Bitmap bgImageBitmap = null;

        if (bgMode == WidgetPrefs.BG_AUTO_THEME) {
            bgColor = WidgetPrefs.resolveAutoBgColor(context);
        } else if (bgMode == WidgetPrefs.BG_CUSTOM) {
            bgColor = prefs.getInt(WidgetPrefs.KEY_BG_COLOR, Color.parseColor("#CC1E242E"));
        } else if (bgMode == WidgetPrefs.BG_IMAGE && ImageBgProcessor.hasImage(context)) {
            int brightness = prefs.getInt(WidgetPrefs.KEY_BG_BRIGHTNESS, 100);
            int blur = prefs.getInt(WidgetPrefs.KEY_BG_BLUR, 0);
            bgImageBitmap = ImageBgProcessor.process(context, brightness, blur, 24);
        }

        int fontIndex = prefs.getInt(WidgetPrefs.KEY_FONT, 0);
        String customFontFile = prefs.getString(WidgetPrefs.KEY_CUSTOM_FONT_FILE, "");
        boolean useCustomFont = customFontFile != null && !customFontFile.isEmpty()
                && FontManager.loadCustomTypeface(context, customFontFile, false, false) != null;

        int layoutId = WidgetPrefs.getWidgetLayout(useCustomFont ? 0 : fontIndex);
        String greeting = getGreeting();

        Bitmap customBitmap = null;
        if (useCustomFont) {
            customBitmap = CustomFontRenderer.render(context, prefs, customFontFile, greeting);
            scheduleNextMinuteAlarm(context);
        } else {
            cancelMinuteAlarm(context);
        }

        String text1 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_1, "Hello Rohan,"), greeting);
        String text2 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_2, "{greeting}"), greeting);
        String text3 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_3, ""), greeting);

        String datePrefix = prefs.getString(WidgetPrefs.KEY_DATE_PREFIX, WidgetPrefs.DEFAULT_DATE_PREFIX);
        String timePrefix = prefs.getString(WidgetPrefs.KEY_TIME_PREFIX, WidgetPrefs.DEFAULT_TIME_PREFIX);
        boolean sameLine = prefs.getBoolean(WidgetPrefs.KEY_DT_SAME_LINE, false);
        boolean showDate = prefs.getBoolean(WidgetPrefs.KEY_SHOW_DATE, true);
        boolean showTime = prefs.getBoolean(WidgetPrefs.KEY_SHOW_TIME, true);

        for (int widgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), layoutId);

            // Background with smooth 24dp rounded corners
            if (bgMode == WidgetPrefs.BG_IMAGE && bgImageBitmap != null) {
                views.setViewVisibility(R.id.widget_bg, View.VISIBLE);
                views.setInt(R.id.widget_bg, "setColorFilter", 0);
                views.setInt(R.id.widget_bg, "setImageAlpha", 255);
                views.setImageViewBitmap(R.id.widget_bg, bgImageBitmap);
            } else if (bgMode == WidgetPrefs.BG_AUTO_THEME || bgMode == WidgetPrefs.BG_CUSTOM) {
                views.setViewVisibility(R.id.widget_bg, View.VISIBLE);
                views.setImageViewResource(R.id.widget_bg, R.drawable.widget_bg_rounded);
                views.setInt(R.id.widget_bg, "setColorFilter", bgColor);
                views.setInt(R.id.widget_bg, "setImageAlpha", Color.alpha(bgColor));
            } else {
                views.setViewVisibility(R.id.widget_bg, View.GONE);
            }

            if (useCustomFont && customBitmap != null) {
                views.setViewVisibility(R.id.native_text_container, View.GONE);
                views.setViewVisibility(R.id.iv_custom_canvas, View.VISIBLE);
                views.setImageViewBitmap(R.id.iv_custom_canvas, customBitmap);
            } else {
                views.setViewVisibility(R.id.iv_custom_canvas, View.GONE);
                views.setViewVisibility(R.id.native_text_container, View.VISIBLE);

                applyTextLine(views, R.id.tv_line1, text1, prefs, "l1");
                applyTextLine(views, R.id.tv_line2, text2, prefs, "l2");
                applyTextLine(views, R.id.tv_line3, text3, prefs, "l3");

                String dateFmt = WidgetPrefs.formatClockPattern(datePrefix, "EEEE, d MMM yyyy");
                String timeFmt12 = WidgetPrefs.formatClockPattern(timePrefix, "h:mm a");
                String timeFmt24 = WidgetPrefs.formatClockPattern(timePrefix, "HH:mm");

                if (sameLine) {
                    views.setViewVisibility(R.id.dt_stacked, View.GONE);
                    views.setViewVisibility(R.id.dt_inline, (showDate || showTime) ? View.VISIBLE : View.GONE);
                    views.setViewVisibility(R.id.tv_date_i, showDate ? View.VISIBLE : View.GONE);
                    views.setViewVisibility(R.id.tv_time_i, showTime ? View.VISIBLE : View.GONE);
                    if (showDate) applyClockStyle(views, R.id.tv_date_i, prefs, "date", dateFmt, dateFmt);
                    if (showTime) applyClockStyle(views, R.id.tv_time_i, prefs, "time", timeFmt12, timeFmt24);
                } else {
                    views.setViewVisibility(R.id.dt_inline, View.GONE);
                    views.setViewVisibility(R.id.dt_stacked, (showDate || showTime) ? View.VISIBLE : View.GONE);
                    views.setViewVisibility(R.id.tv_date_s, showDate ? View.VISIBLE : View.GONE);
                    views.setViewVisibility(R.id.tv_time_s, showTime ? View.VISIBLE : View.GONE);
                    if (showDate) applyClockStyle(views, R.id.tv_date_s, prefs, "date", dateFmt, dateFmt);
                    if (showTime) applyClockStyle(views, R.id.tv_time_s, prefs, "time", timeFmt12, timeFmt24);
                }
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

    private void applyClockStyle(RemoteViews views, int viewId, SharedPreferences prefs, String slot, String fmt12, String fmt24) {
        views.setCharSequence(viewId, "setFormat12Hour", fmt12);
        views.setCharSequence(viewId, "setFormat24Hour", fmt24);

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

    private void scheduleNextMinuteAlarm(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MINUTE, 1);
        cal.set(Calendar.SECOND, 1);
        cal.set(Calendar.MILLISECOND, 0);

        Intent intent = new Intent(context, GreetingWidgetProvider.class);
        intent.setAction(ACTION_REFRESH);
        PendingIntent pi = PendingIntent.getBroadcast(
                context, ALARM_REQ_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        am.set(AlarmManager.RTC, cal.getTimeInMillis(), pi);
    }

    private void cancelMinuteAlarm(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent intent = new Intent(context, GreetingWidgetProvider.class);
        intent.setAction(ACTION_REFRESH);
        PendingIntent pi = PendingIntent.getBroadcast(
                context, ALARM_REQ_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        am.cancel(pi);
    }

    public static String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good Morning";
        if (hour < 17) return "Good Afternoon";
        return "Good Evening";
    }
}
