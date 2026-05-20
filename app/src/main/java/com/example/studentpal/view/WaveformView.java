package com.example.studentpal.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class WaveformView extends View {
    private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Integer> amps = new ArrayList<>();

    public WaveformView(Context context) { super(context); init(); }
    public WaveformView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(); }
    public WaveformView(Context context, @Nullable AttributeSet attrs, int defStyle) { super(context, attrs, defStyle); init(); }

    private void init(){
        paint.setColor(0xFF4CAF50);
        paint.setStrokeWidth(6f);
    }

    public void pushAmplitude(int amp){
        if (amps.size() > 100) amps.remove(0);
        amps.add(amp);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(); int h = getHeight();
        if (amps.isEmpty()) return;
        int count = amps.size();
        float gap = (float)w / Math.max(1, count);
        for (int i=0;i<count;i++){
            float x = i * gap + gap/2f;
            float amp = amps.get(i) / 32767f; // normalize
            float lineH = Math.max(2f, amp * h);
            canvas.drawLine(x, (h-lineH)/2f, x, (h+lineH)/2f, paint);
        }
    }
}
