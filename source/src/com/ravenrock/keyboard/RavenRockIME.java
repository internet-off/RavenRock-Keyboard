package com.ravenrock.keyboard;

import android.content.SharedPreferences;
import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;

public class RavenRockIME extends InputMethodService {
    private RavenRockView kbView;
    private boolean isLight = false;
    private boolean enterNewline = false;

    @Override
    public View onCreateInputView() {
        float dp = getResources().getDisplayMetrics().density;
        kbView = new RavenRockView(this);
        kbView.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, (int)(228 * dp)
        ));
        kbView.listener = new RavenRockView.Listener() {
            @Override public void onText(String t) {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(t, 1);
            }

            @Override public void onBackspace() {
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

            @Override public void onEnter() {
                InputConnection ic = getCurrentInputConnection();
                if (enterNewline && ic != null) {
                    ic.commitText("\n", 1);
                } else {
                    sendDefaultEditorAction(true);
                }
            }
        };
        applyTheme();
        return kbView;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        applyTheme();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    private void applyTheme() {
        SharedPreferences p = getSharedPreferences("ravenrock_prefs", 0);
        isLight = p.getBoolean("light_theme", false);
        enterNewline = p.getBoolean("direct_enter_newline", false);
        if (kbView != null) {
            kbView.isLight = isLight;
            kbView.invalidate();
        }
    }
}
