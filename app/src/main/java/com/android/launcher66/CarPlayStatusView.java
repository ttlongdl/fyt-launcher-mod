package com.android.launcher66;

import android.content.Context;
import android.bluetooth.BluetoothAdapter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Typeface;
import android.telephony.TelephonyManager;
import android.util.AttributeSet;
import android.view.View;

/** Compact live radio indicators; no Wi-Fi badge and no background service. */
public final class CarPlayStatusView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int signalLevel = -1;
    private boolean bluetooth;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!isAttachedToWindow()) return;
            if (isShown() && getWindowVisibility() == VISIBLE) {
                refresh();
                invalidate();
            }
            postDelayed(this, 3000);
        }
    };
    public CarPlayStatusView(Context c, AttributeSet a) { super(c,a); }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(tick);
        post(tick);
    }
    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }
    private void refresh() {
        signalLevel = -1;
        bluetooth = false;
        try {
            TelephonyManager tm = (TelephonyManager)getContext().getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null && android.os.Build.VERSION.SDK_INT >= 28) {
                android.telephony.SignalStrength strength = tm.getSignalStrength();
                if (strength != null && tm.getSimState() == TelephonyManager.SIM_STATE_READY)
                    signalLevel = Math.max(0, Math.min(4, strength.getLevel()));
            }
        } catch (RuntimeException ignored) {}
        try {
            BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
            bluetooth = bt != null && bt.isEnabled();
        } catch (RuntimeException ignored) {}
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float density = getResources().getDisplayMetrics().density;
        float s = Math.min(Math.min(getWidth()/64f, getHeight()/30f), density * 0.952f);
        if (s <= 0) return;
        c.save();
        c.translate(getWidth()/2f, getHeight()/2f);
        c.scale(s,s);
        paint.setStyle(Paint.Style.FILL);
        float start = bluetooth ? -19 : -10;
        for (int i = 0; i < 4; i++) {
            paint.setColor(i < signalLevel ? Color.WHITE : 0x55FFFFFF);
            float x = start + i * 5.5f;
            float h = 4 + i * 3.5f;
            c.drawRoundRect(x, 7-h, x+3.5f, 7, 0.9f, 0.9f, paint);
        }
        if (bluetooth) {
            c.save();
            c.translate(16,0);
            paint.setColor(Color.WHITE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            android.graphics.Path p = new android.graphics.Path();
            p.moveTo(-3.5f,-4); p.lineTo(4,4); p.lineTo(0,8); p.lineTo(0,-8);
            p.lineTo(4,-4); p.lineTo(-3.5f,4);
            c.drawPath(p,paint);
            c.restore();
        }
        c.restore();
    }
}
