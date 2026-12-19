package com.mvklabs.spiderbot;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Robotun SSD1306 (0x3C) OLED ekranindaki goz ifadelerini canli renk paleti,
 * bakis kaydirma (pupil glance) ve ziplayan dans efektiyle yansitan Canvas bileseni.
 */
public class OledEyeView extends View {

    public enum Expression {
        IDLE,
        HAPPY,
        SAD,
        ANGRY_RIGHT,
        ANGRY_LEFT,
        BLINK,
        OPEN,
        WINK
    }

    private static final float VIRTUAL_W = 128f;
    private static final float VIRTUAL_H = 44f;

    private Expression expression = Expression.HAPPY;
    private String caption = "HAZIR";
    private boolean connected = false;
    private int accentColor = Color.parseColor("#22D3EE");
    private float shiftX = 0f;
    private float shiftY = 0f;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frameRect = new RectF();
    private final Path triPath = new Path();

    public OledEyeView(Context ctx) {
        super(ctx);
        bgPaint.setColor(Color.parseColor("#030712"));
        bgPaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(accentColor);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);

        glowPaint.setStyle(Paint.Style.FILL);
        eyePaint.setColor(accentColor);
        eyePaint.setStyle(Paint.Style.FILL);

        maskPaint.setColor(Color.parseColor("#030712"));
        maskPaint.setStyle(Paint.Style.FILL);

        gridPaint.setStrokeWidth(1f);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        applyTheme(accentColor);
    }

    public void applyTheme(int color) {
        this.accentColor = color;
        eyePaint.setColor(color);
        glowPaint.setColor(Color.argb(46, Color.red(color), Color.green(color), Color.blue(color)));
        gridPaint.setColor(Color.argb(22, Color.red(color), Color.green(color), Color.blue(color)));
        borderPaint.setColor(connected ? color : Color.argb(140, Color.red(color), Color.green(color), Color.blue(color)));
        invalidate();
    }

    public void setExpression(Expression exp, String captionText) {
        setExpression(exp, captionText, 0f, 0f);
    }

    public void setExpression(Expression exp, String captionText, float gx, float gy) {
        this.expression = exp;
        this.caption = captionText == null ? "" : captionText;
        this.shiftX = gx;
        this.shiftY = gy;
        invalidate();
    }

    public void setConnected(boolean isConnected) {
        this.connected = isConnected;
        applyTheme(accentColor);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float pad = 4f;
        float radius = 24f;

        frameRect.set(pad, pad, w - pad, h - pad);
        canvas.drawRoundRect(frameRect, radius, radius, bgPaint);

        // Yumusak arka glow
        canvas.drawCircle(w * 0.36f, h * 0.42f, h * 0.40f, glowPaint);
        canvas.drawCircle(w * 0.64f, h * 0.42f, h * 0.40f, glowPaint);

        float sx = (w - 2f * pad) / VIRTUAL_W;
        float sy = (h - 2f * pad - 24f) / VIRTUAL_H;
        float scale = Math.min(sx, sy);
        float ox = (w - VIRTUAL_W * scale) * 0.5f + shiftX * scale;
        float oy = pad + 6f + (h - 2f * pad - 26f - VIRTUAL_H * scale) * 0.5f + shiftY * scale;

        canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(scale, scale);

        switch (expression) {
            case HAPPY:
                canvas.drawCircle(42f, 25f, 14.5f, eyePaint);
                canvas.drawCircle(86f, 25f, 14.5f, eyePaint);
                canvas.drawCircle(42f, 33f, 19.5f, maskPaint);
                canvas.drawCircle(86f, 33f, 19.5f, maskPaint);
                break;
            case SAD:
                canvas.drawCircle(42f, 14f, 15.5f, eyePaint);
                canvas.drawCircle(86f, 14f, 15.5f, eyePaint);
                triPath.reset();
                triPath.moveTo(0f, 0f); triPath.lineTo(0f, 32f); triPath.lineTo(74f, 0f); triPath.close();
                canvas.drawPath(triPath, maskPaint);
                triPath.reset();
                triPath.moveTo(54f, 0f); triPath.lineTo(128f, 32f); triPath.lineTo(128f, 0f); triPath.close();
                canvas.drawPath(triPath, maskPaint);
                break;
            case ANGRY_RIGHT:
                canvas.drawCircle(42f, 14f, 15.5f, eyePaint);
                canvas.drawCircle(86f, 14f, 11.5f, eyePaint);
                triPath.reset();
                triPath.moveTo(0f, 0f); triPath.lineTo(54f, 26f); triPath.lineTo(118f, 0f); triPath.close();
                canvas.drawPath(triPath, maskPaint);
                break;
            case ANGRY_LEFT:
                canvas.drawCircle(42f, 14f, 15.5f, eyePaint);
                canvas.drawCircle(86f, 14f, 11.5f, eyePaint);
                triPath.reset();
                triPath.moveTo(0f, 0f); triPath.lineTo(68f, 16f); triPath.lineTo(120f, 0f); triPath.close();
                canvas.drawPath(triPath, maskPaint);
                break;
            case BLINK:
                canvas.drawRoundRect(new RectF(34f, 19f, 54f, 22.8f), 2f, 2f, eyePaint);
                canvas.drawRoundRect(new RectF(74f, 21f, 94f, 24.8f), 2f, 2f, eyePaint);
                break;
            case OPEN:
                canvas.drawCircle(48f, 19f, 11.5f, eyePaint);
                canvas.drawCircle(84f, 22f, 7.5f, eyePaint);
                break;
            case WINK:
                canvas.drawCircle(44f, 20f, 11.5f, eyePaint);
                canvas.drawRoundRect(new RectF(74f, 20f, 94f, 24f), 2f, 2f, eyePaint);
                break;
            case IDLE:
            default:
                canvas.drawRoundRect(new RectF(34f, 12f, 52f, 30f), 6f, 6f, eyePaint);
                canvas.drawRoundRect(new RectF(76f, 12f, 94f, 30f), 6f, 6f, eyePaint);
                break;
        }
        canvas.restore();

        // Scanline grid tam yuzeyde (mask izini gizler)
        for (float y = pad + 8f; y < h - pad; y += 7f) {
            canvas.drawLine(pad + 6f, y, w - pad - 6f, y, gridPaint);
        }

        textPaint.setTextSize(Math.max(19f, h * 0.115f));
        textPaint.setColor(connected ? accentColor : Color.parseColor("#CBD5E1"));
        String label = (connected ? "OLED 0x3C · " : "ÖNİZLEME · ") + caption;
        canvas.drawText(label, w * 0.5f, h - pad - 9f, textPaint);
        canvas.drawRoundRect(frameRect, radius, radius, borderPaint);
    }
}
