package com.example.happykidlearn.member3.handwriting;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class HandwritingBoardView extends View {

    public interface OnStrokeFinishListener {
        void onStrokeFinish();
    }

    public static class UserStroke {
        public Path path;
        public Paint paint;

        public UserStroke(Path path, Paint paint) {
            this.path = path;
            this.paint = paint;
        }
    }

    private final List<UserStroke> userStrokes = new ArrayList<>();
    private Path currentPath;
    private Paint currentPaint;

    private Paint gridPaint;
    private Paint gridBasePaint;
    private Paint guideTextPaint;

    private String guideText = "a";
    private int currentColor = Color.BLACK;
    private float strokeWidthPx;

    private float lastX, lastY;
    private static final float TOUCH_TOLERANCE = 4f;
    private boolean isMoved = false;

    private OnStrokeFinishListener strokeFinishListener;

    public HandwritingBoardView(Context context) {
        super(context);
        init();
    }

    public HandwritingBoardView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public HandwritingBoardView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        strokeWidthPx = 28f * density; // Nét vẽ của trẻ em mượt mà (28dp)

        // Dòng kẻ ô ly mờ
        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.parseColor("#CBD5E1"));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1.5f * density);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{8f * density, 6f * density}, 0));

        // Dòng kẻ đáy (baseline) đậm hơn nhẹ
        gridBasePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridBasePaint.setColor(Color.parseColor("#94A3B8"));
        gridBasePaint.setStyle(Paint.Style.STROKE);
        gridBasePaint.setStrokeWidth(2f * density);

        // Paint chữ mẫu tô đặc mờ màu xám xanh pastel nhẹ
        guideTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        guideTextPaint.setColor(Color.parseColor("#D3DDE8"));
        guideTextPaint.setStyle(Paint.Style.FILL);
        guideTextPaint.setTextAlign(Paint.Align.CENTER);
        guideTextPaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));

        setupNewPaint();
    }

    private void setupNewPaint() {
        currentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        currentPaint.setDither(true);
        currentPaint.setStyle(Paint.Style.STROKE);
        currentPaint.setStrokeJoin(Paint.Join.ROUND);
        currentPaint.setStrokeCap(Paint.Cap.ROUND);
        currentPaint.setStrokeWidth(strokeWidthPx);
        currentPaint.setColor(currentColor);
    }

    public void setOnStrokeFinishListener(OnStrokeFinishListener listener) {
        this.strokeFinishListener = listener;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        if (width == 0 || height == 0) return;

        // 1. Tính toán kích thước chữ mẫu chuẩn cân đối
        float textSize = Math.min(width * 0.62f, height * 0.56f);
        guideTextPaint.setTextSize(textSize);

        Paint.FontMetrics fm = guideTextPaint.getFontMetrics();
        float cx = width / 2f;
        float cy = height / 2f;

        // Tính baseline để toàn bộ chữ (gồm cả dấu mũ lẫn chân thòng) nằm chính giữa
        float baseY = cy - (fm.ascent + fm.descent) / 2f;

        // 2. Vẽ 4 đường kẻ ngang ô ly mờ khớp với mặt chữ font
        float yAscender = baseY + fm.ascent;         // Đường kẻ trên cùng
        float yXHeight  = baseY + fm.ascent * 0.5f;   // Đường đỉnh chữ thường
        float yDescender = baseY + fm.descent;       // Đường chân chữ thòng

        canvas.drawLine(24, yAscender, width - 24, yAscender, gridPaint);
        canvas.drawLine(24, yXHeight, width - 24, yXHeight, gridPaint);
        canvas.drawLine(24, baseY, width - 24, baseY, gridBasePaint);
        if (yDescender < height - 10) {
            canvas.drawLine(24, yDescender, width - 24, yDescender, gridPaint);
        }

        // 3. Vẽ chữ mẫu bằng font chữ tô đặc mờ (Paint.Style.FILL) - KHÔNG rỗng ruột, KHÔNG chấm số
        if (guideText != null && !guideText.isEmpty()) {
            canvas.drawText(guideText, cx, baseY, guideTextPaint);
        }

        // 4. Vẽ các nét tô của trẻ em
        for (UserStroke stroke : userStrokes) {
            canvas.drawPath(stroke.path, stroke.paint);
        }

        if (currentPath != null) {
            canvas.drawPath(currentPath, currentPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                currentPath = new Path();
                setupNewPaint();
                currentPath.moveTo(x, y);
                lastX = x;
                lastY = y;
                isMoved = false;
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (currentPath != null) {
                    float dx = Math.abs(x - lastX);
                    float dy = Math.abs(y - lastY);
                    if (dx >= TOUCH_TOLERANCE || dy >= TOUCH_TOLERANCE) {
                        currentPath.quadTo(lastX, lastY, (x + lastX) / 2, (y + lastY) / 2);
                        lastX = x;
                        lastY = y;
                        isMoved = true;
                    }
                    invalidate();
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (currentPath != null) {
                    if (!isMoved) {
                        currentPath.lineTo(x, y + 0.1f);
                    } else {
                        currentPath.lineTo(lastX, lastY);
                    }
                    userStrokes.add(new UserStroke(currentPath, currentPaint));
                    currentPath = null;
                    invalidate();

                    if (strokeFinishListener != null) {
                        strokeFinishListener.onStrokeFinish();
                    }
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    // ================= PUBLIC API ================= //

    public void setGuideText(String text) {
        this.guideText = text != null ? text.toLowerCase() : "a";
        clearCanvas();
    }

    public void setStrokeColor(int color) {
        this.currentColor = color;
    }

    public void undoLastStroke() {
        if (!userStrokes.isEmpty()) {
            userStrokes.remove(userStrokes.size() - 1);
            invalidate();
        }
    }

    public void clearCanvas() {
        userStrokes.clear();
        currentPath = null;
        invalidate();
    }

    public boolean isEmpty() {
        return userStrokes.isEmpty() && currentPath == null;
    }

    /**
     * Tính toán phần trăm diện tích chữ mẫu được trẻ tô kín (Bitmap 128x128 trong bộ nhớ)
     */
    public float calculateCoveragePercentage() {
        if (isEmpty() || guideText == null || guideText.isEmpty() || getWidth() == 0 || getHeight() == 0) {
            return 0f;
        }

        int size = 128;
        Bitmap guideBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas guideCanvas = new Canvas(guideBitmap);

        Bitmap userBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas userCanvas = new Canvas(userBitmap);

        float scaleX = (float) size / getWidth();
        float scaleY = (float) size / getHeight();

        // 1. Vẽ chữ mẫu tô đặc (FILL) trong Bitmap nhỏ
        Paint gPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gPaint.setColor(Color.BLACK);
        gPaint.setStyle(Paint.Style.FILL);
        gPaint.setTextAlign(Paint.Align.CENTER);
        gPaint.setTypeface(guideTextPaint.getTypeface());

        float textSize = Math.min(size * 0.62f, size * 0.56f);
        gPaint.setTextSize(textSize);

        Paint.FontMetrics fm = gPaint.getFontMetrics();
        float cx = size / 2f;
        float baseY = (size / 2f) - (fm.ascent + fm.descent) / 2f;

        guideCanvas.drawText(guideText, cx, baseY, gPaint);

        // 2. Dựng các nét vẽ của trẻ em trong Bitmap nhỏ
        Matrix matrix = new Matrix();
        matrix.setScale(scaleX, scaleY);

        for (UserStroke stroke : userStrokes) {
            Path scaledPath = new Path(stroke.path);
            scaledPath.transform(matrix);

            Paint sPaint = new Paint(stroke.paint);
            sPaint.setStrokeWidth(stroke.paint.getStrokeWidth() * scaleY);
            userCanvas.drawPath(scaledPath, sPaint);
        }

        if (currentPath != null) {
            Path scaledPath = new Path(currentPath);
            scaledPath.transform(matrix);

            Paint sPaint = new Paint(currentPaint);
            sPaint.setStrokeWidth(currentPaint.getStrokeWidth() * scaleY);
            userCanvas.drawPath(scaledPath, sPaint);
        }

        // 3. Đếm số điểm ảnh trùng khớp
        int[] guidePixels = new int[size * size];
        int[] userPixels = new int[size * size];
        guideBitmap.getPixels(guidePixels, 0, size, 0, 0, size, size);
        userBitmap.getPixels(userPixels, 0, size, 0, 0, size, size);

        int totalGuidePixels = 0;
        int coveredPixels = 0;

        for (int i = 0; i < guidePixels.length; i++) {
            boolean isGuidePixel = Color.alpha(guidePixels[i]) > 50;
            if (isGuidePixel) {
                totalGuidePixels++;
                boolean isUserPixel = Color.alpha(userPixels[i]) > 50;
                if (isUserPixel) {
                    coveredPixels++;
                }
            }
        }

        guideBitmap.recycle();
        userBitmap.recycle();

        if (totalGuidePixels == 0) return 0f;
        return (coveredPixels * 100f) / totalGuidePixels;
    }
}
