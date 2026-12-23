package com.rohan.greetingwidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;

public final class WidgetPrefs {

    public static final String PREFS_NAME = "greeting_widget_prefs_v5";

    public static final int BG_TRANSPARENT = 0;
    public static final int BG_AUTO_THEME = 1;
    public static final int BG_CUSTOM = 2;
    public static final int BG_IMAGE = 3;

    public static final String KEY_BG_MODE = "bg_mode";
    public static final String KEY_BG_COLOR = "bg_color";
    public static final String KEY_BG_BRIGHTNESS = "bg_brightness";
    public static final String KEY_BG_BLUR = "bg_blur";
    public static final String KEY_FONT = "font";
    public static final String KEY_CUSTOM_FONT_FILE = "custom_font_file";

    public static final String KEY_TEXT_1 = "text_1";
    public static final String KEY_TEXT_2 = "text_2";
    public static final String KEY_TEXT_3 = "text_3";

    public static final String KEY_DATE_PREFIX = "date_prefix";
    public static final String KEY_TIME_PREFIX = "time_prefix";
    public static final String KEY_DT_SAME_LINE = "dt_same_line";

    public static final String KEY_SHOW_DATE = "show_date";
    public static final String KEY_SHOW_TIME = "show_time";

    public static final String DEFAULT_DATE_PREFIX = "Today is";
    public static final String DEFAULT_TIME_PREFIX = "and currently it is";

    public static final String[] BUILTIN_FONT_LABELS = new String[]{
            "Sans (Modern)",
            "Light & Clean",
            "Condensed",
            "Serif (Classic)",
            "Monospace",
            "Cursive (Script)"
    };

    public static final String[] BG_LABELS = new String[]{
            "Transparent",
            "Auto (Phone Theme)",
            "Custom Color",
            "Custom Image"
    };

    private WidgetPrefs() {}

    public static SharedPreferences get(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isDarkTheme(Context context) {
        int mode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int resolveAutoBgColor(Context context) {
        return isDarkTheme(context)
                ? Color.parseColor("#D91C1F26")
                : Color.parseColor("#D9F5F7FA");
    }

    public static int getWidgetLayout(int fontIndex) {
        switch (fontIndex) {
            case 1: return R.layout.widget_greeting_light;
            case 2: return R.layout.widget_greeting_condensed;
            case 3: return R.layout.widget_greeting_serif;
            case 4: return R.layout.widget_greeting_mono;
            case 5: return R.layout.widget_greeting_cursive;
            default: return R.layout.widget_greeting_sans;
        }
    }

    public static Typeface getTypeface(Context context, int fontIndex, String customFontFile, boolean bold, boolean italic) {
        if (customFontFile != null && !customFontFile.isEmpty()) {
            Typeface custom = FontManager.loadCustomTypeface(context, customFontFile, bold, italic);
            if (custom != null) return custom;
        }

        int style = Typeface.NORMAL;
        if (bold && italic) style = Typeface.BOLD_ITALIC;
        else if (bold) style = Typeface.BOLD;
        else if (italic) style = Typeface.ITALIC;

        switch (fontIndex) {
            case 1: return Typeface.create("sans-serif-light", style);
            case 2: return Typeface.create("sans-serif-condensed", style);
            case 3: return Typeface.create("serif", style);
            case 4: return Typeface.create("monospace", style);
            case 5: return Typeface.create("cursive", style);
            default: return Typeface.create("sans-serif", style);
        }
    }

    public static int getSize(SharedPreferences p, String slot, int fallback) {
        return p.getInt(slot + "_size", fallback);
    }

    public static int getColor(SharedPreferences p, String slot, int fallback) {
        return p.getInt(slot + "_color", fallback);
    }

    public static boolean isBold(SharedPreferences p, String slot, boolean fallback) {
        return p.getBoolean(slot + "_bold", fallback);
    }

    public static boolean isItalic(SharedPreferences p, String slot, boolean fallback) {
        return p.getBoolean(slot + "_italic", fallback);
    }

    public static boolean isUnderline(SharedPreferences p, String slot, boolean fallback) {
        return p.getBoolean(slot + "_underline", fallback);
    }

    public static int defaultSizeFor(String slot) {
        switch (slot) {
            case "l1": return 28;
            case "l2": return 22;
            case "l3": return 15;
            case "date": return 15;
            case "time": return 18;
            default: return 18;
        }
    }

    public static int defaultColorFor(String slot) {
        switch (slot) {
            case "l1": return Color.parseColor("#FFFFFF");
            case "l2": return Color.parseColor("#F2FFFFFF");
            case "l3": return Color.parseColor("#E6FFFFFF");
            case "date": return Color.parseColor("#E6FFFFFF");
            case "time": return Color.parseColor("#FFFFFF");
            default: return Color.WHITE;
        }
    }

    public static boolean defaultBoldFor(String slot) {
        return "l1".equals(slot) || "time".equals(slot);
    }

    public static String resolvePlaceholders(String text, String greeting) {
        if (text == null) return "";
        return text.replace("{greeting}", greeting);
    }

    public static String formatClockPattern(String prefix, String pattern) {
        String p = prefix == null ? "" : prefix.trim();
        if (p.isEmpty()) return pattern;
        String escaped = p.replace("'", "''");
        return "'" + escaped + " '" + pattern;
    }

    public static String joinPrefixAndValue(String prefix, String value) {
        String p = prefix == null ? "" : prefix.trim();
        return p.isEmpty() ? value : (p + " " + value);
    }
}
