package com.mvklabs.spiderbot;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * D-Pad merkezinde 4 bacakli orumcek robotun canli yuruyus/donus/dans/el sallama
 * hareketini ustten gosteren animasyonlu mini robot gorunumu.
 */
public class SpiderMiniView extends View {

    private int accentColor = Color.parseColor("#22D3EE");
    private int bodyColor = Color.parseColor("#0B1628");
    private String mode = "IDLE";
    private long modeUntilMs = 0L;
    private float phase = 0f;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint legPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint jointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (System.currentTimeMillis() < modeUntilMs) {
                phase += 0.34f;
                invalidate();
                postDelayed(this, 36);
            } else if (!"IDLE".equals(mode)) {
                mode = "IDLE";
                phase = 0f;
                invalidate();
            }
        }
    };

    public SpiderMiniView(Context ctx) {
        super(ctx);
        bgPaint.setColor(bodyColor);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(3f);
        legPaint.setStyle(Paint.Style.STROKE);
        legPaint.setStrokeCap(Paint.Cap.ROUND);
        bodyPaint.setColor(Color.parseColor("#111827"));
        applyTheme(accentColor);
    }

    public void applyTheme(int color) {
        this.accentColor = color;
        rimPaint.setColor(Color.argb(170, Color.red(color), Color.green(color), Color.blue(color)));
        legPaint.setColor(color);
        jointPaint.setColor(Color.parseColor("#F8FAFC"));
        eyePaint.setColor(color);
        invalidate();
    }

    public void triggerAction(String actionMode, long durationMs) {
        this.mode = actionMode == null ? "IDLE" : actionMode;
        this.modeUntilMs = System.currentTimeMillis() + durationMs;
        removeCallbacks(tick);
        post(tick);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float unit = Math.min(w, h) * 0.38f;

        rect.set(3f, 3f, w - 3f, h - 3f);
        canvas.drawRoundRect(rect, 24f, 24f, bgPaint);
        canvas.drawRoundRect(rect, 24f, 24f, rimPaint);

        float bodyShiftX = 0f;
        float bodyShiftY = 0f;
        if ("DANCE".equals(mode)) {
            bodyShiftX = (float) Math.sin(phase * 1.4f) * unit * 0.22f;
            bodyShiftY = (float) Math.cos(phase * 2.1f) * unit * 0.14f;
        } else if ("F".equals(mode)) {
            bodyShiftY = -(float) Math.abs(Math.sin(phase)) * unit * 0.10f;
        } else if ("B".equals(mode)) {
            bodyShiftY = (float) Math.abs(Math.sin(phase)) * unit * 0.10f;
        }

        float bcx = cx + bodyShiftX;
        float bcy = cy + bodyShiftY;

        legPaint.setStrokeWidth(Math.max(4f, unit * 0.17f));

        // 4 bacak: FL, FR, RL, RR
        float[][] signs = {{-1f, -1f}, {1f, -1f}, {-1f, 1f}, {1f, 1f}};
        for (int i = 0; i < 4; i++) {
            float sx = signs[i][0];
            float sy = signs[i][1];
            float swing = 0f;
            float lift = 0f;

            if ("F".equals(mode) || "B".equals(mode)) {
                float dir = "F".equals(mode) ? -1f : 1f;
                float p = (i == 0 || i == 3) ? phase : phase + (float) Math.PI;
                swing = (float) Math.sin(p) * unit * 0.32f * dir;
            } else if ("L".equals(mode) || "R".equals(mode)) {
                float dir = "L".equals(mode) ? 1f : -1f;
                float p = (i == 0 || i == 3) ? phase : phase + (float) Math.PI;
                swing = (float) Math.sin(p) * unit * 0.28f * sx * dir;
            } else if ("WAVE".equals(mode) && i == 1) {
                lift = -unit * 0.55f + (float) Math.sin(phase * 2.5f) * unit * 0.26f;
            } else if ("SHAKE".equals(mode) && i == 0) {
                lift = -unit * 0.45f + (float) Math.sin(phase * 3.0f) * unit * 0.20f;
            } else if ("DANCE".equals(mode)) {
                swing = (float) Math.sin(phase * 1.8f + i) * unit * 0.18f;
            }

            float hipX = bcx + sx * unit * 0.44f;
            float hipY = bcy + sy * unit * 0.40f;
            float kneeX = bcx + sx * unit * 0.92f + (sy * 0.12f * swing);
            float kneeY = bcy + sy * unit * 0.72f + swing + lift * 0.6f;
            float footX = bcx + sx * unit * 1.18f + (sy * 0.16f * swing);
            float footY = bcy + sy * unit * 1.06f + swing * 1.3f + lift;

            canvas.drawLine(hipX, hipY, kneeX, kneeY, legPaint);
            canvas.drawLine(kneeX, kneeY, footX, footY, legPaint);
            canvas.drawCircle(kneeX, kneeY, Math.max(2.5f, unit * 0.085f), jointPaint);
            canvas.drawCircle(footX, footY, Math.max(2.5f, unit * 0.08f), eyePaint);
        }

        // Govde
        rect.set(bcx - unit * 0.48f, bcy - unit * 0.54f, bcx + unit * 0.48f, bcy + unit * 0.54f);
        canvas.drawRoundRect(rect, unit * 0.22f, unit * 0.22f, bodyPaint);
        canvas.drawRoundRect(rect, unit * 0.22f, unit * 0.22f, rimPaint);
        // Minik gozler (on yuzde)
        canvas.drawCircle(bcx - unit * 0.18f, bcy - unit * 0.18f, Math.max(3f, unit * 0.11f), eyePaint);
        canvas.drawCircle(bcx + unit * 0.18f, bcy - unit * 0.18f, Math.max(3f, unit * 0.11f), eyePaint);
    }
}
