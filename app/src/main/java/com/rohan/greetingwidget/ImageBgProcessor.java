package com.rohan.greetingwidget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.net.Uri;
import android.util.TypedValue;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Handles importing a background image, applying brightness & fast Gaussian-like
 * blur, and clipping to smooth rounded corners for both preview and RemoteViews.
 */
public final class ImageBgProcessor {

    private static final String SOURCE_FILE = "widget_bg_source.jpg";
    private static final int MAX_DIM_PX = 800;

    private ImageBgProcessor() {}

    public static File getSourceFile(Context context) {
        return new File(context.getFilesDir(), SOURCE_FILE);
    }

    public static boolean hasImage(Context context) {
        File f = getSourceFile(context);
        return f.exists() && f.length() > 0;
    }

    public static void removeImage(Context context) {
        File f = getSourceFile(context);
        if (f.exists()) f.delete();
    }

    public static void importImage(Context context, Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalArgumentException("Could not open image.");
            BitmapFactory.decodeStream(in, null, bounds);
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IllegalArgumentException("Selected file is not a valid image.");
        }

        int sample = 1;
        while ((bounds.outWidth / sample) > MAX_DIM_PX * 2
                || (bounds.outHeight / sample) > MAX_DIM_PX * 2) {
            sample *= 2;
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap decoded;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalArgumentException("Could not read image.");
            decoded = BitmapFactory.decodeStream(in, null, opts);
        }
        if (decoded == null) {
            throw new IllegalArgumentException("Failed to decode image.");
        }

        // Scale down to keep RemoteViews IPC safe & fast
        int w = decoded.getWidth();
        int h = decoded.getHeight();
        float scale = Math.min(1f, Math.min((float) MAX_DIM_PX / w, (float) MAX_DIM_PX / h));
        Bitmap finalBmp = scale < 1f
                ? Bitmap.createScaledBitmap(decoded, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true)
                : decoded;

        File dest = getSourceFile(context);
        try (FileOutputStream out = new FileOutputStream(dest)) {
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }

        if (finalBmp != decoded) decoded.recycle();
        finalBmp.recycle();
    }

    public static Bitmap process(Context context, int brightnessPercent, int blurRadius, int cornerRadiusDp) {
        File src = getSourceFile(context);
        if (!src.exists()) return null;

        Bitmap base = BitmapFactory.decodeFile(src.getAbsolutePath());
        if (base == null) return null;

        // 1) Brightness adjustment (0..200%, default 100%)
        Bitmap bright = Bitmap.createBitmap(base.getWidth(), base.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas bCanvas = new Canvas(bright);
        Paint bPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float factor = Math.max(0f, Math.min(2f, brightnessPercent / 100f));
        ColorMatrix cm = new ColorMatrix(new float[]{
                factor, 0, 0, 0, 0,
                0, factor, 0, 0, 0,
                0, 0, factor, 0, 0,
                0, 0, 0, 1, 0
        });
        bPaint.setColorFilter(new ColorMatrixColorFilter(cm));
        bCanvas.drawBitmap(base, 0, 0, bPaint);
        base.recycle();

        // 2) Fast smooth blur (zero RenderScript dependency)
        Bitmap blurred = bright;
        if (blurRadius > 0) {
            int origW = bright.getWidth();
            int origH = bright.getHeight();
            int downScale = Math.max(2, Math.min(6, 2 + (blurRadius / 6)));
            int smallW = Math.max(12, origW / downScale);
            int smallH = Math.max(12, origH / downScale);

            Bitmap small = Bitmap.createScaledBitmap(bright, smallW, smallH, true);
            bright.recycle();
            int r = Math.max(1, Math.min(18, blurRadius));
            Bitmap smallBlurred = boxBlur(small, r, 3);
            blurred = Bitmap.createScaledBitmap(smallBlurred, origW, origH, true);
            smallBlurred.recycle();
        }

        // 3) Smooth rounded-corner clip
        float radiusPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, cornerRadiusDp, context.getResources().getDisplayMetrics());
        Bitmap rounded = Bitmap.createBitmap(blurred.getWidth(), blurred.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas rCanvas = new Canvas(rounded);
        Paint rPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        RectF rect = new RectF(0, 0, blurred.getWidth(), blurred.getHeight());
        rCanvas.drawRoundRect(rect, radiusPx, radiusPx, rPaint);
        rPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        rCanvas.drawBitmap(blurred, 0, 0, rPaint);
        blurred.recycle();

        return rounded;
    }

    /** Multi-pass separable box blur approximating a Gaussian blur. */
    private static Bitmap boxBlur(Bitmap src, int radius, int passes) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] pix = new int[w * h];
        int[] tmp = new int[w * h];
        src.getPixels(pix, 0, w, 0, 0, w, h);
        src.recycle();

        for (int p = 0; p < passes; p++) {
            blurHorizontal(pix, tmp, w, h, radius);
            blurVertical(tmp, pix, w, h, radius);
        }

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(pix, 0, w, 0, 0, w, h);
        return out;
    }

    private static void blurHorizontal(int[] in, int[] out, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int rSum = 0, gSum = 0, bSum = 0;
            for (int i = -r; i <= r; i++) {
                int x = Math.max(0, Math.min(w - 1, i));
                int c = in[row + x];
                rSum += (c >> 16) & 0xFF;
                gSum += (c >> 8) & 0xFF;
                bSum += c & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                out[row + x] = 0xFF000000 | ((rSum / div) << 16) | ((gSum / div) << 8) | (bSum / div);
                int removeX = Math.max(0, x - r);
                int addX = Math.min(w - 1, x + r + 1);
                int cRem = in[row + removeX];
                int cAdd = in[row + addX];
                rSum += ((cAdd >> 16) & 0xFF) - ((cRem >> 16) & 0xFF);
                gSum += ((cAdd >> 8) & 0xFF) - ((cRem >> 8) & 0xFF);
                bSum += (cAdd & 0xFF) - (cRem & 0xFF);
            }
        }
    }

    private static void blurVertical(int[] in, int[] out, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int x = 0; x < w; x++) {
            int rSum = 0, gSum = 0, bSum = 0;
            for (int i = -r; i <= r; i++) {
                int y = Math.max(0, Math.min(h - 1, i));
                int c = in[y * w + x];
                rSum += (c >> 16) & 0xFF;
                gSum += (c >> 8) & 0xFF;
                bSum += c & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                out[y * w + x] = 0xFF000000 | ((rSum / div) << 16) | ((gSum / div) << 8) | (bSum / div);
                int removeY = Math.max(0, y - r);
                int addY = Math.min(h - 1, y + r + 1);
                int cRem = in[removeY * w + x];
                int cAdd = in[addY * w + x];
                rSum += ((cAdd >> 16) & 0xFF) - ((cRem >> 16) & 0xFF);
                gSum += ((cAdd >> 8) & 0xFF) - ((cRem >> 8) & 0xFF);
                bSum += (cAdd & 0xFF) - (cRem & 0xFF);
            }
        }
    }
}
