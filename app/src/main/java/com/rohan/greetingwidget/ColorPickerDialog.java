package com.rohan.greetingwidget;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

public final class ColorPickerDialog {

    public interface OnColorSelectedListener {
        void onColorSelected(int color);
    }

    private ColorPickerDialog() {}

    public static void show(Context context, String title, int initialColor, OnColorSelectedListener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_color_picker, null);

        View preview = view.findViewById(R.id.cp_preview);
        TextView hexLabel = view.findViewById(R.id.cp_hex_label);
        SeekBar sbHue = view.findViewById(R.id.cp_hue);
        SeekBar sbSat = view.findViewById(R.id.cp_sat);
        SeekBar sbVal = view.findViewById(R.id.cp_val);
        SeekBar sbAlpha = view.findViewById(R.id.cp_alpha);
        EditText hexInput = view.findViewById(R.id.cp_hex_input);

        float[] hsv = new float[3];
        Color.colorToHSV(initialColor, hsv);
        int initAlpha = Color.alpha(initialColor);

        final int[] currentColor = new int[]{initialColor};
        final boolean[] updatingFromCode = new boolean[]{false};

        sbHue.setProgress(Math.round(hsv[0]));
        sbSat.setProgress(Math.round(hsv[1] * 100f));
        sbVal.setProgress(Math.round(hsv[2] * 100f));
        sbAlpha.setProgress(initAlpha);

        Runnable applyPreview = () -> {
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.RECTANGLE);
            gd.setCornerRadius(24f);
            gd.setColor(currentColor[0]);
            gd.setStroke(2, Color.parseColor("#88888888"));
            preview.setBackground(gd);

            String hex = String.format("#%08X", currentColor[0]);
            hexLabel.setText(hex);
            updatingFromCode[0] = true;
            hexInput.setText(hex);
            hexInput.setSelection(hex.length());
            updatingFromCode[0] = false;
        };

        SeekBar.OnSeekBarChangeListener sliderListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                float[] cHsv = new float[]{
                        sbHue.getProgress(),
                        sbSat.getProgress() / 100f,
                        sbVal.getProgress() / 100f
                };
                currentColor[0] = Color.HSVToColor(sbAlpha.getProgress(), cHsv);
                applyPreview.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };

        sbHue.setOnSeekBarChangeListener(sliderListener);
        sbSat.setOnSeekBarChangeListener(sliderListener);
        sbVal.setOnSeekBarChangeListener(sliderListener);
        sbAlpha.setOnSeekBarChangeListener(sliderListener);

        hexInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (updatingFromCode[0]) return;
                String raw = s.toString().trim();
                if (!raw.startsWith("#")) raw = "#" + raw;
                if (raw.length() == 7 || raw.length() == 9) {
                    try {
                        int parsed = Color.parseColor(raw);
                        currentColor[0] = parsed;
                        float[] nHsv = new float[3];
                        Color.colorToHSV(parsed, nHsv);
                        sbHue.setProgress(Math.round(nHsv[0]));
                        sbSat.setProgress(Math.round(nHsv[1] * 100f));
                        sbVal.setProgress(Math.round(nHsv[2] * 100f));
                        sbAlpha.setProgress(Color.alpha(parsed));
                        GradientDrawable gd = new GradientDrawable();
                        gd.setShape(GradientDrawable.RECTANGLE);
                        gd.setCornerRadius(24f);
                        gd.setColor(parsed);
                        gd.setStroke(2, Color.parseColor("#88888888"));
                        preview.setBackground(gd);
                        hexLabel.setText(String.format("#%08X", parsed));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        });

        applyPreview.run();

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(view)
                .setPositiveButton("Use Color", (dialog, which) -> listener.onColorSelected(currentColor[0]))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
