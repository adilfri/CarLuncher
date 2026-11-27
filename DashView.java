package com.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Tableau de bord dessiné en code, base 1024x600, mis à l'échelle de l'écran. */
public class DashView extends View {

    // Texte de l'emblème central (remplace-le par ce que tu veux)
    static final String EMBLEM_TEXT = "MA VOITURE";

    private static final float R = 180f, CY = 285f, LX = 240f, RX = 784f;
    private static final int[] BAR_IDS = {
            MainActivity.A_APPS, MainActivity.A_NAV, MainActivity.A_RADIO,
            MainActivity.A_MUSIC, MainActivity.A_SETTINGS};
    private static final String[] BAR_LABELS = {
            "Apps", "Navigation", "Radio", "Musique", "R\u00e9glages"};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final DashPathEffect dashed = new DashPathEffect(new float[]{26f, 18f}, 0f);
    private final Shader bg, dialL, dialR, sweep;

    private float speed = 0f, shown = 0f;
    private long lastFix = 0;
    private int pressed = -1;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            invalidate();
            postDelayed(this, 5000);
        }
    };

    public DashView(Context ctx) {
        super(ctx);
        bg = new LinearGradient(0, 0, 0, 600, 0xFF070B16, 0xFF16213D, Shader.TileMode.CLAMP);
        dialL = new RadialGradient(LX, CY, R, new int[]{0xFF22365F, 0xFF0A1022}, null, Shader.TileMode.CLAMP);
        dialR = new RadialGradient(RX, CY, R, new int[]{0xFF27334F, 0xFF0A1022}, null, Shader.TileMode.CLAMP);
        sweep = new SweepGradient(LX, CY, new int[]{0xFF00D8FF, 0xFFFF2DAA, 0xFF00D8FF}, null);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postDelayed(tick, 5000);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    public void setSpeed(float kmh) {
        speed = kmh;
        lastFix = System.currentTimeMillis();
        postInvalidateOnAnimation();
    }

    // ---------- helpers de dessin ----------
    private void fill(int color) {
        p.setShader(null);
        p.setPathEffect(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private void stroke(int color, float w) {
        p.setShader(null);
        p.setPathEffect(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(w);
        p.setColor(color);
    }

    private void text(Canvas c, String s, float x, float y, float size, int color,
                      Paint.Align align, boolean bold) {
        t.setTextAlign(align);
        t.setTextSize(size);
        t.setColor(color);
        t.setFakeBoldText(bold);
        c.drawText(s, x, y + size * 0.35f, t);
    }

    // ---------- dessin ----------
    @Override
    protected void onDraw(Canvas c) {
        c.save();
        c.scale(getWidth() / 1024f, getHeight() / 600f);

        p.setStyle(Paint.Style.FILL);
        p.setShader(bg);
        c.drawRect(0, 0, 1024, 600, p);

        drawTop(c);
        drawMusic(c);
        drawGauge(c);
        drawCenter(c);
        drawBar(c);
        c.restore();

        float d = speed - shown;
        if (Math.abs(d) > 0.3f) {
            shown += d * 0.15f;
            postInvalidateOnAnimation();
        } else {
            shown = speed;
        }
    }

    private void drawTop(Canvas c) {
        boolean fix = lastFix > 0 && System.currentTimeMillis() - lastFix < 5000;
        text(c, "GPS", 30, 50, 24, fix ? 0xFF4CD964 : 0xFF6B7A99, Paint.Align.LEFT, true);
        text(c, clock.format(new Date()), 994, 50, 34, 0xFFDDE8FF, Paint.Align.RIGHT, false);
    }

    private void drawMusic(Canvas c) {
        fill(0);
        p.setShader(dialL);
        c.drawCircle(LX, CY, R, p);
        stroke(0xFFC5D2EE, 8);
        c.drawCircle(LX, CY, R, p);

        // graduations
        stroke(0xFF4FA3FF, 3);
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(i * 6);
            float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
            c.drawLine(LX + (R - 26) * cs, CY + (R - 26) * sn,
                    LX + (R - 12) * cs, CY + (R - 12) * sn, p);
        }

        // disque central
        fill(0xFF0A1226);
        c.drawCircle(LX, CY, 75, p);
        stroke(0, 6);
        p.setShader(sweep);
        c.drawCircle(LX, CY, 75, p);

        text(c, "Musique", LX, CY - 112, 26, 0xFFFFFFFF, Paint.Align.CENTER, false);

        // note de musique
        fill(0xFFDDE8FF);
        rf.set(LX - 28, CY + 4, LX, CY + 24);
        c.drawOval(rf, p);
        stroke(0xFFDDE8FF, 5);
        c.drawLine(LX - 2, CY + 14, LX - 2, CY - 34, p);
        path.reset();
        path.moveTo(LX - 2, CY - 34);
        path.quadTo(LX + 6, CY - 22, LX + 20, CY - 16);
        c.drawPath(path, p);

        // boutons précédent / lecture / suivant
        drawPrev(c, 145, 380);
        drawPlay(c, 240, 415);
        drawNext(c, 335, 380);
    }

    private int col(int id) {
        return pressed == id ? 0xFF00D8FF : 0xFFFFFFFF;
    }

    private void drawPrev(Canvas c, float x, float y) {
        fill(col(MainActivity.A_PREV));
        c.drawRect(x - 20, y - 16, x - 14, y + 16, p);
        path.reset();
        path.moveTo(x + 18, y - 18);
        path.lineTo(x - 10, y);
        path.lineTo(x + 18, y + 18);
        path.close();
        c.drawPath(path, p);
    }

    private void drawNext(Canvas c, float x, float y) {
        fill(col(MainActivity.A_NEXT));
        c.drawRect(x + 14, y - 16, x + 20, y + 16, p);
        path.reset();
        path.moveTo(x - 18, y - 18);
        path.lineTo(x + 10, y);
        path.lineTo(x - 18, y + 18);
        path.close();
        c.drawPath(path, p);
    }

    private void drawPlay(Canvas c, float x, float y) {
        fill(col(MainActivity.A_PLAY));
        path.reset();
        path.moveTo(x - 14, y - 22);
        path.lineTo(x - 14, y + 22);
        path.lineTo(x + 24, y);
        path.close();
        c.drawPath(path, p);
    }

    private void drawGauge(Canvas c) {
        fill(0);
        p.setShader(dialR);
        c.drawCircle(RX, CY, R, p);
        stroke(0xFFC5D2EE, 8);
        c.drawCircle(RX, CY, R, p);

        // graduations de 0 à 240 km/h sur 270 degrés
        for (int v = 0; v <= 240; v += 10) {
            boolean major = v % 20 == 0;
            double a = Math.toRadians(135 + 270.0 * v / 240.0);
            float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
            float in = R - (major ? 32 : 20), out = R - 10;
            stroke(0xFFC9D6F0, major ? 4 : 2);
            c.drawLine(RX + in * cs, CY + in * sn, RX + out * cs, CY + out * sn, p);
            if (major) {
                float lr = R - 56;
                text(c, String.valueOf(v), RX + lr * cs, CY + lr * sn, 20,
                        0xFFE6EEFF, Paint.Align.CENTER, false);
            }
        }

        // disque intérieur
        fill(0xFF0A1226);
        c.drawCircle(RX, CY, 62, p);
        text(c, "km/h", RX, CY + 42, 18, 0xFF8FA0C4, Paint.Align.CENTER, false);

        // aiguille
        float ang = 135f + 270f * Math.min(Math.max(shown, 0f), 240f) / 240f;
        double a = Math.toRadians(ang);
        stroke(0xFFFF3B30, 8);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(RX, CY,
                (float) (RX + (R - 62) * Math.cos(a)),
                (float) (CY + (R - 62) * Math.sin(a)), p);
        fill(0xFFB8C2D8);
        c.drawCircle(RX, CY, 18, p);

        // vitesse numérique
        fill(0xFF0C1322);
        rf.set(RX - 62, CY + 98, RX + 62, CY + 148);
        c.drawRoundRect(rf, 12, 12, p);
        stroke(0xFF3A5A94, 2);
        c.drawRoundRect(rf, 12, 12, p);
        text(c, String.valueOf(Math.round(speed)), RX, CY + 123, 40,
                0xFFFFFFFF, Paint.Align.CENTER, true);
    }

    private void drawCenter(Canvas c) {
        // emblème
        fill(0xFF0F1830);
        c.drawCircle(512, 110, 58, p);
        stroke(0xFFC5D2EE, 5);
        c.drawCircle(512, 110, 58, p);
        text(c, EMBLEM_TEXT, 512, 110, 18, 0xFFFFFFFF, Paint.Align.CENTER, true);

        // lignes de voie
        stroke(0xFF2F8CFF, 6);
        p.setPathEffect(dashed);
        c.drawLine(440, 520, 482, 330, p);
        c.drawLine(584, 520, 542, 330, p);

        // voiture vue de dessus
        fill(0xFFD9E0EE);
        rf.set(482, 385, 542, 495);
        c.drawRoundRect(rf, 22, 22, p);
        fill(0xFF2B3A5A);
        rf.set(490, 402, 534, 428);
        c.drawRoundRect(rf, 8, 8, p);
        rf.set(492, 458, 532, 478);
        c.drawRoundRect(rf, 8, 8, p);
    }

    private void drawBar(Canvas c) {
        fill(0xFF0C1324);
        c.drawRect(0, 525, 1024, 600, p);
        stroke(0xFF2A3B63, 2);
        c.drawLine(0, 525, 1024, 525, p);

        for (int i = 0; i < 5; i++) {
            float cx = 1024f * (i + 0.5f) / 5f;
            fill(pressed == BAR_IDS[i] ? 0xFF2F5FA8 : 0xFF17233F);
            rf.set(cx - 88, 533, cx + 88, 588);
            c.drawRoundRect(rf, 16, 16, p);
            stroke(0xFF3A5A94, 2);
            c.drawRoundRect(rf, 16, 16, p);
            text(c, BAR_LABELS[i], cx, 560, 26, 0xFFFFFFFF, Paint.Align.CENTER, false);
        }
    }

    // ---------- toucher ----------
    private static float dist(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2, dy = y1 - y2;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private int hit(float x, float y) {
        if (dist(x, y, 145, 380) < 50) return MainActivity.A_PREV;
        if (dist(x, y, 240, 415) < 50) return MainActivity.A_PLAY;
        if (dist(x, y, 335, 380) < 50) return MainActivity.A_NEXT;
        if (y >= 525) {
            int i = (int) (x / (1024f / 5f));
            if (i >= 0 && i < 5) return BAR_IDS[i];
        }
        return -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float vx = e.getX() * 1024f / getWidth();
        float vy = e.getY() * 600f / getHeight();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                pressed = hit(vx, vy);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP: {
                int h = hit(vx, vy);
                int was = pressed;
                pressed = -1;
                invalidate();
                if (was != -1 && was == h) {
                    ((MainActivity) getContext()).onDashAction(h);
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                pressed = -1;
                invalidate();
                return true;
            }
        }
        return true;
    }
}
