package com.android.launcher66;

import android.content.SharedPreferences;
import com.android.launcher66.settings.Keys;

/** Use the existing user-layout Left Bar switch as the CarPlay dock switch. */
public final class CarPlayDock {
    public static final int APP_COUNT = 4;
    private CarPlayDock() {}
    public static boolean enabled(SharedPreferences prefs) {
        return prefs != null && prefs.getBoolean(Keys.USER_LAYOUT, false)
                && prefs.getBoolean(Keys.LEFT_BAR, false);
    }
}
