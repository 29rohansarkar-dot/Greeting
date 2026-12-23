package com.rohan.greetingwidget;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int MIN_SIZE_SP = 10;
    private static final int REQ_IMPORT_FONT = 2001;
    private static final int REQ_IMPORT_BG_IMAGE = 2002;

    private static class SlotUI {
        final String slot;
        final String title;
        final boolean hasTextInput;
        final boolean isClock;

        EditText etText;
        CheckBox cbShow;
        TextView lblSize;
        SeekBar sbSize;
        Button btnColor;
        ToggleButton tbBold, tbItalic, tbUnderline;
        int color;

        SlotUI(String slot, String title, boolean hasTextInput, boolean isClock) {
            this.slot = slot;
            this.title = title;
            this.hasTextInput = hasTextInput;
            this.isClock = isClock;
        }
    }

    private FrameLayout previewContainer;
    private ImageView previewBgImage;
    private TextView previewLine1, previewLine2, previewLine3, previewDate, previewTime, previewDtInline;
    private Spinner spBgMode, spFont;
    private Button btnBgColor, btnDeleteFont, btnRemoveBgImage;
    private LinearLayout bgImageControls;
    private SeekBar sbBgBrightness, sbBgBlur;
    private TextView lblBgBrightness, lblBgBlur;
    private CheckBox cbDtSameLine;
    private int customBgColor;

    private final List<String> customFontFiles = new ArrayList<>();
    private SlotUI[] slots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewContainer = findViewById(R.id.preview_container);
        previewBgImage = findViewById(R.id.preview_bg_image);
        previewLine1 = findViewById(R.id.preview_line1);
        previewLine2 = findViewById(R.id.preview_line2);
        previewLine3 = findViewById(R.id.preview_line3);
        previewDate = findViewById(R.id.preview_date);
        previewTime = findViewById(R.id.preview_time);
        previewDtInline = findViewById(R.id.preview_dt_inline);

        spBgMode = findViewById(R.id.sp_bg_mode);
        btnBgColor = findViewById(R.id.btn_bg_color);
        bgImageControls = findViewById(R.id.bg_image_controls);
        btnRemoveBgImage = findViewById(R.id.btn_remove_bg_image);
        sbBgBrightness = findViewById(R.id.sb_bg_brightness);
        sbBgBlur = findViewById(R.id.sb_bg_blur);
        lblBgBrightness = findViewById(R.id.lbl_bg_brightness);
        lblBgBlur = findViewById(R.id.lbl_bg_blur);

        spFont = findViewById(R.id.sp_font);
        btnDeleteFont = findViewById(R.id.btn_delete_font);
        cbDtSameLine = findViewById(R.id.cb_dt_same_line);

        spBgMode.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, WidgetPrefs.BG_LABELS));

        // 7 completely independent slots!
        slots = new SlotUI[]{
                new SlotUI("l1", "Line 1", true, false),
                new SlotUI("l2", "Line 2", true, false),
                new SlotUI("l3", "Line 3 (optional)", true, false),
                new SlotUI("dp", "Date Prefix (e.g. Today is)", true, false),
                new SlotUI("date", "Date Value", false, true),
                new SlotUI("tp", "Time Prefix (e.g. and currently it is)", true, false),
                new SlotUI("time", "Time Value", false, true)
        };

        LinearLayout container = findViewById(R.id.sections_container);
        for (SlotUI ui : slots) {
            container.addView(buildSlotCard(ui));
        }

        rebuildFontSpinner();
        loadPrefs();

        spBgMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                btnBgColor.setVisibility(position == WidgetPrefs.BG_CUSTOM ? View.VISIBLE : View.GONE);
                bgImageControls.setVisibility(position == WidgetPrefs.BG_IMAGE ? View.VISIBLE : View.GONE);
                btnRemoveBgImage.setVisibility(
                        position == WidgetPrefs.BG_IMAGE && ImageBgProcessor.hasImage(MainActivity.this)
                                ? View.VISIBLE : View.GONE
                );
                updatePreview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        SeekBar.OnSeekBarChangeListener imgSliderListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                lblBgBrightness.setText("Brightness: " + sbBgBrightness.getProgress() + "%");
                lblBgBlur.setText("Blur: " + sbBgBlur.getProgress());
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                updatePreviewBg();
            }
        };
        sbBgBrightness.setOnSeekBarChangeListener(imgSliderListener);
        sbBgBlur.setOnSeekBarChangeListener(imgSliderListener);

        findViewById(R.id.btn_pick_bg_image).setOnClickListener(v -> openBgImagePicker());
        btnRemoveBgImage.setOnClickListener(v -> {
            ImageBgProcessor.removeImage(this);
            btnRemoveBgImage.setVisibility(View.GONE);
            updatePreviewBg();
            savePrefs();
            refreshWidgets();
            Toast.makeText(this, "Background image removed", Toast.LENGTH_SHORT).show();
        });

        spFont.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                btnDeleteFont.setVisibility(isCustomFontSelected() ? View.VISIBLE : View.GONE);
                updatePreview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        cbDtSameLine.setOnCheckedChangeListener((b, checked) -> updatePreview());

        btnBgColor.setOnClickListener(v -> ColorPickerDialog.show(
                this,
                "Widget Background Color",
                customBgColor,
                color -> {
                    customBgColor = color;
                    styleColorButton(btnBgColor, "Background Color", color);
                    updatePreviewBg();
                }
        ));

        findViewById(R.id.btn_import_font).setOnClickListener(v -> openFontPicker());

        btnDeleteFont.setOnClickListener(v -> {
            String selected = getSelectedCustomFontFile();
            if (!selected.isEmpty() && FontManager.deleteFont(this, selected)) {
                Toast.makeText(this, "Removed font: " + selected, Toast.LENGTH_SHORT).show();
                rebuildFontSpinner();
                spFont.setSelection(0);
                savePrefs();
                refreshWidgets();
                updatePreview();
            }
        });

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

    private void openBgImagePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, REQ_IMPORT_BG_IMAGE);
    }

    private void openFontPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "font/ttf",
                "font/otf",
                "application/x-font-ttf",
                "application/x-font-opentype",
                "application/octet-stream"
        });
        startActivityForResult(intent, REQ_IMPORT_FONT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_IMPORT_FONT) {
            try {
                File imported = FontManager.importFont(this, uri);
                rebuildFontSpinner();
                int idx = customFontFiles.indexOf(imported.getName());
                if (idx >= 0) {
                    spFont.setSelection(WidgetPrefs.BUILTIN_FONT_LABELS.length + idx);
                }
                Toast.makeText(this, "Installed font: " + imported.getName(), Toast.LENGTH_SHORT).show();
                updatePreview();
            } catch (Exception e) {
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_IMPORT_BG_IMAGE) {
            try {
                ImageBgProcessor.importImage(this, uri);
                spBgMode.setSelection(WidgetPrefs.BG_IMAGE);
                btnRemoveBgImage.setVisibility(View.VISIBLE);
                updatePreviewBg();
                Toast.makeText(this, "Background image added! Adjust brightness/blur below.", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void rebuildFontSpinner() {
        List<String> labels = new ArrayList<>();
        for (String b : WidgetPrefs.BUILTIN_FONT_LABELS) labels.add(b);
        customFontFiles.clear();
        for (File f : FontManager.listCustomFonts(this)) {
            customFontFiles.add(f.getName());
            labels.add("Custom: " + f.getName());
        }
        spFont.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
    }

    private boolean isCustomFontSelected() {
        return spFont.getSelectedItemPosition() >= WidgetPrefs.BUILTIN_FONT_LABELS.length;
    }

    private String getSelectedCustomFontFile() {
        int pos = spFont.getSelectedItemPosition();
        int customIdx = pos - WidgetPrefs.BUILTIN_FONT_LABELS.length;
        if (customIdx >= 0 && customIdx < customFontFiles.size()) {
            return customFontFiles.get(customIdx);
        }
        return "";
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

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView titleTv = new TextView(this);
        titleTv.setText(ui.title);
        titleTv.setTextColor(getColor(R.color.text_primary));
        titleTv.setTextSize(15);
        titleTv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleTv.setLayoutParams(titleLp);
        header.addView(titleTv);

        if (ui.isClock) {
            ui.cbShow = new CheckBox(this);
            ui.cbShow.setText("Show");
            ui.cbShow.setTextColor(getColor(R.color.text_primary));
            ui.cbShow.setOnCheckedChangeListener((b, checked) -> updatePreview());
            header.addView(ui.cbShow);
        }
        card.addView(header);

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
            if ("dp".equals(ui.slot)) {
                ui.etText.setHint("Leave blank to hide (e.g. Today is)");
            } else if ("tp".equals(ui.slot)) {
                ui.etText.setHint("Leave blank to hide (e.g. and currently it is)");
            } else {
                ui.etText.setHint("Type any text (or {greeting})");
            }
            ui.etText.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) { updatePreview(); }
            });
            card.addView(ui.etText);
        }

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
        ui.sbSize.setMax(38);
        ui.sbSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { updatePreview(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        card.addView(ui.sbSize);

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
        styleRow.addView(ui.tbItalic);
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
        sbBgBrightness.setProgress(p.getInt(WidgetPrefs.KEY_BG_BRIGHTNESS, 100));
        sbBgBlur.setProgress(p.getInt(WidgetPrefs.KEY_BG_BLUR, 0));
        lblBgBrightness.setText("Brightness: " + sbBgBrightness.getProgress() + "%");
        lblBgBlur.setText("Blur: " + sbBgBlur.getProgress());

        spBgMode.setSelection(bgMode);
        styleColorButton(btnBgColor, "Background Color", customBgColor);
        btnBgColor.setVisibility(bgMode == WidgetPrefs.BG_CUSTOM ? View.VISIBLE : View.GONE);
        bgImageControls.setVisibility(bgMode == WidgetPrefs.BG_IMAGE ? View.VISIBLE : View.GONE);
        btnRemoveBgImage.setVisibility(
                bgMode == WidgetPrefs.BG_IMAGE && ImageBgProcessor.hasImage(this) ? View.VISIBLE : View.GONE
        );

        String savedCustom = p.getString(WidgetPrefs.KEY_CUSTOM_FONT_FILE, "");
        int customIdx = customFontFiles.indexOf(savedCustom);
        if (customIdx >= 0) {
            spFont.setSelection(WidgetPrefs.BUILTIN_FONT_LABELS.length + customIdx);
        } else {
            spFont.setSelection(Math.min(WidgetPrefs.BUILTIN_FONT_LABELS.length - 1, p.getInt(WidgetPrefs.KEY_FONT, 0)));
        }

        cbDtSameLine.setChecked(p.getBoolean(WidgetPrefs.KEY_DT_SAME_LINE, false));

        for (SlotUI ui : slots) {
            if ("l1".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_TEXT_1, "Hello Rohan,"));
            if ("l2".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_TEXT_2, "{greeting}"));
            if ("l3".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_TEXT_3, ""));
            if ("dp".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_DATE_PREFIX, WidgetPrefs.DEFAULT_DATE_PREFIX));
            if ("date".equals(ui.slot)) ui.cbShow.setChecked(p.getBoolean(WidgetPrefs.KEY_SHOW_DATE, true));
            if ("tp".equals(ui.slot)) ui.etText.setText(p.getString(WidgetPrefs.KEY_TIME_PREFIX, WidgetPrefs.DEFAULT_TIME_PREFIX));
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
        sbBgBrightness.setProgress(100);
        sbBgBlur.setProgress(0);
        styleColorButton(btnBgColor, "Background Color", customBgColor);
        spFont.setSelection(0);
        cbDtSameLine.setChecked(false);

        for (SlotUI ui : slots) {
            if ("l1".equals(ui.slot)) ui.etText.setText("Hello Rohan,");
            if ("l2".equals(ui.slot)) ui.etText.setText("{greeting}");
            if ("l3".equals(ui.slot)) ui.etText.setText("");
            if ("dp".equals(ui.slot)) ui.etText.setText(WidgetPrefs.DEFAULT_DATE_PREFIX);
            if ("date".equals(ui.slot)) ui.cbShow.setChecked(true);
            if ("tp".equals(ui.slot)) ui.etText.setText(WidgetPrefs.DEFAULT_TIME_PREFIX);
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
        ed.putInt(WidgetPrefs.KEY_BG_BRIGHTNESS, sbBgBrightness.getProgress());
        ed.putInt(WidgetPrefs.KEY_BG_BLUR, sbBgBlur.getProgress());
        ed.putBoolean(WidgetPrefs.KEY_DT_SAME_LINE, cbDtSameLine.isChecked());

        if (isCustomFontSelected()) {
            ed.putInt(WidgetPrefs.KEY_FONT, 0);
            ed.putString(WidgetPrefs.KEY_CUSTOM_FONT_FILE, getSelectedCustomFontFile());
        } else {
            ed.putInt(WidgetPrefs.KEY_FONT, spFont.getSelectedItemPosition());
            ed.putString(WidgetPrefs.KEY_CUSTOM_FONT_FILE, "");
        }

        for (SlotUI ui : slots) {
            if ("l1".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_TEXT_1, ui.etText.getText().toString());
            if ("l2".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_TEXT_2, ui.etText.getText().toString());
            if ("l3".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_TEXT_3, ui.etText.getText().toString());
            if ("dp".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_DATE_PREFIX, ui.etText.getText().toString());
            if ("date".equals(ui.slot)) ed.putBoolean(WidgetPrefs.KEY_SHOW_DATE, ui.cbShow.isChecked());
            if ("tp".equals(ui.slot)) ed.putString(WidgetPrefs.KEY_TIME_PREFIX, ui.etText.getText().toString());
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

    private void updatePreviewBg() {
        int bgMode = spBgMode.getSelectedItemPosition();
        if (bgMode == WidgetPrefs.BG_IMAGE && ImageBgProcessor.hasImage(this)) {
            previewContainer.setBackground(null);
            previewBgImage.setVisibility(View.VISIBLE);
            Bitmap processed = ImageBgProcessor.process(
                    this, sbBgBrightness.getProgress(), sbBgBlur.getProgress(), 24
            );
            previewBgImage.setImageBitmap(processed);
        } else {
            previewBgImage.setVisibility(View.GONE);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(dp(24));
            if (bgMode == WidgetPrefs.BG_AUTO_THEME) {
                bg.setColor(WidgetPrefs.resolveAutoBgColor(this));
            } else if (bgMode == WidgetPrefs.BG_CUSTOM) {
                bg.setColor(customBgColor);
            } else {
                bg.setColor(WidgetPrefs.isDarkTheme(this) ? Color.parseColor("#263238") : Color.parseColor("#607D8B"));
            }
            previewContainer.setBackground(bg);
        }
    }

    private void updatePreview() {
        updatePreviewBg();

        for (SlotUI ui : slots) {
            ui.lblSize.setText("Font Size: " + (ui.sbSize.getProgress() + MIN_SIZE_SP) + " sp");
        }

        String customFontFile = getSelectedCustomFontFile();
        int fontIndex = isCustomFontSelected() ? 0 : spFont.getSelectedItemPosition();
        String greeting = GreetingWidgetProvider.getGreeting();

        applyPreview(slots[0], previewLine1, fontIndex, customFontFile, WidgetPrefs.resolvePlaceholders(slots[0].etText.getText().toString(), greeting));
        applyPreview(slots[1], previewLine2, fontIndex, customFontFile, WidgetPrefs.resolvePlaceholders(slots[1].etText.getText().toString(), greeting));
        applyPreview(slots[2], previewLine3, fontIndex, customFontFile, WidgetPrefs.resolvePlaceholders(slots[2].etText.getText().toString(), greeting));

        SlotUI dpSlot = slots[3];
        SlotUI dateSlot = slots[4];
        SlotUI tpSlot = slots[5];
        SlotUI timeSlot = slots[6];

        String dpText = dpSlot.etText.getText().toString().trim();
        String tpText = tpSlot.etText.getText().toString().trim();

        Date now = new Date();
        String dateRaw = new SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault()).format(now);
        String timePattern = DateFormat.is24HourFormat(this) ? "HH:mm" : "h:mm a";
        String timeRaw = new SimpleDateFormat(timePattern, Locale.getDefault()).format(now);

        boolean showDate = dateSlot.cbShow.isChecked();
        boolean showTime = timeSlot.cbShow.isChecked();
        boolean sameLine = cbDtSameLine.isChecked();

        if (sameLine && (showDate || showTime)) {
            previewDate.setVisibility(View.GONE);
            previewTime.setVisibility(View.GONE);
            previewDtInline.setVisibility(View.VISIBLE);

            SpannableStringBuilder ssb = new SpannableStringBuilder();
            if (showDate) {
                if (!dpText.isEmpty()) {
                    appendInlineSpan(ssb, dpSlot, dpText, fontIndex, customFontFile);
                    ssb.append(" ");
                }
                appendInlineSpan(ssb, dateSlot, dateRaw, fontIndex, customFontFile);
            }
            if (showTime) {
                if (ssb.length() > 0) ssb.append(" ");
                if (!tpText.isEmpty()) {
                    appendInlineSpan(ssb, tpSlot, tpText, fontIndex, customFontFile);
                    ssb.append(" ");
                }
                appendInlineSpan(ssb, timeSlot, timeRaw, fontIndex, customFontFile);
            }
            previewDtInline.setText(ssb);
        } else {
            previewDtInline.setVisibility(View.GONE);

            if (showDate) {
                SpannableStringBuilder dsb = new SpannableStringBuilder();
                if (!dpText.isEmpty()) {
                    appendInlineSpan(dsb, dpSlot, dpText, fontIndex, customFontFile);
                    dsb.append(" ");
                }
                appendInlineSpan(dsb, dateSlot, dateRaw, fontIndex, customFontFile);
                previewDate.setVisibility(View.VISIBLE);
                previewDate.setText(dsb);
            } else {
                previewDate.setVisibility(View.GONE);
            }

            if (showTime) {
                SpannableStringBuilder tsb = new SpannableStringBuilder();
                if (!tpText.isEmpty()) {
                    appendInlineSpan(tsb, tpSlot, tpText, fontIndex, customFontFile);
                    tsb.append(" ");
                }
                appendInlineSpan(tsb, timeSlot, timeRaw, fontIndex, customFontFile);
                previewTime.setVisibility(View.VISIBLE);
                previewTime.setText(tsb);
            } else {
                previewTime.setVisibility(View.GONE);
            }
        }
    }

    private void appendInlineSpan(SpannableStringBuilder ssb, SlotUI ui, String text, int fontIndex, String customFontFile) {
        SpannableString span = new SpannableString(text);
        int sizePx = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, ui.sbSize.getProgress() + MIN_SIZE_SP, getResources().getDisplayMetrics()));
        span.setSpan(new AbsoluteSizeSpan(sizePx, false), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new ForegroundColorSpan(ui.color), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Typeface tf = WidgetPrefs.getTypeface(this, fontIndex, customFontFile, ui.tbBold.isChecked(), ui.tbItalic.isChecked());
        span.setSpan(new MetricAffectingSpan() {
            @Override public void updateMeasureState(TextPaint p) { p.setTypeface(tf); }
            @Override public void updateDrawState(TextPaint p) { p.setTypeface(tf); }
        }, 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (ui.tbBold.isChecked() && ui.tbItalic.isChecked()) {
            span.setSpan(new StyleSpan(Typeface.BOLD_ITALIC), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (ui.tbBold.isChecked()) {
            span.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (ui.tbItalic.isChecked()) {
            span.setSpan(new StyleSpan(Typeface.ITALIC), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (ui.tbUnderline.isChecked()) {
            span.setSpan(new UnderlineSpan(), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        ssb.append(span);
    }

    private void applyPreview(SlotUI ui, TextView tv, int fontIndex, String customFontFile, String text) {
        int size = ui.sbSize.getProgress() + MIN_SIZE_SP;
        tv.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        tv.setTextColor(ui.color);
        tv.setTypeface(WidgetPrefs.getTypeface(this, fontIndex, customFontFile, ui.tbBold.isChecked(), ui.tbItalic.isChecked()));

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
