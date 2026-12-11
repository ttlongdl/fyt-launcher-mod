package com.syu.util;

import android.os.Build;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Experimental FYT Android 10 pane styling; never changes display or input geometry. */
final class PipAppearance {
    private static final String TAG = "PipAppearance";
    private static final float RADIUS_DP = 30f;
    private static final float MAX_RADIUS_FRACTION = 0.25f;

    private PipAppearance() {}

    static void install(View activityView) {
        if (Build.VERSION.SDK_INT != 29) return;
        try {
            SurfaceView surface = WindowHostActivityView.findSurfaceView(activityView);
            if (surface == null) {
                Log.w(TAG, "No SurfaceView; leaving pane unchanged");
                return;
            }
            new Binding(surface).install();
        } catch (Throwable t) {
            Log.w(TAG, "Cannot install pane styling", t);
        }
    }

    private static final class Binding implements SurfaceHolder.Callback,
            View.OnLayoutChangeListener, View.OnAttachStateChangeListener {
        private final SurfaceView view;
        private final Runnable refresh = this::apply;
        private Method viewRadius;
        private boolean disabled;
        private boolean logged;

        Binding(SurfaceView view) {
            this.view = view;
            try {
                viewRadius = SurfaceView.class.getDeclaredMethod("setCornerRadius", float.class);
                viewRadius.setAccessible(true);
            } catch (Throwable ignored) {
                viewRadius = null;
            }
        }

        void install() {
            view.getHolder().addCallback(this);
            view.addOnLayoutChangeListener(this);
            view.addOnAttachStateChangeListener(this);
            schedule();
        }

        private void schedule() {
            if (disabled) return;
            view.removeCallbacks(refresh);
            if (view.isAttachedToWindow()) view.post(refresh);
        }

        private void apply() {
            if (disabled || !view.isAttachedToWindow()) return;
            int w = view.getWidth(), h = view.getHeight();
            if (w <= 0 || h <= 0) return;
            float radius = Math.min(RADIUS_DP * view.getResources().getDisplayMetrics().density,
                    Math.min(w, h) * MAX_RADIUS_FRACTION);
            try {
                // Framework path also rounds the punched hole in the host window, if supported.
                if (viewRadius != null) {
                    try {
                        viewRadius.invoke(view, radius);
                        view.invalidate();
                    } catch (Throwable e) {
                        Log.w(TAG, "SurfaceView radius API failed", e);
                        viewRadius = null;
                    }
                }
                if (view.getHolder().getSurface() == null
                        || !view.getHolder().getSurface().isValid()) return;

                // Apply the radius to the actual surface as well, since some Q implementations
                // only propagate a changed View radius during the next surface geometry update.
                // Do not change crop, parent, layer, alpha or buffer size.
                boolean transactionApplied = applySurfaceRadius(view, radius);
                if (!transactionApplied && viewRadius == null) {
                    disabled = true;
                    Log.w(TAG, "No supported radius API; leaving pane unchanged");
                    return;
                }
                if (!logged) {
                    logged = true;
                    Log.i(TAG, "radiusPx=" + radius + " view=" + (viewRadius != null)
                            + " transaction=" + transactionApplied);
                }
            } catch (Throwable t) {
                disabled = true;
                Log.w(TAG, "Pane styling disabled after failure", t);
            }
        }

        @Override public void surfaceCreated(SurfaceHolder holder) {
            logged = false;
            schedule();
        }
        @Override public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            schedule();
        }
        @Override public void surfaceDestroyed(SurfaceHolder holder) {
            view.removeCallbacks(refresh);
        }
        @Override public void onLayoutChange(View v, int l, int t, int r, int b,
                int ol, int ot, int or, int ob) {
            if (r - l != or - ol || b - t != ob - ot) schedule();
        }
        @Override public void onViewAttachedToWindow(View v) { schedule(); }
        @Override public void onViewDetachedFromWindow(View v) { view.removeCallbacks(refresh); }
    }

    private static boolean applySurfaceRadius(SurfaceView view, float radius) {
        Object tx = null;
        try {
            Class<?> scClass = Class.forName("android.view.SurfaceControl");
            Object sc = null;
            try {
                Method getter = SurfaceView.class.getDeclaredMethod("getSurfaceControl");
                getter.setAccessible(true);
                sc = getter.invoke(view);
            } catch (Throwable ignored) {}
            if (!scClass.isInstance(sc)) {
                Field field = SurfaceView.class.getDeclaredField("mSurfaceControl");
                field.setAccessible(true);
                sc = field.get(view);
            }
            if (!scClass.isInstance(sc)) return false;
            if (!Boolean.TRUE.equals(scClass.getMethod("isValid").invoke(sc))) return false;
            Class<?> txClass = Class.forName("android.view.SurfaceControl$Transaction");
            tx = txClass.getDeclaredConstructor().newInstance();
            txClass.getMethod("setCornerRadius", scClass, float.class).invoke(tx, sc, radius);
            txClass.getMethod("apply").invoke(tx);
            return true;
        } catch (Throwable t) {
            Log.d(TAG, "Surface transaction radius unavailable: " + t);
            return false;
        } finally {
            if (tx instanceof AutoCloseable) {
                try { ((AutoCloseable) tx).close(); } catch (Throwable ignored) {}
            }
        }
    }
}
