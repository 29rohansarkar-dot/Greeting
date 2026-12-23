package com.rohan.greetingwidget;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class FontManager {

    private static final String DIR_NAME = "custom_fonts";

    private FontManager() {}

    public static File getFontsDir(Context context) {
        File dir = new File(context.getFilesDir(), DIR_NAME);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static List<File> listCustomFonts(Context context) {
        File[] files = getFontsDir(context).listFiles((d, name) -> {
            String low = name.toLowerCase();
            return low.endsWith(".ttf") || low.endsWith(".otf");
        });
        List<File> list = new ArrayList<>();
        if (files != null) {
            Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            list.addAll(Arrays.asList(files));
        }
        return list;
    }

    public static File importFont(Context context, Uri uri) throws Exception {
        String displayName = getDisplayName(context, uri);
        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = "custom_" + System.currentTimeMillis() + ".ttf";
        }
        String low = displayName.toLowerCase();
        if (!low.endsWith(".ttf") && !low.endsWith(".otf")) {
            throw new IllegalArgumentException("Please choose a .ttf or .otf font file.");
        }

        String safeName = displayName.replaceAll("[^a-zA-Z0-9._-]", "_");
        File dest = new File(getFontsDir(context), safeName);

        try (InputStream in = context.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dest)) {
            if (in == null) {
                throw new IllegalArgumentException("Could not open the selected file.");
            }
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        }

        // Validate that Android can load this font file
        try {
            Typeface tf = Typeface.createFromFile(dest);
            if (tf == null) {
                dest.delete();
                throw new IllegalArgumentException("Invalid font file.");
            }
        } catch (Exception e) {
            dest.delete();
            throw new IllegalArgumentException("Invalid or corrupted .ttf / .otf font file.");
        }

        return dest;
    }

    public static boolean deleteFont(Context context, String fileName) {
        if (fileName == null || fileName.isEmpty()) return false;
        File f = new File(getFontsDir(context), fileName);
        return f.exists() && f.delete();
    }

    public static Typeface loadCustomTypeface(Context context, String fileName, boolean bold, boolean italic) {
        if (fileName == null || fileName.isEmpty()) return null;
        File f = new File(getFontsDir(context), fileName);
        if (!f.exists()) return null;
        try {
            Typeface base = Typeface.createFromFile(f);
            int style = Typeface.NORMAL;
            if (bold && italic) style = Typeface.BOLD_ITALIC;
            else if (bold) style = Typeface.BOLD;
            else if (italic) style = Typeface.ITALIC;
            return style == Typeface.NORMAL ? base : Typeface.create(base, style);
        } catch (Exception e) {
            return null;
        }
    }

    private static String getDisplayName(Context context, Uri uri) {
        String name = null;
        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = cursor.getString(idx);
            }
        } catch (Exception ignored) {}
        return name;
    }
}
