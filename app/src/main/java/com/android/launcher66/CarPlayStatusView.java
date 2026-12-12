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
    private String network = "";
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
        network = "";
        bluetooth = false;
        try {
            TelephonyManager tm = (TelephonyManager)getContext().getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null && tm.getDataState() == TelephonyManager.DATA_CONNECTED) {
                int type = tm.getDataNetworkType();
                if (type == TelephonyManager.NETWORK_TYPE_LTE || type == 19) network = "4G";
                else if (type == 20) network = "5G";
                else if (type != TelephonyManager.NETWORK_TYPE_UNKNOWN)
                    network = "DATA";
            }
        } catch (RuntimeException ignored) {}
        try {
            BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
            bluetooth = bt != null && bt.isEnabled();
        } catch (RuntimeException ignored) {}
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float s = Math.min(getWidth()/64f, getHeight()/26f);
        if (s <= 0) return;
        c.save();
        c.translate(getWidth()/2f, getHeight()/2f);
        c.scale(s,s);
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(15);
        paint.setTextAlign(Paint.Align.CENTER);
        if (!network.isEmpty()) c.drawText(network, bluetooth ? -12 : 0, 5, paint);
        if (bluetooth) {
            c.save();
            c.translate(network.isEmpty()?0:19,0);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setStrokeCap(Paint.Cap.ROUND);
            android.graphics.Path p = new android.graphics.Path();
            p.moveTo(-6,-6); p.lineTo(6,6); p.lineTo(0,12); p.lineTo(0,-12);
            p.lineTo(6,-6); p.lineTo(-6,6);
            c.drawPath(p,paint);
            c.restore();
        }
        c.restore();
    }
}
