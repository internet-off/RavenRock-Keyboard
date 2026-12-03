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
    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(Color.BLACK);
        SharedPreferences p = getSharedPreferences("ravenrock_prefs", 0);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(64, 90, 64, 64);
        l.setBackgroundColor(Color.BLACK);

        TextView t = new TextView(this);
        t.setText("RavenRock");
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(0xFFF2F2F5);
        t.setPadding(0, 0, 0, 40);
        l.addView(t);

        ColorStateList tint = new ColorStateList(
            new int[][]{ new int[]{android.R.attr.state_checked}, new int[]{} },
            new int[]{ 0xFFFF8C00, 0xFF6E6E73 }
        );

        l.addView(hdr("Тема оформления", 0));
        RadioGroup rgT = new RadioGroup(this);
        rgT.addView(rad("Тёмная тема (#000000)", 1, tint));
        rgT.addView(rad("Светлая тема (#ECEEF0)", 2, tint));
        rgT.check(p.getBoolean("light_theme", false) ? 2 : 1);
        rgT.setOnCheckedChangeListener((g, id) -> p.edit().putBoolean("light_theme", id == 2).apply());
        l.addView(rgT);

        l.addView(hdr("Enter при пустом поле клавиатуры", 48));
        RadioGroup rgE = new RadioGroup(this);
        rgE.addView(rad("Стандартно (действие формы)", 10, tint));
        rgE.addView(rad("Верхний Enter (стрелка) — перенос строки", 11, tint));
        rgE.addView(rad("Нижний Enter (клавиатура) — перенос строки", 12, tint));
        int em = p.getInt("empty_enter_mode", 0);
        rgE.check(em == 1 ? 11 : (em == 2 ? 12 : 10));
        rgE.setOnCheckedChangeListener((g, id) ->
            p.edit().putInt("empty_enter_mode", id == 11 ? 1 : (id == 12 ? 2 : 0)).apply()
        );
        l.addView(rgE);

        l.addView(hdr("Режим работы по умолчанию", 48));
        RadioGroup rgM = new RadioGroup(this);
        rgM.addView(rad("Обычный (буфер текста)", 20, tint));
        rgM.addView(rad("Зеркало поля ввода", 21, tint));
        rgM.check(p.getBoolean("default_mirror_mode", false) ? 21 : 20);
        rgM.setOnCheckedChangeListener((g, id) ->
            p.edit().putBoolean("default_mirror_mode", id == 21).apply()
        );
        l.addView(rgM);

        l.addView(hdr("Поля под клавиатурой (ссылки / текст)", 48));
        CheckBox cb = new CheckBox(this);
        cb.setText("Авто-зеркало при тапе в непустое поле");
        cb.setTextColor(0xFFF2F2F5);
        cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        cb.setButtonTintList(tint);
        cb.setPadding(16, 16, 0, 16);
        cb.setChecked(p.getBoolean("auto_mirror", true));
        cb.setOnCheckedChangeListener((b, c) -> p.edit().putBoolean("auto_mirror", c).apply());
        l.addView(cb);

        CheckBox cbKeep = new CheckBox(this);
        cbKeep.setText("Верхний Enter из «Зеркала» сохраняет текст в буфер");
        cbKeep.setTextColor(0xFFF2F2F5);
        cbKeep.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        cbKeep.setButtonTintList(tint);
        cbKeep.setPadding(16, 16, 0, 16);
        cbKeep.setChecked(p.getBoolean("mirror_enter_to_buffer", false));
        cbKeep.setOnCheckedChangeListener((b, c) -> p.edit().putBoolean("mirror_enter_to_buffer", c).commit());
        l.addView(cbKeep);

        CheckBox cbMin = new CheckBox(this);
        cbMin.setText("Скрыть верхнее поле (только клавиатура)");
        cbMin.setTextColor(0xFFF2F2F5);
        cbMin.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        cbMin.setButtonTintList(tint);
        cbMin.setPadding(16, 16, 0, 16);
        cbMin.setChecked(p.getBoolean("hide_top_bar", false));
        cbMin.setOnCheckedChangeListener((b, c) -> p.edit().putBoolean("hide_top_bar", c).commit());
        l.addView(cbMin);

        int blue = 0xFF4285F4;
        TextView b1 = new TextView(this);
        b1.setText("1. Включить RavenRock в настройках");
        b1.setTextColor(blue);
        b1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b1.setPadding(0, 56, 0, 24);
        b1.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        l.addView(b1);

        TextView b2 = new TextView(this);
        b2.setText("2. Выбрать клавиатуру");
        b2.setTextColor(blue);
        b2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b2.setPadding(0, 24, 0, 28);
        b2.setOnClickListener(v -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        l.addView(b2);

        scroll.addView(l);
        setContentView(scroll);
    }

    private TextView hdr(String txt, int top) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTextColor(0xFF8E8E93);
        tv.setPadding(0, top, 0, 12);
        return tv;
    }

    private RadioButton rad(String txt, int id, ColorStateList tint) {
        RadioButton rb = new RadioButton(this);
        rb.setText(txt);
        rb.setTextColor(0xFFF2F2F5);
        rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        rb.setButtonTintList(tint);
        rb.setPadding(16, 18, 0, 18);
        rb.setId(id);
        return rb;
    }
}
