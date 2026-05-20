package com.example.studentpal.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

public class PulsingMicView extends View {
    private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float amplitude = 0.2f; // 0..1

    public PulsingMicView(Context context) { super(context); init(); }
    public PulsingMicView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(); }
    public PulsingMicView(Context context, @Nullable AttributeSet attrs, int defStyle) { super(context, attrs, defStyle); init(); }

    private void init() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6f);
        paint.setColor(0xFF3F51B5);
    }

    public void setAmplitude(float a) {
        amplitude = Math.max(0f, Math.min(1f, a));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        int cx = w/2; int cy = h/2;

        float maxR = Math.min(cx, cy) * 0.9f;
        for (int i=0;i<4;i++){
            float r = maxR * ((i+1)/4f) * (0.7f + 0.3f*amplitude);
            paint.setAlpha(255 - i*50);
            canvas.drawCircle(cx, cy, r, paint);
        }
    }
}
