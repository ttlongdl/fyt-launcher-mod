package com.android.launcher66;

import android.content.Context;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.android.launcher66.settings.Keys;
import java.util.Locale;

/** Live local GPS readout. One listener per attached Drive Info host, no service or network. */
final class DriveInfoController implements LocationListener, View.OnAttachStateChangeListener {
    private final View host;
    private final boolean nativeWidget;
    private final LocationManager manager;
    private boolean listening, disposed;
    private Location fix;
    private String status = "GPS waiting";
    private final Runnable tick = this::refresh;

    DriveInfoController(View host) { this(host, false); }

    static void attachNative(View view) {
        Object existing = view.getTag(R.id.drive_info_root);
        if (existing instanceof DriveInfoController) {
            ((DriveInfoController) existing).refresh();
            return;
        }
        DriveInfoController controller = new DriveInfoController(view, true);
        view.setTag(R.id.drive_info_root, controller);
        controller.refresh();
    }

    private DriveInfoController(View host, boolean nativeWidget) {
        this.host = host;
        this.nativeWidget = nativeWidget;
        manager = (LocationManager) host.getContext().getSystemService(Context.LOCATION_SERVICE);
        host.addOnAttachStateChangeListener(this);
    }

    void refresh() {
        host.removeCallbacks(tick);
        if (disposed || !host.isAttachedToWindow()) return;
        boolean visible = host.isShown() && host.getWindowVisibility() == View.VISIBLE
                && host.getWindowToken() != null;
        if (!visible) {
            stop();
        } else {
            if (!listening) start();
            render();
        }
        host.postDelayed(tick, 1000L);
    }

    private void start() {
        if (manager == null) { status = "GPS unavailable"; return; }
        try {
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                status = "GPS off"; return;
            }
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f,
                    this, Looper.getMainLooper());
            listening = true;
            status = "GPS waiting";
        } catch (SecurityException e) {
            status = "GPS permission required";
        } catch (RuntimeException e) {
            status = "GPS unavailable";
        }
    }

    private void stop() {
        if (listening && manager != null) {
            try { manager.removeUpdates(this); } catch (RuntimeException ignored) {}
        }
        listening = false;
        fix = null;
        status = "GPS waiting";
    }

    void dispose() {
        disposed = true;
        host.removeCallbacks(tick);
        host.removeOnAttachStateChangeListener(this);
        stop();
    }

    @Override public void onViewAttachedToWindow(View v) { refresh(); }
    @Override public void onViewDetachedFromWindow(View v) {
        host.removeCallbacks(tick);
        stop();
    }
    @Override public void onLocationChanged(Location location) {
        if (!listening || disposed) return;
        fix = location;
        render();
    }
    @Override public void onProviderDisabled(String provider) {
        fix = null; status = "GPS off"; render();
    }
    @Override public void onProviderEnabled(String provider) { status = "GPS waiting"; }
    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}

    private void render() {
        if (disposed) return;
        // Native CellLayout replaces the root ID with its generated child ID.
        View root = nativeWidget ? host : host.findViewById(R.id.drive_info_root);
        if (root == null) return;
        android.content.SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(host.getContext());
        String bg = prefs.getString(Keys.WIDGETS_SELECTED_BACKGROUND, "bg_custom");
        if (!nativeWidget && !bg.equals(root.getTag())) {
            int res = 0;
            try { res = R.drawable.class.getDeclaredField(bg).getInt(null); }
            catch (Exception ignored) {}
            root.setBackgroundResource(res != 0 ? res : R.drawable.bg_custom);
            root.setTag(bg);
        }
        boolean fresh = fix != null && SystemClock.elapsedRealtimeNanos() >= fix.getElapsedRealtimeNanos()
                && SystemClock.elapsedRealtimeNanos() - fix.getElapsedRealtimeNanos() <= 10000000000L;
        float rawKmh = fresh && fix.hasSpeed() ? Math.max(0f, fix.getSpeed() * 3.6f) : Float.NaN;
        // Calibrate the displayed integer speed against the vehicle cluster.
        // Keep the original GPS speed for all other calculations.
        int roundedKmh = Math.round(rawKmh);
        int offsetKmh = roundedKmh >= 31 ? 4 : roundedKmh >= 16 ? 3 : 0;
        String speed = Float.isNaN(rawKmh) ? "—" : String.valueOf(roundedKmh + offsetKmh);
        String altitude = fresh && fix.hasAltitude() ? String.format(Locale.US, "%.0f m", fix.getAltitude()) : "—";
        String heading = "—";
        if (fresh && fix.hasBearing() && fix.hasSpeed() && fix.getSpeed() >= 1f) {
            String[] dirs = {"N","NE","E","SE","S","SW","W","NW"};
            heading = dirs[Math.floorMod(Math.round(fix.getBearing() / 45f), 8)];
        }
        int color = prefs.getBoolean(Keys.BLACK_WIDGETS, false) ? Color.BLACK : Color.WHITE;
        set(root, R.id.drive_title, "DRIVE", color);
        set(root, R.id.drive_speed, speed, color);
        set(root, R.id.drive_unit, "km/h", color);
        set(root, R.id.drive_altitude, "Độ cao  " + altitude, color);
        set(root, R.id.drive_heading, "Hướng  " + heading, color);
        set(root, R.id.drive_status, fresh ? "GPS connected" : (fix != null ? "GPS signal lost" : status),
                fresh ? 0xff86e4a5 : color);
    }

    private static void set(View root, int id, String value, int color) {
        TextView text = root.findViewById(id);
        if (text == null) return;
        if (!value.contentEquals(text.getText())) text.setText(value);
        if (text.getCurrentTextColor() != color) text.setTextColor(color);
    }
}
