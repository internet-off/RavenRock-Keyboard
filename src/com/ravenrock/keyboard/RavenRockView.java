package com.ravenrock.keyboard;

import android.content.Context;
import android.graphics.*;
import android.view.*;

public class RavenRockView extends View {
    public interface Listener {
        void onText(String t);
        void onBackspace();
        void onBackspaceFirst();
        void onEnter();
    }

    public Listener listener;
    public boolean isLight = false, isShift = false, capsLock = false;
    public String lang = "ru";
    public int layer = 0;

    private float downX, spaceStartX;
    private String pressedKey = null;
    private long pressTime = 0, lastShiftTime = 0;
    private Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint iconP = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final String[][] RU = {
        {"й","ц","у","к","е","н","г","ш","щ","з","х"},
        {"ф","ы","в","а","п","р","о","л","д","ж","э"},
        {"SHIFT","я","ч","с","м","и","т","ь","б","ю","BKSP"},
        {"!#1",",","GLOBE","SPACE",".","ENTER"}
    };

    private static final String[][] EN = {
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"SHIFT","z","x","c","v","b","n","m","BKSP"},
        {"!#1",",","GLOBE","SPACE",".","ENTER"}
    };

    private static final String[][] SYM1 = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"/","*","„","\\",":","!",";","(",")","_"},
        {"1/2","—","-","\"","«","»","?","“","BKSP"},
        {"АБВ",",","GLOBE","SPACE",".","ENTER"}
    };

    private static final String[][] SYM2 = {
        {"=","-","+","[","{","&","}","]","#","$"},
        {"<","→","@","|","%",">","`","´","©","°"},
        {"2/2","^","~","§","'","•","×","÷","BKSP"},
        {"АБВ",",","GLOBE","SPACE",".","ENTER"}
    };

    public RavenRockView(Context c) {
        super(c);
        textP.setTextAlign(Paint.Align.CENTER);
        textP.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        iconP.setStyle(Paint.Style.STROKE);
        iconP.setStrokeCap(Paint.Cap.ROUND);
        iconP.setStrokeJoin(Paint.Join.ROUND);
    }

    private String[][] getGrid() {
        if (layer == 1) return SYM1;
        if (layer == 2) return SYM2;
        return lang.equals("en") ? EN : RU;
    }

    private RectF getKeyRect(int r, int c, String[][] g) {
        float w = getWidth(), h = getHeight(), rowH = h / 4f;
        float top = r * rowH, bot = top + rowH;
        if (r == 3) {
            float[] ratios = {0.14f, 0.09f, 0.11f, 0.43f, 0.09f, 0.14f};
            float x = 0;
            for (int i = 0; i < c; i++) x += ratios[i] * w;
            return new RectF(x, top, x + ratios[c] * w, bot);
        }
        int cols = g[r].length;
        if (r == 2) {
            float sideW = w * 0.135f;
            if (c == 0) return new RectF(0, top, sideW, bot);
            if (c == cols - 1) return new RectF(w - sideW, top, w, bot);
            float midW = (w - 2f * sideW) / (cols - 2);
            float x = sideW + (c - 1) * midW;
            return new RectF(x, top, x + midW, bot);
        }
        if (r == 1 && cols == 9) {
            float kw = w / 10f, off = kw * 0.5f;
            return new RectF(off + c * kw, top, off + (c + 1) * kw, bot);
        }
        float kw = w / cols;
        return new RectF(c * kw, top, (c + 1) * kw, bot);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = (int) (224 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(isLight ? 0xFFF2F3F5 : 0xFF000000);
        int fg = isLight ? 0xFF111113 : 0xFFF2F2F5;
        textP.setColor(fg);
        iconP.setColor(fg);
        iconP.setStrokeWidth(getResources().getDisplayMetrics().density * 1.35f);

        String[][] g = getGrid();
        long elapsed = System.currentTimeMillis() - pressTime;
        boolean anim = pressedKey != null && elapsed < 180;

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < g[r].length; c++) {
                String k = g[r][c];
                RectF rect = getKeyRect(r, c, g);
                float cx = rect.centerX(), cy = rect.centerY();
                String id = r + "_" + c;
                float scale = 1f;
                if (id.equals(pressedKey)) {
                    scale = elapsed < 80 ? 1.38f : 1.38f - 0.38f * Math.min(1f, (elapsed - 80) / 100f);
                }
                canvas.save();
                canvas.scale(scale, scale, cx, cy);
                drawKeyContent(canvas, k, cx, cy, rect.height());
                canvas.restore();
            }
        }
        if (anim) postInvalidateDelayed(16);
    }

    private void drawKeyContent(Canvas canvas, String k, float cx, float cy, float rh) {
        float u = rh * 0.16f;
        if (k.equals("SHIFT")) {
            Path p = new Path();
            p.moveTo(cx, cy - u); p.lineTo(cx - u, cy); p.lineTo(cx - u * 0.45f, cy);
            p.lineTo(cx - u * 0.45f, cy + u); p.lineTo(cx + u * 0.45f, cy + u);
            p.lineTo(cx + u * 0.45f, cy); p.lineTo(cx + u, cy); p.close();
            iconP.setStyle(capsLock ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
            canvas.drawPath(p, iconP);
            iconP.setStyle(Paint.Style.STROKE);
        } else if (k.equals("BKSP")) {
            Path p = new Path();
            p.moveTo(cx - u * 1.1f, cy); p.lineTo(cx - u * 0.4f, cy - u * 0.7f);
            p.lineTo(cx + u * 1.0f, cy - u * 0.7f); p.lineTo(cx + u * 1.0f, cy + u * 0.7f);
            p.lineTo(cx - u * 0.4f, cy + u * 0.7f); p.close();
            canvas.drawPath(p, iconP);
            canvas.drawLine(cx - u * 0.05f, cy - u * 0.3f, cx + u * 0.55f, cy + u * 0.3f, iconP);
            canvas.drawLine(cx + u * 0.55f, cy - u * 0.3f, cx - u * 0.05f, cy + u * 0.3f, iconP);
        } else if (k.equals("GLOBE")) {
            float r = u * 0.88f;
            canvas.drawCircle(cx, cy, r, iconP);
            canvas.drawOval(new RectF(cx - r * 0.44f, cy - r, cx + r * 0.44f, cy + r), iconP);
            canvas.drawLine(cx - r, cy, cx + r, cy, iconP);
            canvas.drawLine(cx - r * 0.85f, cy - r * 0.45f, cx + r * 0.85f, cy - r * 0.45f, iconP);
            canvas.drawLine(cx - r * 0.85f, cy + r * 0.45f, cx + r * 0.85f, cy + r * 0.45f, iconP);
        } else if (k.equals("ENTER")) {
            Path p = new Path();
            p.moveTo(cx + u * 0.8f, cy - u * 0.5f); p.lineTo(cx + u * 0.8f, cy + u * 0.2f);
            p.lineTo(cx - u * 0.7f, cy + u * 0.2f);
            canvas.drawPath(p, iconP);
            canvas.drawLine(cx - u * 0.7f, cy + u * 0.2f, cx - u * 0.3f, cy - u * 0.2f, iconP);
            canvas.drawLine(cx - u * 0.7f, cy + u * 0.2f, cx - u * 0.3f, cy + u * 0.6f, iconP);
        } else {
            String label = k.equals("SPACE") ? (lang.equals("ru") ? "Русский" : "English") : k;
            if (k.equals("АБВ") && lang.equals("en")) label = "ABC";
            if (layer == 0 && k.length() == 1 && !k.equals(",") && !k.equals(".") && (isShift || capsLock)) {
                label = label.toUpperCase();
            }
            textP.setTextSize(k.equals("SPACE") ? rh * 0.22f : (k.length() > 1 ? rh * 0.25f : rh * 0.34f));
            Paint.FontMetrics fm = textP.getFontMetrics();
            canvas.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2f, textP);
        }
    }

    private Runnable repeatBksp = new Runnable() {
        @Override public void run() {
            if ("BKSP".equals(activeKey) && listener != null) {
                listener.onBackspace();
                postDelayed(this, 65);
            }
        }
    };
    private String activeKey = null;

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility != VISIBLE) {
            removeCallbacks(repeatBksp);
            activeKey = null;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        float x = e.getX(), y = e.getY();
        String[][] g = getGrid();

        if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_POINTER_DOWN) {
            if (act == MotionEvent.ACTION_POINTER_DOWN && activeKey != null) {
                removeCallbacks(repeatBksp);
                handleKey(activeKey);
                activeKey = null;
            }
            int idx = e.getActionIndex();
            x = e.getX(idx);
            y = e.getY(idx);
            downX = x;
            for (int r = 0; r < 4; r++) {
                for (int c = 0; c < g[r].length; c++) {
                    if (getKeyRect(r, c, g).contains(x, y)) {
                        pressedKey = r + "_" + c;
                        activeKey = g[r][c];
                        pressTime = System.currentTimeMillis();
                        if ("SPACE".equals(activeKey)) spaceStartX = x;
                        if ("BKSP".equals(activeKey)) {
                            if (listener != null) listener.onBackspaceFirst();
                            postDelayed(repeatBksp, 350);
                        }
                        invalidate();
                        return true;
                    }
                }
            }
        } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(repeatBksp);
            String k = activeKey;
            activeKey = null;
            invalidate();
            if (k == null || act == MotionEvent.ACTION_CANCEL) return true;

            if ("SPACE".equals(k) && Math.abs(x - spaceStartX) > getWidth() * 0.14f) {
                lang = lang.equals("ru") ? "en" : "ru";
                invalidate();
                return true;
            }
            handleKey(k);
        }
        return true;
    }

    private void handleKey(String k) {
        if (k.equals("BKSP")) return;
        if (k.equals("SHIFT")) {
            long now = System.currentTimeMillis();
            if (now - lastShiftTime < 300) {
                capsLock = !capsLock; isShift = capsLock;
            } else if (capsLock) {
                capsLock = false; isShift = false;
            } else {
                isShift = !isShift;
            }
            lastShiftTime = now;
        } else if (k.equals("!#1")) {
            layer = 1;
        } else if (k.equals("1/2")) {
            layer = 2;
        } else if (k.equals("2/2")) {
            layer = 1;
        } else if (k.equals("АБВ")) {
            layer = 0;
        } else if (k.equals("GLOBE")) {
            lang = lang.equals("ru") ? "en" : "ru";
            layer = 0;
        } else if (k.equals("SPACE")) {
            if (listener != null) listener.onText(" ");
        } else if (k.equals("ENTER")) {
            if (listener != null) listener.onEnter();
        } else {
            String out = (layer == 0 && k.length() == 1 && !k.equals(",") && !k.equals(".") && (isShift || capsLock))
                    ? k.toUpperCase() : k;
            if (listener != null) listener.onText(out);
            if (isShift && !capsLock) isShift = false;
        }
        invalidate();
    }
}
