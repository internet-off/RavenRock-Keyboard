package com.ravenrock.keyboard;

import android.content.SharedPreferences;
import android.graphics.*;
import android.inputmethodservice.InputMethodService;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.widget.*;

public class RavenRockIME extends InputMethodService {
    private RavenRockView kbView;
    private EditText bufferView;
    private LinearLayout rootLayout, topBar;
    private View divider;
    private ImageButton deployBtn;
    private TextView mirrorBtn;

    private boolean isLight = false;
    private int emptyEnterMode = 0;
    private boolean autoMirrorEnabled = true;
    private boolean defaultMirrorMode = false;
    private boolean mirrorEnterToBuffer = false;
    private boolean hideTopBar = false;
    private boolean isMirrorMode = false;
    private boolean isSyncingMirror = false;
    private boolean isPushingToHost = false;
    private long lastPushTime = 0;
    private boolean internalFocus = false;
    private String lastMirroredText = "";
    private String savedBufferText = "";
    private int savedBufferCursor = -1;
    private String stagedBaseText = null;

    @Override
    public View onCreateInputView() {
        float dp = getResources().getDisplayMetrics().density;
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding((int)(8 * dp), (int)(6 * dp), (int)(8 * dp), (int)(6 * dp));

        mirrorBtn = new TextView(this);
        mirrorBtn.setText("⇄");
        mirrorBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        mirrorBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mirrorBtn.setGravity(Gravity.CENTER);
        int mSize = (int)(36 * dp);
        mirrorBtn.setLayoutParams(new LinearLayout.LayoutParams(mSize, mSize));
        mirrorBtn.setOnClickListener(v -> toggleMirrorMode());
        topBar.addView(mirrorBtn);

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
        bufferView.setPadding((int)(4 * dp), (int)(4 * dp), (int)(6 * dp), (int)(4 * dp));
        bufferView.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            v.requestFocus();
            internalFocus = true;
            return false;
        });

        bufferView.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (isSyncingMirror) return;
                String current = s.toString();
                if (isMirrorMode) {
                    if (!current.equals(lastMirroredText)) {
                        pushBufferToHost(current);
                    }
                } else {
                    savedBufferText = current;
                }
            }
        });
        topBar.addView(bufferView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        deployBtn = new ImageButton(this);
        deployBtn.setBackgroundColor(Color.TRANSPARENT);
        int btnSize = (int)(40 * dp);
        deployBtn.setLayoutParams(new LinearLayout.LayoutParams(btnSize, btnSize));
        deployBtn.setOnClickListener(v -> handleTopEnter());
        topBar.addView(deployBtn);

        divider = new View(this);
        divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(1 * dp)));

        kbView = new RavenRockView(this);
        kbView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(228 * dp)));
        kbView.listener = new RavenRockView.Listener() {
            @Override public void onText(String t) {
                if (hideTopBar) {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText(t, 1);
                    return;
                }
                internalFocus = true;
                bufferView.requestFocus();
                int start = Math.max(bufferView.getSelectionStart(), 0);
                int end = Math.max(bufferView.getSelectionEnd(), 0);
                bufferView.getText().replace(Math.min(start, end), Math.max(start, end), t);
            }

            @Override public void onBackspace() {
                InputConnection ic = getCurrentInputConnection();
                if (isMirrorMode) {
                    if (ic != null) {
                        CharSequence sel = ic.getSelectedText(0);
                        if (sel != null && sel.length() > 0) {
                            ic.commitText("", 1);
                            enterMirrorModeWithSnapshot(readHostText());
                            return;
                        }
                    }
                    deleteInBuffer();
                    return;
                }
                int start = Math.max(bufferView.getSelectionStart(), 0);
                int end = Math.max(bufferView.getSelectionEnd(), 0);
                if (start != end) {
                    bufferView.getText().delete(Math.min(start, end), Math.max(start, end));
                    return;
                }
                if (ic != null) {
                    CharSequence sel = ic.getSelectedText(0);
                    if (sel != null && sel.length() > 0) {
                        ic.commitText("", 1);
                        internalFocus = false;
                        return;
                    }
                }
                if (internalFocus && bufferView.length() > 0) {
                    deleteInBuffer();
                } else if (ic != null) {
                    ic.deleteSurroundingText(1, 0);
                } else if (bufferView.length() > 0) {
                    deleteInBuffer();
                }
            }

            @Override public void onEnter() {
                if (isMirrorMode) {
                    if (emptyEnterMode == 2) {
                        onText("\n");
                    } else {
                        syncMirrorCursorToHost();
                        sendDefaultEditorAction(true);
                    }
                    return;
                }
                if (internalFocus) {
                    onText("\n");
                } else if (emptyEnterMode == 2) {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) ic.commitText("\n", 1);
                } else {
                    sendDefaultEditorAction(true);
                }
            }
        };

        rootLayout.addView(topBar);
        rootLayout.addView(divider);
        rootLayout.addView(kbView);
        restoreSavedBuffer();
        applyTheme();
        return rootLayout;
    }

    private void deleteInBuffer() {
        int start = Math.max(bufferView.getSelectionStart(), 0);
        int end = Math.max(bufferView.getSelectionEnd(), 0);
        if (start != end) {
            bufferView.getText().delete(Math.min(start, end), Math.max(start, end));
        } else if (start > 0) {
            bufferView.getText().delete(start - 1, start);
        }
    }
    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        loadPrefs();
        internalFocus = false;
        if (hideTopBar) { isMirrorMode = false; } else if (defaultMirrorMode && savedBufferText.length() == 0) {
            enterMirrorModeWithSnapshot(readHostText());
        } else if (isMirrorMode) {
            isMirrorMode = false;
            restoreSavedBuffer();
        } else if (bufferView != null && bufferView.length() == 0 && savedBufferText.length() > 0) {
            restoreSavedBuffer();
        }
        applyTheme();
        if (bufferView != null) {
            bufferView.requestFocus();
            if (!hideTopBar && autoMirrorEnabled && savedBufferText.length() == 0 && info != null) {
                final boolean isUrl = (info.inputType & InputType.TYPE_MASK_VARIATION) == InputType.TYPE_TEXT_VARIATION_URI;
                bufferView.postDelayed(() -> {
                    if (!isMirrorMode && savedBufferText.length() == 0 && bufferView.length() == 0) {
                        HostSnapshot snap = readHostText();
                        if ((snap.text != null && snap.text.length() > 0) || isUrl) {
                            enterMirrorModeWithSnapshot(snap);
                            applyTheme();
                        }
                    }
                }, 150);
            }
        }
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd, int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (!isMirrorMode) {
            internalFocus = false;
            return;
        }
        if (isPushingToHost || System.currentTimeMillis() - lastPushTime < 150) return;
        if (bufferView == null || newSelStart < 0) return;
        HostSnapshot snap = readHostText();
        String hostTxt = snap.text != null ? snap.text : "";
        String bufTxt = bufferView.getText().toString();
        isSyncingMirror = true;
        try {
            if (!hostTxt.equals(bufTxt)) {
                lastMirroredText = hostTxt;
                bufferView.setText(hostTxt);
            }
            int maxLen = bufferView.length();
            int s = Math.max(0, Math.min(newSelStart, maxLen));
            int e = Math.max(0, Math.min(newSelEnd >= 0 ? newSelEnd : s, maxLen));
            bufferView.setSelection(s, e);
        } finally {
            isSyncingMirror = false;
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        if (isMirrorMode) {
            syncMirrorCursorToHost();
            isMirrorMode = false;
            restoreSavedBuffer();
        }
        internalFocus = false;
        super.onFinishInputView(finishingInput);
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override
    public void onComputeInsets(Insets outInsets) {
        super.onComputeInsets(outInsets);
        int h = getWindow().getWindow().getDecorView().getHeight();
        outInsets.contentTopInsets = h;
        outInsets.visibleTopInsets = h;
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_FRAME;
    }

    private void restoreSavedBuffer() {
        isSyncingMirror = true;
        try {
            if (bufferView != null) {
                bufferView.setText(savedBufferText);
                int pos = (savedBufferCursor >= 0 && savedBufferCursor <= savedBufferText.length())
                        ? savedBufferCursor : savedBufferText.length();
                bufferView.setSelection(pos);
            }
        } finally { isSyncingMirror = false; }
    }

    private void loadPrefs() {
        SharedPreferences p = getSharedPreferences("ravenrock_prefs", 0);
        isLight = p.getBoolean("light_theme", false);
        emptyEnterMode = p.getInt("empty_enter_mode", 0);
        autoMirrorEnabled = p.getBoolean("auto_mirror", true);
        defaultMirrorMode = p.getBoolean("default_mirror_mode", false);
        mirrorEnterToBuffer = getSharedPreferences("ravenrock_prefs", 4).getBoolean("mirror_enter_to_buffer", false);
        hideTopBar = getSharedPreferences("ravenrock_prefs", 4).getBoolean("hide_top_bar", false);
    }

    private void applyTheme() {
        loadPrefs();
        if (kbView != null) { kbView.isLight = isLight; kbView.invalidate(); }
        int barBg = isLight ? 0xFFFFFFFF : 0xFF000000;
        int fg = isLight ? 0xFF111113 : 0xFFF2F2F5;
        int hint = isLight ? 0xFF8E8E93 : 0xFF636366;
        int accent = 0xFFFF8C00;
        if (topBar != null) { topBar.setVisibility(hideTopBar ? View.GONE : View.VISIBLE); topBar.setBackgroundColor(barBg); }
        if (mirrorBtn != null) mirrorBtn.setTextColor(isMirrorMode ? accent : hint);
        if (bufferView != null) {
            bufferView.setTextColor(fg);
            bufferView.setHintTextColor(isMirrorMode ? accent : hint);
            bufferView.setHint(isMirrorMode ? "Зеркало поля..." : "Ввод текста...");
            bufferView.setHighlightColor(0x55FF8C00);
        }
        if (divider != null) divider.setVisibility(hideTopBar ? View.GONE : View.VISIBLE);
        if (divider != null) divider.setBackgroundColor(isMirrorMode ? accent : (isLight ? 0xFFE5E5EA : 0xFF1C1C1E));
        if (deployBtn != null) deployBtn.setImageBitmap(createArrowBitmap(isMirrorMode ? accent : fg));
    }
    private Bitmap createArrowBitmap(int color) {
        int s = (int)(28 * getResources().getDisplayMetrics().density);
        Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color); p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s * 0.08f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        c.drawLine(s * 0.5f, s * 0.8f, s * 0.5f, s * 0.22f, p);
        c.drawLine(s * 0.5f, s * 0.22f, s * 0.26f, s * 0.46f, p);
        c.drawLine(s * 0.5f, s * 0.22f, s * 0.74f, s * 0.46f, p);
        return bmp;
    }

    private void syncMirrorCursorToHost() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || bufferView == null) return;
        int pos = Math.max(0, Math.min(bufferView.getSelectionEnd(), bufferView.length()));
        ic.finishComposingText();
        ic.setSelection(pos, pos);
    }

    private void handleTopEnter() {
        InputConnection ic = getCurrentInputConnection();
        if (isMirrorMode) {
            syncMirrorCursorToHost();
            if (getSharedPreferences("ravenrock_prefs", 4).getBoolean("mirror_enter_to_buffer", false)) {
                savedBufferText = bufferView.getText().toString();
                savedBufferCursor = Math.max(0, Math.min(bufferView.getSelectionEnd(), savedBufferText.length()));
                stagedBaseText = savedBufferText;
                isMirrorMode = false;
                restoreSavedBuffer();
                internalFocus = true;
                applyTheme();
                return;
            }
            sendDefaultEditorAction(true);
            isMirrorMode = false;
            savedBufferCursor = -1;
            stagedBaseText = null;
            restoreSavedBuffer();
            applyTheme();
            return;
        }
        String txt = bufferView.getText().toString();
        if (txt.length() > 0 && ic != null) {
            if (stagedBaseText != null) {
                int targetCursor = Math.max(0, Math.min(bufferView.getSelectionEnd(), txt.length()));
                lastMirroredText = stagedBaseText;
                pushBufferToHost(txt);
                ic.finishComposingText();
                ic.setSelection(targetCursor, targetCursor);
                stagedBaseText = null;
            } else {
                ic.commitText(txt, 1);
            }
            savedBufferText = "";
            savedBufferCursor = -1;
            internalFocus = false;
            restoreSavedBuffer();
        } else if (emptyEnterMode == 1 && ic != null) {
            ic.commitText("\n", 1);
        }
    }

    private static class HostSnapshot {
        final String text; final int cursor;
        HostSnapshot(String text, int cursor) { this.text = text; this.cursor = cursor; }
    }

    private HostSnapshot readHostText() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return new HostSnapshot("", 0);
        ExtractedTextRequest req = new ExtractedTextRequest();
        req.hintMaxChars = 100000; req.hintMaxLines = 1000;
        ExtractedText et = ic.getExtractedText(req, 0);
        if (et != null && et.text != null && et.text.length() > 0) {
            String full = et.text.toString();
            return new HostSnapshot(full, Math.max(0, Math.min(et.selectionEnd, full.length())));
        }
        CharSequence b = ic.getTextBeforeCursor(4000, 0);
        CharSequence s = ic.getSelectedText(0);
        CharSequence a = ic.getTextAfterCursor(4000, 0);
        String bs = b != null ? b.toString() : "";
        String ss = s != null ? s.toString() : "";
        String as = a != null ? a.toString() : "";
        return new HostSnapshot(bs + ss + as, bs.length() + ss.length());
    }

    private void toggleMirrorMode() {
        if (isMirrorMode) {
            syncMirrorCursorToHost();
            isMirrorMode = false;
            restoreSavedBuffer();
        } else {
            enterMirrorModeWithSnapshot(readHostText());
        }
        applyTheme();
    }

    private void enterMirrorModeWithSnapshot(HostSnapshot snap) {
        isMirrorMode = true; isSyncingMirror = true;
        try {
            String txt = snap.text != null ? snap.text : "";
            lastMirroredText = txt;
            bufferView.setText(txt);
            bufferView.setSelection(Math.max(0, Math.min(snap.cursor, txt.length())));
        } finally { isSyncingMirror = false; }
    }

    private void pushBufferToHost(String newText) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String oldText = lastMirroredText != null ? lastMirroredText : "";
        lastMirroredText = newText;
        int oldLen = oldText.length(), newLen = newText.length();
        int prefix = 0;
        while (prefix < oldLen && prefix < newLen && oldText.charAt(prefix) == newText.charAt(prefix)) prefix++;
        int suffix = 0;
        while (suffix < (oldLen - prefix) && suffix < (newLen - prefix)
                && oldText.charAt(oldLen - 1 - suffix) == newText.charAt(newLen - 1 - suffix)) suffix++;
        String delta = newText.substring(prefix, newLen - suffix);
        isPushingToHost = true;
        lastPushTime = System.currentTimeMillis();
        ic.beginBatchEdit();
        try {
            if (ic.setSelection(prefix, oldLen - suffix)) {
                ic.commitText(delta, 1);
            } else {
                ExtractedTextRequest req = new ExtractedTextRequest();
                req.hintMaxChars = 100000;
                ExtractedText et = ic.getExtractedText(req, 0);
                if (et != null && et.text != null) {
                    ic.setSelection(0, et.text.length());
                    ic.commitText(newText, 1);
                }
            }
        } finally {
            ic.endBatchEdit();
            isPushingToHost = false;
            lastPushTime = System.currentTimeMillis();
        }
    }
}
