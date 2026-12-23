package com.rohan.greetingwidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.format.DateFormat;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.util.DisplayMetrics;
import android.util.TypedValue;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Renders every line and prefix/date/time segment with its own independent
 * size, color, bold, italic, underline, and custom .ttf/.otf font onto a
 * crisp transparent Bitmap for universal Android launcher support.
 */
public final class CustomFontRenderer {

    private CustomFontRenderer() {}

    public static Bitmap render(Context context, SharedPreferences prefs, String customFontFile, String greeting) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int maxWidth = Math.max(200, dm.widthPixels - dp(dm, 48));

        List<StaticLayout> layouts = new ArrayList<>();
        List<Integer> topMargins = new ArrayList<>();

        String text1 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_1, "Hello Rohan,"), greeting);
        String text2 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_2, "{greeting}"), greeting);
        String text3 = WidgetPrefs.resolvePlaceholders(prefs.getString(WidgetPrefs.KEY_TEXT_3, ""), greeting);

        addSingleLine(context, dm, prefs, customFontFile, "l1", text1, 0, maxWidth, layouts, topMargins);
        addSingleLine(context, dm, prefs, customFontFile, "l2", text2, dp(dm, 2), maxWidth, layouts, topMargins);
        addSingleLine(context, dm, prefs, customFontFile, "l3", text3, dp(dm, 4), maxWidth, layouts, topMargins);

        boolean showDate = prefs.getBoolean(WidgetPrefs.KEY_SHOW_DATE, true);
        boolean showTime = prefs.getBoolean(WidgetPrefs.KEY_SHOW_TIME, true);
        boolean sameLine = prefs.getBoolean(WidgetPrefs.KEY_DT_SAME_LINE, false);

        String dpText = trimSafe(prefs.getString(WidgetPrefs.KEY_DATE_PREFIX, WidgetPrefs.DEFAULT_DATE_PREFIX));
        String tpText = trimSafe(prefs.getString(WidgetPrefs.KEY_TIME_PREFIX, WidgetPrefs.DEFAULT_TIME_PREFIX));

        Date now = new Date();
        String dateRaw = new SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault()).format(now);
        String timePattern = DateFormat.is24HourFormat(context) ? "HH:mm" : "h:mm a";
        String timeRaw = new SimpleDateFormat(timePattern, Locale.getDefault()).format(now);

        if (sameLine && (showDate || showTime)) {
            SpannableStringBuilder ssb = new SpannableStringBuilder();
            if (showDate) {
                if (!dpText.isEmpty()) {
                    appendStyledSpan(ssb, context, dm, prefs, customFontFile, "dp", dpText);
                    ssb.append(" ");
                }
                appendStyledSpan(ssb, context, dm, prefs, customFontFile, "date", dateRaw);
            }
            if (showTime) {
                if (ssb.length() > 0) ssb.append(" ");
                if (!tpText.isEmpty()) {
                    appendStyledSpan(ssb, context, dm, prefs, customFontFile, "tp", tpText);
                    ssb.append(" ");
                }
                appendStyledSpan(ssb, context, dm, prefs, customFontFile, "time", timeRaw);
            }
            addSpannableLine(dm, ssb, dp(dm, 6), maxWidth, layouts, topMargins);
        } else {
            if (showDate) {
                SpannableStringBuilder dsb = new SpannableStringBuilder();
                if (!dpText.isEmpty()) {
                    appendStyledSpan(dsb, context, dm, prefs, customFontFile, "dp", dpText);
                    dsb.append(" ");
                }
                appendStyledSpan(dsb, context, dm, prefs, customFontFile, "date", dateRaw);
                addSpannableLine(dm, dsb, dp(dm, 6), maxWidth, layouts, topMargins);
            }
            if (showTime) {
                SpannableStringBuilder tsb = new SpannableStringBuilder();
                if (!tpText.isEmpty()) {
                    appendStyledSpan(tsb, context, dm, prefs, customFontFile, "tp", tpText);
                    tsb.append(" ");
                }
                appendStyledSpan(tsb, context, dm, prefs, customFontFile, "time", timeRaw);
                addSpannableLine(dm, tsb, dp(dm, 2), maxWidth, layouts, topMargins);
            }
        }

        if (layouts.isEmpty()) return null;

        int totalW = 0;
        int totalH = dp(dm, 4);
        for (int i = 0; i < layouts.size(); i++) {
            StaticLayout sl = layouts.get(i);
            totalH += topMargins.get(i) + sl.getHeight();
            for (int line = 0; line < sl.getLineCount(); line++) {
                totalW = Math.max(totalW, (int) Math.ceil(sl.getLineWidth(line)));
            }
        }

        totalW = Math.max(100, Math.min(maxWidth, totalW + dp(dm, 10)));
        totalH = Math.max(40, Math.min(1800, totalH + dp(dm, 6)));

        Bitmap bmp = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        float y = 0;
        for (int i = 0; i < layouts.size(); i++) {
            y += topMargins.get(i);
            canvas.save();
            canvas.translate(0, y);
            layouts.get(i).draw(canvas);
            canvas.restore();
            y += layouts.get(i).getHeight();
        }
        return bmp;
    }

    private static void addSingleLine(
            Context context, DisplayMetrics dm, SharedPreferences prefs, String customFontFile,
            String slot, String text, int topMargin, int maxWidth,
            List<StaticLayout> layouts, List<Integer> topMargins) {
        if (text == null || text.trim().isEmpty()) return;
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        appendStyledSpan(ssb, context, dm, prefs, customFontFile, slot, text);
        addSpannableLine(dm, ssb, topMargin, maxWidth, layouts, topMargins);
    }

    private static void addSpannableLine(
            DisplayMetrics dm, SpannableStringBuilder ssb, int topMargin, int maxWidth,
            List<StaticLayout> layouts, List<Integer> topMargins) {
        if (ssb.length() == 0) return;
        TextPaint paint = makeBasePaint(dm);
        StaticLayout sl = StaticLayout.Builder.obtain(ssb, 0, ssb.length(), paint, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(true)
                .build();
        layouts.add(sl);
        topMargins.add(topMargin);
    }

    private static void appendStyledSpan(
            SpannableStringBuilder ssb, Context context, DisplayMetrics dm,
            SharedPreferences prefs, String customFontFile, String slot, String text) {
        SpannableString span = new SpannableString(text);

        int sizePx = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                WidgetPrefs.getSize(prefs, slot, WidgetPrefs.defaultSizeFor(slot)),
                dm
        ));
        int color = WidgetPrefs.getColor(prefs, slot, WidgetPrefs.defaultColorFor(slot));
        boolean bold = WidgetPrefs.isBold(prefs, slot, WidgetPrefs.defaultBoldFor(slot));
        boolean italic = WidgetPrefs.isItalic(prefs, slot, false);
        boolean underline = WidgetPrefs.isUnderline(prefs, slot, false);

        span.setSpan(new AbsoluteSizeSpan(sizePx, false), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new ForegroundColorSpan(color), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        Typeface tf = WidgetPrefs.getTypeface(context, 0, customFontFile, bold, italic);
        span.setSpan(new CustomTypefaceSpan(tf), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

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

        ssb.append(span);
    }

    private static String trimSafe(String s) {
        return s == null ? "" : s.trim();
    }

    private static TextPaint makeBasePaint(DisplayMetrics dm) {
        TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        paint.setShadowLayer(dp(dm, 2), 0, dp(dm, 1), Color.parseColor("#66000000"));
        return paint;
    }

    private static int dp(DisplayMetrics dm, int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, dm));
    }

    private static final class CustomTypefaceSpan extends MetricAffectingSpan {
        private final Typeface tf;
        CustomTypefaceSpan(Typeface tf) { this.tf = tf; }
        @Override public void updateMeasureState(TextPaint p) { p.setTypeface(tf); }
        @Override public void updateDrawState(TextPaint p) { p.setTypeface(tf); }
    }
}
