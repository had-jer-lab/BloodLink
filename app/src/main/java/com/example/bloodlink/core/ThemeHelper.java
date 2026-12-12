package com.example.bloodlink.core;

import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeHelper {
    private static final String PREFS = "bloodlink_settings";
    private static final String KEY = "theme";   // system | light | dark

    public static void apply(Context c) {
        AppCompatDelegate.setDefaultNightMode(mode(get(c)));
    }
    public static String get(Context c) {
        return c.getSharedPreferences(PREFS, 0).getString(KEY, "system");
    }
    public static void set(Context c, String v) {
        c.getSharedPreferences(PREFS, 0).edit().putString(KEY, v).apply();
        apply(c);
    }
    private static int mode(String v) {
        switch (v) {
            case "light": return AppCompatDelegate.MODE_NIGHT_NO;
            case "dark":  return AppCompatDelegate.MODE_NIGHT_YES;
            default:      return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }
}