package com.ravenrock.keyboard;

import android.content.SharedPreferences;
import android.inputmethodservice.InputMethodService;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

public class RavenRockService extends InputMethodService {

    private RavenRockView keyboardView;

    @Override
    public View onCreateInputView() {
        keyboardView = new RavenRockView(this);
        float density = getResources().getDisplayMetrics().density;
        int heightPx = (int) (224 * density);
        keyboardView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, heightPx));

        keyboardView.listener = new RavenRockView.Listener() {
            @Override
            public void onText(String t) {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(t, 1);
            }

            @Override
            public void onBackspaceFirst() {
                InputConnection ic = getCurrentInputConnection();
                if (ic == null) return;
                CharSequence sel = ic.getSelectedText(0);
                if (!TextUtils.isEmpty(sel)) {
                    ic.commitText("", 1);
                } else {
                    ic.deleteSurroundingText(1, 0);
                }
            }

            @Override
            public void onBackspace() {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.deleteSurroundingText(1, 0);
            }

            @Override
            public void onEnter() {
                InputConnection ic = getCurrentInputConnection();
                if (ic == null) return;

                EditorInfo info = getCurrentInputEditorInfo();
                if (info != null) {
                    int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
                    boolean noEnterAction = (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
                    if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                        ic.performEditorAction(action);
                        return;
                    }
                }
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
            }
        };

        syncTheme();
        return keyboardView;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        syncTheme();
    }

    private void syncTheme() {
        if (keyboardView != null) {
            SharedPreferences prefs = getSharedPreferences("ravenrock_prefs", MODE_PRIVATE);
            boolean isDark = prefs.getBoolean("dark_theme", true);
            keyboardView.isLight = !isDark;
            keyboardView.invalidate();
        }
    }
}
