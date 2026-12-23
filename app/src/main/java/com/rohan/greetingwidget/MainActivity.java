package com.rohan.greetingwidget;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int MIN_SIZE_SP = 10;

    private static class SlotUI {
        final String slot;
        final String title;
        final boolean hasTextInput;
        final boolean hasVisibilityToggle;

        EditText etText;
        CheckBox cbShow;
        TextView lblSize;
        SeekBar sbSize;
        Button btnColor;
        ToggleButton tbBold, tbItalic, tbUnderline;
        int color;

        SlotUI(String slot, String title, boolean hasTextInput, boolean hasVisibilityToggle) {
            this.slot = slot;
            this.title = title;
            this.hasTextInput = hasTextInput;
            this.hasVisibilityToggle = hasVisibilityToggle;
        }
    }

    private FrameLayout previewContainer;
    private TextView previewLine1, previewLine2, previewLine3, previewDate, previewTime;
    private Spinner spBgMode, spFont;
    private Button btnBgColor;
    private int customBgColor;

    private SlotUI[] slots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewContainer = findViewById(R.id.preview_container);
        previewLine1 = findViewById(R.id.preview_line1);
        previewLine2 = findViewById(R.id.preview_line2);
        previewLine3 = findViewById(R.id.preview_line3);
        previewDate = findViewById(R.id.preview_date);
        previewTime = findViewById(R.id.preview_time);

        spBgMode = findViewById(R.id.sp_bg_mode);
        btnBgColor = findViewById(R.id.btn_bg_color);
        spFont = findViewById(R.id.sp_font);

        spBgMode.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, WidgetPrefs.BG_LABELS));
        spFont.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, WidgetPrefs.FONT_LABELS));

        slots = new SlotUI[]{
                new SlotUI("l1", "Line 1", true, false),
                new SlotUI("l2", "Line 2", true, false),
                new SlotUI("l3", "Line 3 (optional)", true, false),
                new SlotUI("date", "Date", false, true),
                new SlotUI("time", "Time", false, true)
        };

        LinearLayout container = findViewById(R.id.sections_container);
        for (SlotUI ui : slots) {
            container.addView(buildSlotCard(ui));
        }

        loadPrefs();

        spBgMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                btnBgColor.setVisibility(position == WidgetPrefs.BG_CUSTOM ? View.VISIBLE : View.GONE);
                updatePreview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        spFont.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { updatePreview(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnBgColor.setOnClickListener(v -> ColorPickerDialog.show(
                this,
                "Widget Background Color",
                customBgColor,
                color -> {
                    customBgColor = color;
                    styleColorButton(btnBgColor, "Background Color", color);
                    updatePreview();
                }
        ));

        findViewById(R.id.btn_save).setOnClickListener(v -> {
            savePrefs();
            refreshWidgets();
            Toast.makeText(this, "Saved & widget updated!", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_reset).setOnClickListener(v -> {
            resetDefaults();
            savePrefs();
            refreshWidgets();
            Toast.makeText(this, "Reset to defaults!", Toast.LENGTH_SHORT).show();
        });

        updatePreview();
    }

    private View buildSlotCard(SlotUI ui) {
        LinearLayout card = new LinearLayout(this);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardLp.topMargin = dp(12);
        card.setLayoutParams(cardLp);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(getColor(R.color.card_bg));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));

        // Header row
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView titleTv = new TextView(this);
        titleTv.setText(ui.title);
        titleTv.setTextColor(getColor(R.color.text_primary));
        titleTv.setTextSize(15);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleTv.setLayoutParams(titleLp);
        header.addView(titleTv);

        if (ui.hasVisibilityToggle) {
            ui.cbShow = new CheckBox(this);
            ui.cbShow.setText("Show");
            ui.cbShow.setTextColor(getColor(R.color.text_primary));
            ui.cbShow.setOnCheckedChangeListener((b, checked) -> updatePreview());
            header.addView(ui.cbShow);
        }
        card.addView(header);

        // Editable text input
        if (ui.hasTextInput) {
            ui.etText = new EditText(this);
            LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            etLp.topMargin = dp(6);
            ui.etText.setLayoutParams(etLp);
            ui.etText.setBackgroundColor(getColor(R.color.input_bg));
            ui.etText.setTextColor(getColor(R.color.text_primary));
            ui.etText.setHintTextColor(getColor(R.color.text_secondary));
            ui.etText.setPadding(dp(10), dp(10), dp(10), dp(10));
            ui.etText.setHint("Type any text (or {greeting})");
            ui.etText.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) { updatePreview(); }
            });
            card.addView(ui.etText);
        }

        // Size label + SeekBar
        ui.lblSize = new TextView(this);
        LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lblLp.topMargin = dp(8);
        ui.lblSize.setLayoutParams(lblLp);
        ui.lblSize.setTextColor(getColor(R.color.text_secondary));
        ui.lblSize.setTextSize(12);
        card.addView(ui.lblSize);

        ui.sbSize = new SeekBar(this);
        ui.sbSize.setMax(38); // 10..48 sp
        ui.sbSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { updatePreview(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        card.addView(ui.sbSize);

        // Color Picker Button
        ui.btnColor = new Button(this);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnLp.topMargin = dp(6);
        ui.btnColor.setLayoutParams(btnLp);
        ui.btnColor.setAllCaps(false);
        ui.btnColor.setOnClickListener(v -> ColorPickerDialog.show(
                this,
                ui.title + " Color",
                ui.color,
                picked -> {
                    ui.color = picked;
                    styleColorButton(ui.btnColor, "Pick Color", picked);
                    updatePreview();
                }
        ));
        card.addView(ui.btnColor);

        // Style row: Bold / Italic / Underline / Normal
        LinearLayout styleRow = new LinearLayout(this);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.topMargin = dp(8);
        styleRow.setLayoutParams(rowLp);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);

        ui.tbBold = makeToggle("B", "B");
        ui.tbItalic = makeToggle("I", "I");
        ui.tbUnderline = makeToggle("U", "U");

        Button btnNormal = new Button(this);
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(0, dp(40), 1.3f);
        btnNormal.setLayoutParams(nLp);
        btnNormal.setText("Normal");
        btnNormal.setAllCaps(false);
        btnNormal.setTextSize(12);
        btnNormal.setOnClickListener(v -> {
            ui.tbBold.setChecked(false);
            ui.tbItalic.setChecked(false);
            ui.tbUnderline.setChecked(false);
            updatePreview();
        });

        styleRow.addView(ui.tbBold);
        if (ui.hasTextInput) {
            styleRow.addView(ui.tbItalic);
        } else {
            ui.tbItalic.setChecked(false);
        }
        styleRow.addView(ui.tbUnderline);
        styleRow.addView(btnNormal);

        card.addView(styleRow);
        return card;
    }

    private ToggleButton makeToggle(String offText, String onText) {
        ToggleButton tb = new ToggleButton(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        lp.setMarginEnd(dp(6));
        tb.setLayoutParams(lp);
        tb.setTextOff(offText);
        tb.setTextOn(onText);
        tb.setText(offText);
        tb.setOnCheckedChangeListener((b, checked) -> updatePreview());
        return tb;
    }

    private void styleColorButton(Button btn, String prefix, int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dp(8));
        gd.setColor(color);
        gd.setStroke(dp(1), Color.parseColor("#888888"));
        btn.setBackground(gd);

        double lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
        btn.setTextColor(lum > 0.55 || Color.alpha(color) < 100 ? Color.BLACK : Color.WHITE);
        btn.setText(prefix + "  " + String.format("#%08X", color));
    }

    private void loadPrefs() {
        SharedPreferences p = WidgetPrefs.get(this);
        int bgMode = p.getInt(WidgetPrefs.KEY_BG_MODE, WidgetPrefs.BG_TRANSPARENT);
        customBgColor = p.getInt(WidgetPrefs.KEY_BG_COLOR, Color.parseColor("#CC1E242E"));
        spBgMode.setSelection(bgMode);
        styleColorButton(btnBgColor, "Background Color", customBgColor);
        btnBgColor.setVisibility(bgMode == WidgetPrefs.BG_CUSTOM ? View.VISIBLE : View.GONE);

        spFont.setSelection(p.getInt(WidgetPrefs.KEY_FONT, 0));

        for (SlotUI ui : slots) {
            if ("l1".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_TEXT_1, "Hello Rohan,"));
            if ("l2".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_TEXT_2, "{greeting}"));
            if ("l3".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_TEXT_3, ""));
            if ("date".equals(ui.slot)) ui.cbShow.setChecked(p.getBoolean(WidgetPrefs.KEY_SHOW_DATE, true));
            if ("time".equals(ui.slot)) ui.cbShow.setChecked(p.getBoolean(WidgetPrefs.KEY_SHOW_TIME, true));

            int size = WidgetPrefs.getSize(p, ui.slot, WidgetPrefs.defaultSizeFor(ui.slot));
            ui.sbSize.setProgress(Math.max(0, size - MIN_SIZE_SP));
            ui.color = WidgetPrefs.getColor(p, ui.slot, WidgetPrefs.defaultColorFor(ui.slot));
            styleColorButton(ui.btnColor, "Pick Color", ui.color);
            ui.tbBold.setChecked(WidgetPrefs.isBold(p, ui.slot, WidgetPrefs.defaultBoldFor(ui.slot)));
            ui.tbItalic.setChecked(WidgetPrefs.isItalic(p, ui.slot, false));
            ui.tbUnderline.setChecked(WidgetPrefs.isUnderline(p, ui.slot, false));
        }
    }

    private void resetDefaults() {
        spBgMode.setSelection(WidgetPrefs.BG_TRANSPARENT);
        customBgColor = Color.parseColor("#CC1E242E");
        styleColorButton(btnBgColor, "Background Color", customBgColor);
        spFont.setSelection(0);

        for (SlotUI ui : slots) {
            if ("l1".equals(ui.slot)) ui.etText.setText("Hello Rohan,");
            if ("l2".equals(ui.slot)) ui.etText.setText("{greeting}");
            if ("l3".equals(ui.slot)) ui.etText.setText("");
            if ("date".equals(ui.slot)) ui.cbShow.setChecked(true);
            if ("time".equals(ui.slot)) ui.cbShow.setChecked(true);

            ui.sbSize.setProgress(WidgetPrefs.defaultSizeFor(ui.slot) - MIN_SIZE_SP);
            ui.color = WidgetPrefs.defaultColorFor(ui.slot);
            styleColorButton(ui.btnColor, "Pick Color", ui.color);
            ui.tbBold.setChecked(WidgetPrefs.defaultBoldFor(ui.slot));
            ui.tbItalic.setChecked(false);
            ui.tbUnderline.setChecked(false);
        }
        updatePreview();
    }

    private void savePrefs() {
        SharedPreferences.Editor ed = WidgetPrefs.get(this).edit();
        ed.putInt(WidgetPrefs.KEY_BG_MODE, spBgMode.getSelectedItemPosition());
        ed.putInt(WidgetPrefs.KEY_BG_COLOR, customBgColor);
        ed.putInt(WidgetPrefs.KEY_FONT, spFont.getSelectedItemPosition());

        for (SlotUI ui : slots) {
            if ("l1".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_TEXT_1, ui.etText.getText().toString());
            if ("l2".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_TEXT_2, ui.etText.getText().toString());
            if ("l3".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_TEXT_3, ui.etText.getText().toString());
            if ("date".equals(ui.slot)) ed.putBoolean(WidgetPrefs.KEY_SHOW_DATE, ui.cbShow.isChecked());
            if ("time".equals(ui.slot)) ed.putBoolean(WidgetPrefs.KEY_SHOW_TIME, ui.cbShow.isChecked());

            ed.putInt(ui.slot + "_size", ui.sbSize.getProgress() + MIN_SIZE_SP);
            ed.putInt(ui.slot + "_color", ui.color);
            ed.putBoolean(ui.slot + "_bold", ui.tbBold.isChecked());
            ed.putBoolean(ui.slot + "_italic", ui.tbItalic.isChecked());
            ed.putBoolean(ui.slot + "_underline", ui.tbUnderline.isChecked());
        }
        ed.apply();
    }

    private void refreshWidgets() {
        Intent intent = new Intent(this, GreetingWidgetProvider.class);
        intent.setAction(GreetingWidgetProvider.ACTION_REFRESH);
        sendBroadcast(intent);
    }

    private void updatePreview() {
        int bgMode = spBgMode.getSelectedItemPosition();
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(24));
        if (bgMode == WidgetPrefs.BG_TRANSPARENT) {
            // Subtle wallpaper-like tint inside the app preview only so transparent text is easy to judge
            bg.setColor(WidgetPrefs.isDarkTheme(this) ? Color.parseColor("#263238") : Color.parseColor("#607D8B"));
        } else if (bgMode == WidgetPrefs.BG_AUTO_THEME) {
            bg.setColor(WidgetPrefs.resolveAutoBgColor(this));
        } else {
            bg.setColor(customBgColor);
        }
        previewContainer.setBackground(bg);

        int fontIndex = spFont.getSelectedItemPosition();
        String greeting = GreetingWidgetProvider.getGreeting();

        applyPreview(slots[0], previewLine1, fontIndex, WidgetPrefs.resolvePlaceholders(slots[0].etText.getText().toString(), greeting));
        applyPreview(slots[1], previewLine2, fontIndex, WidgetPrefs.resolvePlaceholders(slots[1].etText.getText().toString(), greeting));
        applyPreview(slots[2], previewLine3, fontIndex, WidgetPrefs.resolvePlaceholders(slots[2].etText.getText().toString(), greeting));

        String dateStr = new SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault()).format(new Date());
        String timeStr = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());

        previewDate.setVisibility(slots[3].cbShow.isChecked() ? View.VISIBLE : View.GONE);
        applyPreview(slots[3], previewDate, fontIndex, dateStr);

        previewTime.setVisibility(slots[4].cbShow.isChecked() ? View.VISIBLE : View.GONE);
        applyPreview(slots[4], previewTime, fontIndex, timeStr);
    }

    private void applyPreview(SlotUI ui, TextView tv, int fontIndex, String text) {
        int size = ui.sbSize.getProgress() + MIN_SIZE_SP;
        ui.lblSize.setText("Font Size: " + size + " sp");

        if (ui.hasTextInput) {
            tv.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
            tv.setText(text);
        } else {
            tv.setText(text);
        }

        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        tv.setTextColor(ui.color);
        tv.setTypeface(WidgetPrefs.getPreviewTypeface(fontIndex, ui.tbBold.isChecked(), ui.tbItalic.isChecked()));

        int flags = tv.getPaintFlags();
        if (ui.tbUnderline.isChecked()) flags |= Paint.UNDERLINE_TEXT_FLAG;
        else flags &= ~Paint.UNDERLINE_TEXT_FLAG;
        tv.setPaintFlags(flags);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
