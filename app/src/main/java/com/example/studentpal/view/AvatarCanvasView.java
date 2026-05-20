package com.example.studentpal.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Cartoon avatar face drawn entirely with Canvas APIs.
 *
 * All parameters are normalised floats; calling any setter triggers
 * invalidate() so the view redraws on the next frame.
 */
public class AvatarCanvasView extends View {

    // ── Emotion state ─────────────────────────────────────────────────
    private float  smileAmount      =  0.10f;  // -1 frown … 0 neutral … 1 smile
    private float  leftEyeOpenness  =  0.85f;  //  0 closed … 1 wide open
    private float  rightEyeOpenness =  0.85f;
    private float  leftBrowRaise    =  0f;     // -1 furrowed … 0 normal … 1 raised
    private float  rightBrowRaise   =  0f;
    private float  mouthOpenness    =  0f;     //  0 closed … 1 fully open
    private String currentEmotion   = "neutral";

    // ── Paints ────────────────────────────────────────────────────────
    private final Paint facePaint        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint faceStrokePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eyeWhitePaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint irisPaint        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pupilPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lidPaint         = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eyeOutlinePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint browPaint        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mouthPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mouthFillPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint teethPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cheekPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF  rect     = new RectF();
    private final Path   browPath = new Path();

    // ── Constructors ──────────────────────────────────────────────────
    public AvatarCanvasView(Context ctx)                          { super(ctx);       init(); }
    public AvatarCanvasView(Context ctx, AttributeSet a)          { super(ctx, a);    init(); }
    public AvatarCanvasView(Context ctx, AttributeSet a, int def) { super(ctx, a, def); init(); }

    private void init() {
        facePaint.setColor(0xFFFFCBA4);
        facePaint.setStyle(Paint.Style.FILL);

        faceStrokePaint.setColor(0xFFD4956A);
        faceStrokePaint.setStyle(Paint.Style.STROKE);
        faceStrokePaint.setStrokeWidth(3f);

        eyeWhitePaint.setColor(Color.WHITE);
        eyeWhitePaint.setStyle(Paint.Style.FILL);

        irisPaint.setColor(0xFF4A90D9);
        irisPaint.setStyle(Paint.Style.FILL);

        pupilPaint.setColor(0xFF111111);
        pupilPaint.setStyle(Paint.Style.FILL);

        highlightPaint.setColor(0x80FFFFFF);
        highlightPaint.setStyle(Paint.Style.FILL);

        lidPaint.setColor(0xFFFFCBA4);
        lidPaint.setStyle(Paint.Style.FILL);

        eyeOutlinePaint.setColor(0xFF555555);
        eyeOutlinePaint.setStyle(Paint.Style.STROKE);
        eyeOutlinePaint.setStrokeWidth(2f);

        browPaint.setColor(0xFF5C3317);
        browPaint.setStyle(Paint.Style.STROKE);
        browPaint.setStrokeWidth(7f);
        browPaint.setStrokeCap(Paint.Cap.ROUND);

        mouthPaint.setColor(0xFFCC5566);
        mouthPaint.setStyle(Paint.Style.STROKE);
        mouthPaint.setStrokeWidth(4.5f);
        mouthPaint.setStrokeCap(Paint.Cap.ROUND);

        mouthFillPaint.setColor(0xFFAA3344);
        mouthFillPaint.setStyle(Paint.Style.FILL);

        teethPaint.setColor(0xFFFAFAFA);
        teethPaint.setStyle(Paint.Style.FILL);

        cheekPaint.setStyle(Paint.Style.FILL);
    }

    // ── Setters ───────────────────────────────────────────────────────

    public void setSmileAmount(float v)      { smileAmount      = clamp(v,-1,1); invalidate(); }
    public void setLeftEyeOpenness(float v)  { leftEyeOpenness  = clamp(v,0,1); invalidate(); }
    public void setRightEyeOpenness(float v) { rightEyeOpenness = clamp(v,0,1); invalidate(); }
    public void setLeftBrowRaise(float v)    { leftBrowRaise    = clamp(v,-1,1); invalidate(); }
    public void setRightBrowRaise(float v)   { rightBrowRaise   = clamp(v,-1,1); invalidate(); }
    public void setMouthOpenness(float v)    { mouthOpenness    = clamp(v,0,1); invalidate(); }
    public void setCurrentEmotion(String e)  { currentEmotion   = e; invalidate(); }

    /** Batch-update all parameters with a single invalidate(). */
    public void setAvatarState(float smile, float lOpen, float rOpen,
                               float lBrow, float rBrow, float mOpen, String emotion) {
        smileAmount      = clamp(smile,-1,1);
        leftEyeOpenness  = clamp(lOpen,0,1);
        rightEyeOpenness = clamp(rOpen,0,1);
        leftBrowRaise    = clamp(lBrow,-1,1);
        rightBrowRaise   = clamp(rBrow,-1,1);
        mouthOpenness    = clamp(mOpen,0,1);
        currentEmotion   = emotion != null ? emotion : "neutral";
        invalidate();
    }

