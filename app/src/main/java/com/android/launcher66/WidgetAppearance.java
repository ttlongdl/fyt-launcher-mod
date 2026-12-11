package com.android.launcher66;

import android.graphics.Outline;
import android.view.View;
import android.view.ViewOutlineProvider;

/** Presentation only: no changes to widget geometry, background or touch handling. */
final class WidgetAppearance {
    private static final float RADIUS_DP = 20f;
    private static final float MAX_RADIUS_FRACTION = 0.12f;

    private static final ViewOutlineProvider OUTLINE = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            int w = view.getWidth();
            int h = view.getHeight();
            if (w <= 0 || h <= 0) {
                outline.setEmpty();
                return;
            }
            float radius = Math.min(RADIUS_DP * view.getResources().getDisplayMetrics().density,
                    Math.min(w, h) * MAX_RADIUS_FRACTION);
            outline.setRoundRect(0, 0, w, h, radius);
        }
    };

    private WidgetAppearance() {}

    static void apply(View view) {
        if (view == null) return;
        if (view.getOutlineProvider() != OUTLINE) {
            view.setOutlineProvider(OUTLINE);
            view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (r - l != or - ol || b - t != ob - ot) v.invalidateOutline();
            });
        }
        view.setClipToOutline(true);
        view.invalidateOutline();
    }
}
