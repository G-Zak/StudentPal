package com.example.studentpal.domain.adapter;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class TimelineDecoration extends RecyclerView.ItemDecoration {

    private final Paint paint;

    public TimelineDecoration() {
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#D6D6D6"));
        paint.setStrokeWidth(8f);
        paint.setStyle(Paint.Style.STROKE);
    }

    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.onDrawOver(c, parent, state);

        int childCount = parent.getChildCount();
        if (childCount < 2) {
            return;
        }

        for (int i = 0; i < childCount - 1; i++) {
            View child = parent.getChildAt(i);
            View nextChild = parent.getChildAt(i + 1);

            float x = child.findViewById(com.example.studentpal.R.id.timelineStepCircle).getX()
                    + child.findViewById(com.example.studentpal.R.id.timelineStepCircle).getWidth() / 2f;
            float startY = child.getBottom();
            float stopY = nextChild.getTop();

            c.drawLine(x, startY, x, stopY, paint);
        }
    }
}