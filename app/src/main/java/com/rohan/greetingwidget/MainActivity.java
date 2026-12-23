package com.rohan.greetingwidget;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int MIN_SIZE_SP = 12;
    private static final String[] SWATCH_COLORS = new String[]{
            "#FFFFFF", "#111111", "#80DEEA", "#FFE082",
            "#A5D6A7", "#FFAB91", "#CE93D8", "#90CAF9"
    };

    private TextView previewHello, previewGreeting, previewDatetime;
    private EditText etName, etColor1, etColor2, etColor3;
    private Spinner spFont;
    private SeekBar sbSize1, sbSize2, sbSize3;
    private TextView lblSize1, lblSize2, lblSize3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewHello = findViewById(R.id.preview_hello);
        previewGreeting = findViewById(R.id.preview_greeting);
        previewDatetime = findViewById(R.id.preview_datetime);

        etName = findViewById(R.id.et_name);
        spFont = findViewById(R.id.sp_font);

        lblSize1 = findViewById(R.id.lbl_size_1);
        lblSize2 = findViewById(R.id.lbl_size_2);
        lblSize3 = findViewById(R.id.lbl_size_3);

        sbSize1 = findViewById(R.id.sb_size_1);
        sbSize2 = findViewById(R.id.sb_size_2);
        sbSize3 = findViewById(R.id.sb_size_3);

        etColor1 = findViewById(R.id.et_color_1);
        etColor2 = findViewById(R.id.et_color_2);
        etColor3 = findViewById(R.id.et_color_3);

        Button btnSave = findViewById(R.id.btn_save);
        Button btnReset = findViewById(R.id.btn_reset);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                WidgetPrefs.FONT_LABELS
        );
        spFont.setAdapter(adapter);

        buildSwatches(findViewById(R.id.swatches_1), etColor1);
        buildSwatches(findViewById(R.id.swatches_2), etColor2);
        buildSwatches(findViewById(R.id.swatches_3), etColor3);

        loadPrefs();
        attachListeners();
        updatePreview();

        btnSave.setOnClickListener(v -> {
            savePrefs();
            refreshWidgets();
            Toast.makeText(this, "Saved & widget updated!", Toast.LENGTH_SHORT).show();
        });

        btnReset.setOnClickListener(v -> {
            etName.setText(WidgetPrefs.DEFAULT_NAME);
            spFont.setSelection(WidgetPrefs.DEFAULT_FONT);
            sbSize1.setProgress(WidgetPrefs.DEFAULT_SIZE_1 - MIN_SIZE_SP);
            sbSize2.setProgress(WidgetPrefs.DEFAULT_SIZE_2 - MIN_SIZE_SP);
            sbSize3.setProgress(WidgetPrefs.DEFAULT_SIZE_3 - MIN_SIZE_SP);
            etColor1.setText(WidgetPrefs.DEFAULT_COLOR_1);
            etColor2.setText(WidgetPrefs.DEFAULT_COLOR_2);
            etColor3.setText(WidgetPrefs.DEFAULT_COLOR_3);
            updatePreview();
            savePrefs();
            refreshWidgets();
            Toast.makeText(this, "Reset to defaults!", Toast.LENGTH_SHORT).show();
        });
    }

    private void buildSwatches(LinearLayout container, EditText targetInput) {
        int sizePx = dp(28);
        int marginPx = dp(8);
        for (String hex : SWATCH_COLORS) {
            View swatch = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sizePx, sizePx);
            lp.setMarginEnd(marginPx);
            swatch.setLayoutParams(lp);

            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(Color.parseColor(hex));
            gd.setStroke(dp(1), Color.parseColor("#666666"));
            swatch.setBackground(gd);

            swatch.setOnClickListener(v -> {
                targetInput.setText(hex);
                updatePreview();
            });
            container.addView(swatch);
        }
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    private void loadPrefs() {
        SharedPreferences prefs = WidgetPrefs.get(this);
        etName.setText(prefs.getString(WidgetPrefs.KEY_NAME, WidgetPrefs.DEFAULT_NAME));
        spFont.setSelection(prefs.getInt(WidgetPrefs.KEY_FONT, WidgetPrefs.DEFAULT_FONT));

        sbSize1.setProgress(Math.max(0, prefs.getInt(WidgetPrefs.KEY_SIZE_1, WidgetPrefs.DEFAULT_SIZE_1) - MIN_SIZE_SP));
        sbSize2.setProgress(Math.max(0, prefs.getInt(WidgetPrefs.KEY_SIZE_2, WidgetPrefs.DEFAULT_SIZE_2) - MIN_SIZE_SP));
        sbSize3.setProgress(Math.max(0, prefs.getInt(WidgetPrefs.KEY_SIZE_3, WidgetPrefs.DEFAULT_SIZE_3) - MIN_SIZE_SP));

        etColor1.setText(prefs.getString(WidgetPrefs.KEY_COLOR_1, WidgetPrefs.DEFAULT_COLOR_1));
        etColor2.setText(prefs.getString(WidgetPrefs.KEY_COLOR_2, WidgetPrefs.DEFAULT_COLOR_2));
        etColor3.setText(prefs.getString(WidgetPrefs.KEY_COLOR_3, WidgetPrefs.DEFAULT_COLOR_3));
    }

    private void savePrefs() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) name = WidgetPrefs.DEFAULT_NAME;

        WidgetPrefs.get(this).edit()
                .putString(WidgetPrefs.KEY_NAME, name)
                .putInt(WidgetPrefs.KEY_FONT, spFont.getSelectedItemPosition())
                .putInt(WidgetPrefs.KEY_SIZE_1, sbSize1.getProgress() + MIN_SIZE_SP)
                .putInt(WidgetPrefs.KEY_SIZE_2, sbSize2.getProgress() + MIN_SIZE_SP)
                .putInt(WidgetPrefs.KEY_SIZE_3, sbSize3.getProgress() + MIN_SIZE_SP)
                .putString(WidgetPrefs.KEY_COLOR_1, etColor1.getText().toString().trim())
                .putString(WidgetPrefs.KEY_COLOR_2, etColor2.getText().toString().trim())
                .putString(WidgetPrefs.KEY_COLOR_3, etColor3.getText().toString().trim())
                .apply();
    }

    private void refreshWidgets() {
        Intent intent = new Intent(this, GreetingWidgetProvider.class);
        intent.setAction(GreetingWidgetProvider.ACTION_REFRESH);
        sendBroadcast(intent);
    }

    private void attachListeners() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { updatePreview(); }
        };
        etName.addTextChangedListener(watcher);
        etColor1.addTextChangedListener(watcher);
        etColor2.addTextChangedListener(watcher);
        etColor3.addTextChangedListener(watcher);

        SeekBar.OnSeekBarChangeListener sbListener = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { updatePreview(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };
        sbSize1.setOnSeekBarChangeListener(sbListener);
        sbSize2.setOnSeekBarChangeListener(sbListener);
        sbSize3.setOnSeekBarChangeListener(sbListener);

        spFont.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { updatePreview(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void updatePreview() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) name = WidgetPrefs.DEFAULT_NAME;

        int fontIndex = spFont.getSelectedItemPosition();
        int size1 = sbSize1.getProgress() + MIN_SIZE_SP;
        int size2 = sbSize2.getProgress() + MIN_SIZE_SP;
        int size3 = sbSize3.getProgress() + MIN_SIZE_SP;

        lblSize1.setText("Line 1 (Hello Name) — Size: " + size1 + " sp");
        lblSize2.setText("Line 2 (Greeting) — Size: " + size2 + " sp");
        lblSize3.setText("Line 3 (Date & Time) — Size: " + size3 + " sp");

        previewHello.setText("Hello " + name + ",");
        previewGreeting.setText(GreetingWidgetProvider.getGreeting());
        String dateStr = new SimpleDateFormat(
                "'Today is' EEEE, d MMM yyyy 'and currently it is' h:mm a",
                Locale.getDefault()
        ).format(new Date());
        previewDatetime.setText(dateStr);

        previewHello.setTextSize(TypedValue.COMPLEX_UNIT_SP, size1);
        previewGreeting.setTextSize(TypedValue.COMPLEX_UNIT_SP, size2);
        previewDatetime.setTextSize(TypedValue.COMPLEX_UNIT_SP, size3);

        previewHello.setTypeface(WidgetPrefs.getPreviewTypeface(fontIndex, fontIndex != 1));
        previewGreeting.setTypeface(WidgetPrefs.getPreviewTypeface(fontIndex, false));
        previewDatetime.setTypeface(WidgetPrefs.getPreviewTypeface(fontIndex, false));

        previewHello.setTextColor(WidgetPrefs.parseColorSafe(etColor1.getText().toString(), WidgetPrefs.DEFAULT_COLOR_1));
        previewGreeting.setTextColor(WidgetPrefs.parseColorSafe(etColor2.getText().toString(), WidgetPrefs.DEFAULT_COLOR_2));
        previewDatetime.setTextColor(WidgetPrefs.parseColorSafe(etColor3.getText().toString(), WidgetPrefs.DEFAULT_COLOR_3));
    }
}
