package com.rajai.assistant.avatar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;

import com.rajai.assistant.data.model.EmotionState;

public class AvatarView extends View {

    private final Paint skinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hairPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blushPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF shouldersRect = new RectF();
    private final RectF mouthRect = new RectF();
    private final Path bangsPath = new Path();
    private final Path smilePath = new Path();

    private EmotionState emotion = EmotionState.NEUTRAL;
    private float mouthOpen = 0f;
    private boolean eyesClosed = false;
    private boolean listening = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable blinkRunnable = new Runnable() {
        @Override
        public void run() {
            eyesClosed = true;
            invalidate();
            handler.postDelayed(() -> {
                eyesClosed = false;
                invalidate();
            }, 140);
            handler.postDelayed(this, 3600);
        }
    };

    public AvatarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        skinPaint.setColor(Color.parseColor("#F1C29B"));
        hairPaint.setColor(Color.parseColor("#1E1926"));
        eyePaint.setColor(Color.parseColor("#251D2E"));
        eyePaint.setStrokeWidth(6f);
        lipPaint.setColor(Color.parseColor("#C84B63"));
        lipPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        lipPaint.setStrokeWidth(4f);
        glowPaint.setColor(Color.parseColor("#336C63FF"));
        blushPaint.setColor(Color.parseColor("#44E57373"));
        accentPaint.setColor(Color.parseColor("#8E24AA"));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        handler.postDelayed(blinkRunnable, 2000);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacksAndMessages(null);
    }

    public void setEmotion(EmotionState emotion) {
        this.emotion = emotion;
        invalidate();
    }

    public void setMouthOpen(float level) {
        this.mouthOpen = Math.max(0f, Math.min(1f, level));
        invalidate();
    }

    public void setListening(boolean listening) {
        this.listening = listening;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) * 0.34f;

        glowPaint.setColor(listening ? Color.parseColor("#5500E5FF") : Color.parseColor("#338E24AA"));
        canvas.drawCircle(cx, cy, radius * 1.32f, glowPaint);

        canvas.drawOval(cx - radius * 1.1f, cy - radius * 1.12f,
                cx + radius * 1.1f, cy + radius * 1.28f, hairPaint);

        shouldersRect.set(cx - radius * 1.15f, cy + radius * 0.85f,
                cx + radius * 1.15f, cy + radius * 1.65f);
        canvas.drawOval(shouldersRect, accentPaint);

        canvas.drawRect(cx - radius * 0.22f, cy + radius * 0.65f,
                cx + radius * 0.22f, cy + radius * 1.05f, skinPaint);
        canvas.drawOval(cx - radius * 0.82f, cy - radius * 0.95f,
                cx + radius * 0.82f, cy + radius * 0.95f, skinPaint);

        bangsPath.reset();
        bangsPath.moveTo(cx - radius * 0.82f, cy - radius * 0.25f);
        bangsPath.quadTo(cx - radius * 0.2f, cy - radius * 1.05f, cx + radius * 0.82f, cy - radius * 0.25f);
        bangsPath.quadTo(cx, cy - radius * 0.65f, cx - radius * 0.82f, cy - radius * 0.25f);
        canvas.drawPath(bangsPath, hairPaint);

        canvas.drawCircle(cx, cy - radius * 0.30f, radius * 0.055f, lipPaint);
        canvas.drawCircle(cx - radius * 0.44f, cy + radius * 0.14f, radius * 0.14f, blushPaint);
        canvas.drawCircle(cx + radius * 0.44f, cy + radius * 0.14f, radius * 0.14f, blushPaint);

        float eyeY = cy - radius * 0.08f;
        float eyeOffsetX = radius * 0.32f;
        if (eyesClosed) {
            canvas.drawLine(cx - eyeOffsetX - 16, eyeY, cx - eyeOffsetX + 16, eyeY, eyePaint);
            canvas.drawLine(cx + eyeOffsetX - 16, eyeY, cx + eyeOffsetX + 16, eyeY, eyePaint);
        } else {
            canvas.drawCircle(cx - eyeOffsetX, eyeY, radius * 0.085f, eyePaint);
            canvas.drawCircle(cx + eyeOffsetX, eyeY, radius * 0.085f, eyePaint);
        }

        float browY = eyeY - radius * 0.17f;
        float browTilt = (emotion == EmotionState.EMPATHETIC) ? 8f :
                (emotion == EmotionState.THINKING ? -6f : 0f);
        canvas.drawLine(cx - eyeOffsetX - 18, browY + browTilt, cx - eyeOffsetX + 18, browY, eyePaint);
        canvas.drawLine(cx + eyeOffsetX - 18, browY, cx + eyeOffsetX + 18, browY - browTilt, eyePaint);

        float mouthY = cy + radius * 0.42f;
        float smileOffset = (emotion == EmotionState.HAPPY) ? 14f :
                (emotion == EmotionState.EMPATHETIC ? -4f : 5f);
        float openHeight = radius * 0.22f * mouthOpen;

        if (mouthOpen > 0.05f) {
            mouthRect.set(cx - radius * 0.20f, mouthY - openHeight * 0.4f,
                    cx + radius * 0.20f, mouthY + openHeight);
            canvas.drawOval(mouthRect, lipPaint);
        } else {
            smilePath.reset();
            smilePath.moveTo(cx - radius * 0.22f, mouthY);
            smilePath.quadTo(cx, mouthY + smileOffset, cx + radius * 0.22f, mouthY);
            lipPaint.setStyle(Paint.Style.STROKE);
            canvas.drawPath(smilePath, lipPaint);
            lipPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        }
    }
}