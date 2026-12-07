package com.ravenrock.keyboard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsActivity extends Activity {

    private LinearLayout root;
    private TextView titleView;
    private TextView btnEnable;
    private TextView btnSelect;
    private TextView themeLabel;
    private Switch themeSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences("ravenrock_prefs", MODE_PRIVATE);
        boolean isDark = prefs.getBoolean("dark_theme", true);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(56, 84, 56, 56);
        root.setGravity(Gravity.TOP);

        titleView = new TextView(this);
        titleView.setText("RavenRock");
        titleView.setTextSize(28f);
        titleView.setPadding(0, 0, 0, 56);
        root.addView(titleView);

        btnEnable = createPlainAction("1. Включить клавиатуру", () -> {
            startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
        });
        root.addView(btnEnable);

        btnSelect = createPlainAction("2. Выбрать клавиатуру", () -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        root.addView(btnSelect);

        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        themeRow.setGravity(Gravity.CENTER_VERTICAL);
        themeRow.setPadding(0, 36, 0, 24);

        themeLabel = new TextView(this);
        themeLabel.setTextSize(18f);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        themeLabel.setLayoutParams(labelParams);

        themeSwitch = new Switch(this);
        themeSwitch.setChecked(isDark);
        themeSwitch.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean("dark_theme", checked).apply();
            applyTheme(checked);
        });

        themeRow.addView(themeLabel);
        themeRow.addView(themeSwitch);
        root.addView(themeRow);

        setContentView(root);
        applyTheme(isDark);
    }

    private TextView createPlainAction(String text, Runnable action) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(18f);
        tv.setPadding(0, 28, 0, 28);
        tv.setBackgroundColor(Color.TRANSPARENT);

        tv.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(1.04f).scaleY(1.04f).setDuration(60).start();
                    return true;
                case MotionEvent.ACTION_UP:
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(60).start();
                    action.run();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(60).start();
                    return true;
            }
            return false;
        });
        return tv;
    }

    private void applyTheme(boolean isDark) {
        int bgColor = isDark ? 0xFF000000 : 0xFFF5F7F8;
        int fgColor = isDark ? 0xFFFFFFFF : 0xFF111111;
        int orange = 0xFFFF7A00;

        root.setBackgroundColor(bgColor);
        titleView.setTextColor(fgColor);
        btnEnable.setTextColor(fgColor);
        btnSelect.setTextColor(fgColor);
        themeLabel.setTextColor(fgColor);
        themeLabel.setText(isDark ? "Ночная тема" : "Дневная тема");

        if (themeSwitch.getThumbDrawable() != null) {
            themeSwitch.getThumbDrawable().setColorFilter(
                    isDark ? orange : 0xFFB0B5BA, PorterDuff.Mode.SRC_IN);
        }
        if (themeSwitch.getTrackDrawable() != null) {
            themeSwitch.getTrackDrawable().setColorFilter(
                    isDark ? 0x66FF7A00 : 0x44888888, PorterDuff.Mode.SRC_IN);
        }
    }
}
