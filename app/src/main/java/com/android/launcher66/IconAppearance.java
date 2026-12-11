package com.android.launcher66;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.Drawable;

import java.util.WeakHashMap;

/** Presentation-only icon styling. Never changes source bitmaps or layout dimensions. */
public final class IconAppearance {
    private static final float SCALE = 0.82f;
    private static final float GLYPH_SCALE = 0.74f;
    private static final int TILE_COLOR = Color.rgb(232, 236, 242);
    private static final WeakHashMap<Bitmap, Bitmap> CACHE = new WeakHashMap<>();

    private IconAppearance() {}

    public static synchronized Bitmap render(Bitmap source) {
        if (source == null || source.isRecycled()) return source;
        Bitmap cached = CACHE.get(source);
        if (cached != null && !cached.isRecycled()) return cached;

        int w = source.getWidth();
        int h = source.getHeight();
        float side = Math.min(w, h) * SCALE;
        RectF target = new RectF((w - side) / 2f, (h - side) / 2f,
                (w + side) / 2f, (h + side) / 2f);
        Bitmap readable = source.getConfig() == Bitmap.Config.HARDWARE
                ? source.copy(Bitmap.Config.ARGB_8888, false) : source;
        if (readable == null) return source;

        // Find the visible bounds and distinguish full tiles from transparent glyphs.
        int[] pixels = new int[w * h];
        readable.getPixels(pixels, 0, w, 0, 0, w, h);
        int left = w, top = h, right = -1, bottom = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (Color.alpha(pixels[y * w + x]) >= 32) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left || bottom < top) {
            if (readable != source) readable.recycle();
            return source;
        }
        Rect visible = new Rect(left, top, right + 1, bottom + 1);
        int opaque = 0;
        for (int y = top; y <= bottom; y++) {
            for (int x = left; x <= right; x++) {
                if (Color.alpha(pixels[y * w + x]) >= 224) opaque++;
            }
        }
        float coverage = opaque / (float) (visible.width() * visible.height());
        float aspect = Math.min(visible.width(), visible.height())
                / (float) Math.max(visible.width(), visible.height());
        // High opaque coverage excludes circles and most standalone glyphs.
        boolean tile = coverage >= 0.88f && aspect >= 0.85f;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setDensity(source.getDensity());
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setColor(TILE_COLOR);
        canvas.drawRect(target, paint);
        paint.setColor(Color.WHITE);
        if (tile) {
            // Center crop only near-square, already filled icons.
            int crop = Math.min(visible.width(), visible.height());
            int cx = visible.left + (visible.width() - crop) / 2;
            int cy = visible.top + (visible.height() - crop) / 2;
            canvas.drawBitmap(readable, new Rect(cx, cy, cx + crop, cy + crop), target, paint);
        } else {
            float fit = side * GLYPH_SCALE / Math.max(visible.width(), visible.height());
            float dw = visible.width() * fit;
            float dh = visible.height() * fit;
            RectF glyph = new RectF((w - dw) / 2f, (h - dh) / 2f,
                    (w + dw) / 2f, (h + dh) / 2f);
            paint.setColor(Color.WHITE);
            canvas.drawBitmap(readable, visible, glyph, paint);
        }
        // Superellipse (n=4): a single antialiased mask for both icon categories.
        Bitmap mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Path shape = new Path();
        for (int i = 0; i <= 128; i++) {
            double angle = 2.0 * Math.PI * i / 128;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            float x = target.centerX() + side / 2f
                    * (float) Math.copySign(Math.sqrt(Math.abs(cos)), cos);
            float y = target.centerY() + side / 2f
                    * (float) Math.copySign(Math.sqrt(Math.abs(sin)), sin);
            if (i == 0) shape.moveTo(x, y); else shape.lineTo(x, y);
        }
        shape.close();
        paint.setColor(Color.WHITE);
        new Canvas(mask).drawPath(shape, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        canvas.drawBitmap(mask, new Rect(0, 0, w, h), new Rect(0, 0, w, h), paint);
        paint.setXfermode(null);
        mask.recycle();
        if (readable != source) readable.recycle();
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
