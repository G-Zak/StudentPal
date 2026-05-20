package com.example.studentpal.presenter.fragments;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

public class InitialAvatarDrawable extends Drawable {
    private final String initial;
    private final int size;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap bitmap;

    public InitialAvatarDrawable(String initial, int size) {
        this.initial = initial;
        this.size = size;

        // Create bitmap with initial
        bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // Draw circle background
        paint.setColor(0xFFFEA602); // Orange color
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);

        // Draw text
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(size / 2f);
        textPaint.setTextAlign(Paint.Align.CENTER);

        // Center text vertically
        Paint.FontMetrics fontMetrics = textPaint.getFontMetrics();
        float height = fontMetrics.descent - fontMetrics.ascent;
        float offset = (height / 2) - fontMetrics.descent;

        canvas.drawText(initial, size / 2f, (size / 2f) + offset, textPaint);
    }

    @Override
    public void draw(Canvas canvas) {
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, 0, 0, paint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return android.graphics.PixelFormat.OPAQUE;
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }
}
