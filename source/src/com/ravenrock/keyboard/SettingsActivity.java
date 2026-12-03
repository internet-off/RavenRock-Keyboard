package com.ravenrock.keyboard;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
public class SettingsActivity extends Activity {
    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(Color.BLACK);
        SharedPreferences p = getSharedPreferences("ravenrock_prefs", 0);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(64, 90, 64, 64);
        l.setBackgroundColor(Color.BLACK);
        TextView t = new TextView(this);
        t.setText("RavenRock");
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(0xFFF2F2F5);
        t.setPadding(0, 0, 0, 48);
        l.addView(t);
        ColorStateList tint = new ColorStateList(
            new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
            new int[]{0xFFFF8C00, 0xFF6E6E73}
        );
        RadioGroup rg = new RadioGroup(this);
        RadioButton d1 = new RadioButton(this);
        d1.setText("Тёмная тема (#000000)");
        d1.setTextColor(0xFFF2F2F5); d1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        d1.setButtonTintList(tint); d1.setPadding(16, 20, 0, 20); d1.setId(1);
        RadioButton d2 = new RadioButton(this);
        d2.setText("Светлая тема (#ECEEF0)");
        d2.setTextColor(0xFFF2F2F5); d2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        d2.setButtonTintList(tint); d2.setPadding(16, 20, 0, 20); d2.setId(2);
        rg.addView(d1); rg.addView(d2);
        rg.check(p.getBoolean("light_theme", false) ? 2 : 1);
        rg.setOnCheckedChangeListener((g, id) -> p.edit().putBoolean("light_theme", id == 2).apply());
        l.addView(rg);
        CheckBox cb = new CheckBox(this);
        cb.setText("Enter делает перенос строки");
        cb.setTextColor(0xFFF2F2F5); cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        cb.setButtonTintList(tint); cb.setPadding(16, 28, 0, 20);
        cb.setChecked(p.getBoolean("direct_enter_newline", false));
        cb.setOnCheckedChangeListener((b, c) -> p.edit().putBoolean("direct_enter_newline", c).apply());
        l.addView(cb);
        int blue = 0xFF4285F4;
        TextView b1 = new TextView(this);
        b1.setText("1. Включить RavenRock в настройках");
        b1.setTextColor(blue); b1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16); b1.setPadding(0, 56, 0, 28);
        b1.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        l.addView(b1);
        TextView b2 = new TextView(this);
        b2.setText("2. Выбрать клавиатуру");
        b2.setTextColor(0xFF4285F4); b2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16); b2.setPadding(0, 28, 0, 28);
        b2.setOnClickListener(v -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        l.addView(b2);
        setContentView(l);
    }
}
