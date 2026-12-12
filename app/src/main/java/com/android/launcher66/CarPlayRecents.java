package com.android.launcher66;

import android.content.Context;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.util.Log;
import android.widget.Toast;
import java.lang.reflect.Method;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/** Send the native Android app-switch key, rather than building a separate task list. */
final class CarPlayRecents {
    private static final String TAG = "CarPlayRecents";
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private CarPlayRecents() {}

    static void open(Context context) {
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            try {
                Object manager = app.getSystemService(Context.INPUT_SERVICE);
                if (manager == null) throw new IllegalStateException("InputManager unavailable");
                Method inject = manager.getClass().getMethod("injectInputEvent", InputEvent.class, int.class);
                long down = SystemClock.uptimeMillis();
                KeyEvent press = new KeyEvent(down, down, KeyEvent.ACTION_DOWN,
                        KeyEvent.KEYCODE_APP_SWITCH, 0, 0, -1, 0,
                        KeyEvent.FLAG_FROM_SYSTEM, InputDevice.SOURCE_KEYBOARD);
                KeyEvent release = KeyEvent.changeAction(press, KeyEvent.ACTION_UP);
                Object acceptedDown = inject.invoke(manager, press, 0);
                Object acceptedUp = inject.invoke(manager, release, 0);
                if (!Boolean.TRUE.equals(acceptedDown) || !Boolean.TRUE.equals(acceptedUp))
                    throw new IllegalStateException("App-switch key rejected");
                Log.i(TAG, "APP_SWITCH key pair accepted");
            } catch (Exception e) {
                Log.w(TAG, "Cannot inject app-switch key", e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                    Toast.makeText(app, "Recent apps unavailable", Toast.LENGTH_SHORT).show());
            }
        });
    }
}
