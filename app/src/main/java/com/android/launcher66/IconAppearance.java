package com.android.launcher66;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import java.util.WeakHashMap;

/** Presentation-only icon styling. Never changes source bitmaps or layout dimensions. */
public final class IconAppearance {
    private static final float SCALE = 0.82f;
    private static final float RADIUS = 0.23f;
    private static final WeakHashMap<Bitmap, Bitmap> CACHE = new WeakHashMap<>();

    private IconAppearance() {}

    public static synchronized Bitmap render(Bitmap source) {
        if (source == null || source.isRecycled()) return source;
        Bitmap cached = CACHE.get(source);
        if (cached != null && !cached.isRecycled()) return cached;

        int w = source.getWidth();
        int h = source.getHeight();
        float dw = w * SCALE;
        float dh = h * SCALE;
        RectF target = new RectF((w - dw) / 2f, (h - dh) / 2f,
                (w + dw) / 2f, (h + dh) / 2f);
        Bitmap readable = source.getConfig() == Bitmap.Config.HARDWARE
                ? source.copy(Bitmap.Config.ARGB_8888, false) : source;
        if (readable == null) return source;

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setDensity(source.getDensity());
        BitmapShader shader = new BitmapShader(readable, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix matrix = new Matrix();
        matrix.setRectToRect(new RectF(0, 0, w, h), target, Matrix.ScaleToFit.FILL);
        shader.setLocalMatrix(matrix);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setShader(shader);
        float radius = Math.min(dw, dh) * RADIUS;
        new Canvas(out).drawRoundRect(target, radius, radius, paint);
        CACHE.put(source, out);
        return out;
    }

    /** Style fixed dock drawables while retaining their original allocated bounds. */
    static Drawable renderDrawable(Drawable source) {
        if (source == null) return null;
        Rect bounds = new Rect(source.getBounds());
        int w = bounds.width();
        int h = bounds.height();
        if (w <= 0 || h <= 0) return source;
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        try {
            source.setBounds(0, 0, w, h);
            source.draw(new Canvas(bitmap));
        } finally {
            source.setBounds(bounds);
        }
        FastBitmapDrawable result = new FastBitmapDrawable(render(bitmap));
        result.setFilterBitmap(true);
        result.setBounds(bounds);
        return result;
    }
}
