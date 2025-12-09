package com.example.project;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

public class BlobView extends View {

    private Paint paint;
    private Path path;
    private Random random = new Random();

    public BlobView(Context context) {
        super(context);
        init();
    }

    public BlobView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(randomColor());
        path = new Path();
    }

    private int randomColor() {
        int r = 100 + random.nextInt(156);
        int g = 100 + random.nextInt(156);
        int b = 100 + random.nextInt(156);
        return Color.rgb(r, g, b);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        path.reset();

        float cx = w / 2f;
        float cy = h / 2f;
        float rx = w / 2f;
        float ry = h / 2f;

        // create a "blobby" circle using cubic bezier curves
        path.moveTo(cx, cy - ry);
        path.cubicTo(cx + rx * 0.6f, cy - ry * 1.1f, cx + rx * 1.1f, cy - ry * 0.6f, cx + rx, cy);
        path.cubicTo(cx + rx * 1.1f, cy + ry * 0.6f, cx + rx * 0.6f, cy + ry * 1.1f, cx, cy + ry);
        path.cubicTo(cx - rx * 0.6f, cy + ry * 1.1f, cx - rx * 1.1f, cy + ry * 0.6f, cx - rx, cy);
        path.cubicTo(cx - rx * 1.1f, cy - ry * 0.6f, cx - rx * 0.6f, cy - ry * 1.1f, cx, cy - ry);

        canvas.drawPath(path, paint);
        super.onDraw(canvas);
    }
}
