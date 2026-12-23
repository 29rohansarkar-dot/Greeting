package com.rohan.greetingwidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;

public final class WidgetPrefs {

    public static final String PREFS_NAME = "rohan_widget_prefs";

    public static final String KEY_NAME = "name";
    public static final String KEY_FONT = "font";
    public static final String KEY_SIZE_1 = "size_1";
    public static final String KEY_SIZE_2 = "size_2";
    public static final String KEY_SIZE_3 = "size_3";
    public static final String KEY_COLOR_1 = "color_1";
    public static final String KEY_COLOR_2 = "color_2";
    public static final String KEY_COLOR_3 = "color_3";

    public static final String DEFAULT_NAME = "Rohan";
    public static final int DEFAULT_FONT = 0;
    public static final int DEFAULT_SIZE_1 = 30;
    public static final int DEFAULT_SIZE_2 = 24;
    public static final int DEFAULT_SIZE_3 = 17;
    public static final String DEFAULT_COLOR_1 = "#FFFFFF";
    public static final String DEFAULT_COLOR_2 = "#F2FFFFFF";
    public static final String DEFAULT_COLOR_3 = "#E6FFFFFF";

    public static final String[] FONT_LABELS = new String[]{
            "Sans (Modern)",
            "Light & Clean",
            "Condensed",
            "Serif (Classic)",
            "Monospace",
            "Cursive (Script)"
    };

    private WidgetPrefs() {}

    public static SharedPreferences get(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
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

    public static Typeface getPreviewTypeface(int fontIndex, boolean bold) {
        int style = bold ? Typeface.BOLD : Typeface.NORMAL;
        switch (fontIndex) {
            case 1: return Typeface.create("sans-serif-light", Typeface.NORMAL);
            case 2: return Typeface.create("sans-serif-condensed", style);
            case 3: return Typeface.create("serif", style);
            case 4: return Typeface.create("monospace", style);
            case 5: return Typeface.create("cursive", style);
            default: return Typeface.create("sans-serif", style);
        }
    }

    public static int parseColorSafe(String hex, String fallback) {
        try {
            if (hex != null && !hex.trim().isEmpty()) {
                return Color.parseColor(hex.trim());
            }
        } catch (IllegalArgumentException ignored) {}
        return Color.parseColor(fallback);
    }
}