    // ── Drawing ───────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final float W = getWidth(), H = getHeight();
        if (W == 0 || H == 0) return;

        final float side = Math.min(W, H);
        final float cx   = W * 0.5f;
        final float cy   = H * 0.47f;
        final float rx   = side * 0.37f;   // face half-width
        final float ry   = side * 0.43f;   // face half-height

        drawFace(canvas, cx, cy, rx, ry);
        if (smileAmount > 0.35f) drawCheeks(canvas, cx, cy, rx, ry);
        drawEye(canvas, cx - rx * 0.46f, cy - ry * 0.12f, side * 0.095f, leftEyeOpenness);
        drawEye(canvas, cx + rx * 0.46f, cy - ry * 0.12f, side * 0.095f, rightEyeOpenness);
        drawBrow(canvas, cx - rx * 0.46f, cy - ry * 0.30f, rx * 0.28f, leftBrowRaise,  true);
        drawBrow(canvas, cx + rx * 0.46f, cy - ry * 0.30f, rx * 0.28f, rightBrowRaise, false);
        drawMouth(canvas, cx, cy + ry * 0.42f, rx * 0.46f, ry * 0.20f);
    }

    private void drawFace(Canvas c, float cx, float cy, float rx, float ry) {
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(rect, facePaint);
        c.drawOval(rect, faceStrokePaint);
    }

    private void drawEye(Canvas c, float ecx, float ecy, float baseR, float open) {
        final float ew = baseR;
        final float eh = baseR * Math.max(0.06f, open);

        // Sclera
        rect.set(ecx - ew, ecy - eh, ecx + ew, ecy + eh);
        c.drawOval(rect, eyeWhitePaint);

        // Iris + pupil + specular highlight
        if (open > 0.15f) {
            final float ir = ew * 0.60f * Math.min(1f, open * 1.3f);
            c.drawCircle(ecx, ecy, ir,            irisPaint);
            c.drawCircle(ecx, ecy, ir * 0.52f,   pupilPaint);
            c.drawCircle(ecx - ir * 0.28f, ecy - ir * 0.28f, ir * 0.22f, highlightPaint);
        }

        // Upper eyelid (slides down as openness → 0)
        if (open < 1f) {
            final float lidDrop = (1f - open) * eh * 2.2f;
            rect.set(ecx - ew * 1.15f, ecy - eh * 2.8f,
                     ecx + ew * 1.15f, ecy - eh + lidDrop);
            c.drawOval(rect, lidPaint);
        }

        // Outline ring
        rect.set(ecx - ew, ecy - eh, ecx + ew, ecy + eh);
        c.drawOval(rect, eyeOutlinePaint);
    }

    private void drawBrow(Canvas c, float bcx, float bcy, float halfW,
                          float raise, boolean isLeft) {
        final float yOff = -raise * 10f;
        final float tilt = isLeft ? raise * 5f : -raise * 5f;

        browPath.reset();
        browPath.moveTo(bcx - halfW,  bcy + yOff + tilt);
        browPath.quadTo(bcx,          bcy + yOff - 6f - Math.abs(raise) * 4f,
                        bcx + halfW,  bcy + yOff - tilt);
        c.drawPath(browPath, browPaint);
    }

    private void drawMouth(Canvas c, float mx, float my, float hw, float hh) {
        // Surprised / yawning: filled oval + teeth
        if (mouthOpenness > 0.25f) {
            final float oh = hh * 1.8f * mouthOpenness;
            final float ow = hw * (0.55f + mouthOpenness * 0.28f);
            rect.set(mx - ow, my - oh * 0.35f, mx + ow, my + oh * 0.65f);
            c.drawOval(rect, mouthFillPaint);
            // Top teeth
            rect.set(mx - ow * 0.85f, my - oh * 0.35f,
                     mx + ow * 0.85f, my - oh * 0.04f);
            c.drawRect(rect, teethPaint);
        }

        // Lip curve (smile ↔ frown)
        final float aw = hw * (0.50f + Math.abs(smileAmount) * 0.50f);
        final float ah = hh * (0.60f + Math.abs(smileAmount) * 0.40f);
        rect.set(mx - aw, my - ah, mx + aw, my + ah);

        if (smileAmount >= 0f) {
            // Smile: draw the bottom arc of the oval  (0° → 180° clockwise)
            c.drawArc(rect, 0f, 180f, false, mouthPaint);
        } else {
            // Frown: draw the top arc of the oval  (180° → 360°/0° clockwise)
            c.drawArc(rect, 180f, 180f, false, mouthPaint);
        }
    }

    private void drawCheeks(Canvas c, float cx, float cy, float rx, float ry) {
        final float alpha = Math.max(0f, smileAmount - 0.35f) / 0.65f;
        cheekPaint.setColor(Color.argb((int)(alpha * 70), 255, 110, 110));
        final float r = rx * 0.16f;
        c.drawCircle(cx - rx * 0.62f, cy + ry * 0.10f, r, cheekPaint);
        c.drawCircle(cx + rx * 0.62f, cy + ry * 0.10f, r, cheekPaint);
    }

    // ── Helpers ───────────────────────────────────────────────────────
    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
