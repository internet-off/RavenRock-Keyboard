package com.ravenrock.keyboard;

import android.content.SharedPreferences;
import android.graphics.*;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputConnection;
import android.widget.*;

public class RavenRockIME extends InputMethodService {
    private RavenRockView kbView;
    private EditText bufferView;
    private LinearLayout rootLayout, topBar;
    private View divider;
    private ImageButton deployBtn;
    private boolean isLight = false;

    @Override
    public View onCreateInputView() {
        float dp = getResources().getDisplayMetrics().density;
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding((int)(14 * dp), (int)(6 * dp), (int)(8 * dp), (int)(6 * dp));

        bufferView = new EditText(this);
        bufferView.setBackgroundColor(Color.TRANSPARENT);
        bufferView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        bufferView.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        bufferView.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        bufferView.setMaxLines(3);
        bufferView.setMinLines(1);
        bufferView.setVerticalScrollBarEnabled(true);
        bufferView.setShowSoftInputOnFocus(false);
        bufferView.setCursorVisible(true);
        bufferView.setFocusable(true);
        bufferView.setFocusableInTouchMode(true);
        bufferView.setHint("Ввод текста...");
        bufferView.setPadding(0, (int)(4 * dp), (int)(6 * dp), (int)(4 * dp));
        bufferView.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            v.requestFocus();
            return false;
        });

        topBar.addView(bufferView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        deployBtn = new ImageButton(this);
        deployBtn.setBackgroundColor(Color.TRANSPARENT);
        int btnSize = (int)(40 * dp);
        deployBtn.setLayoutParams(new LinearLayout.LayoutParams(btnSize, btnSize));
        deployBtn.setOnClickListener(v -> deployText());
        topBar.addView(deployBtn);

        divider = new View(this);
        divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(1 * dp)));

        kbView = new RavenRockView(this);
        kbView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(228 * dp)));
        kbView.listener = new RavenRockView.Listener() {
            @Override public void onText(String t) {
                bufferView.requestFocus();
                int start = Math.max(bufferView.getSelectionStart(), 0);
                int end = Math.max(bufferView.getSelectionEnd(), 0);
                bufferView.getText().replace(Math.min(start, end), Math.max(start, end), t);
            }
            @Override public void onBackspace() {
                int len = bufferView.length();
                if (len > 0) {
                    int start = Math.max(bufferView.getSelectionStart(), 0);
                    int end = Math.max(bufferView.getSelectionEnd(), 0);
                    if (start != end) {
                        bufferView.getText().delete(Math.min(start, end), Math.max(start, end));
                    } else if (start > 0) {
                        bufferView.getText().delete(start - 1, start);
                    }
                } else {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        CharSequence sel = ic.getSelectedText(0);
                        if (sel != null && sel.length() > 0) {
                            ic.commitText("", 1);
                        } else {
                            ic.deleteSurroundingText(1, 0);
                        }
                    }
                }
            }
            @Override public void onEnter() {
                if (bufferView.length() > 0) {
                    onText("\n");
                } else {
                    sendDefaultEditorAction(true);
                }
            }
        };

        rootLayout.addView(topBar);
        rootLayout.addView(divider);
        rootLayout.addView(kbView);
        applyTheme();
        return rootLayout;
    }

    @Override
    public void onStartInputView(android.view.inputmethod.EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        applyTheme();
        if (bufferView != null) bufferView.requestFocus();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public void onComputeInsets(Insets outInsets) {
        super.onComputeInsets(outInsets);
        int h = getWindow().getWindow().getDecorView().getHeight();
        outInsets.contentTopInsets = h;
        outInsets.visibleTopInsets = h;
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_FRAME;
    }

    private void applyTheme() {
        SharedPreferences p = getSharedPreferences("ravenrock_prefs", 0);
        isLight = p.getBoolean("light_theme", false);
        if (kbView != null) {
            kbView.isLight = isLight;
            kbView.invalidate();
        }
        int barBg = isLight ? 0xFFFFFFFF : 0xFF000000;
        int fg = isLight ? 0xFF111113 : 0xFFF2F2F5;
        int hint = isLight ? 0xFF8E8E93 : 0xFF636366;
        if (topBar != null) topBar.setBackgroundColor(barBg);
        if (bufferView != null) {
            bufferView.setTextColor(fg);
            bufferView.setHintTextColor(hint);
            bufferView.setHighlightColor(0x55FF8C00);
        }
        if (divider != null) divider.setBackgroundColor(isLight ? 0xFFE5E5EA : 0xFF1C1C1E);
        if (deployBtn != null) deployBtn.setImageBitmap(createArrowBitmap(fg));
    }

    private Bitmap createArrowBitmap(int color) {
        int s = (int)(28 * getResources().getDisplayMetrics().density);
        Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s * 0.08f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawLine(s * 0.5f, s * 0.8f, s * 0.5f, s * 0.22f, p);
        c.drawLine(s * 0.5f, s * 0.22f, s * 0.26f, s * 0.46f, p);
        c.drawLine(s * 0.5f, s * 0.22f, s * 0.74f, s * 0.46f, p);
        return bmp;
    }

    private void deployText() {
        InputConnection ic = getCurrentInputConnection();
        String txt = bufferView.getText().toString();
        if (ic != null && txt.length() > 0) {
            ic.commitText(txt, 1);
            bufferView.setText("");
        }
    }
}
