package com.myapp.mobile;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeManager {

    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;

    private static final String PREF = "solar_ui";
    private static final String KEY = "theme_mode";

    private ThemeManager() {
    }

    public static int getSavedMode(Context context) {
        SharedPreferences pref =
                context.getSharedPreferences(PREF, Context.MODE_PRIVATE);

        return pref.getInt(KEY, MODE_SYSTEM);
    }

    public static void applySavedMode(Context context) {
        applyMode(getSavedMode(context));
    }

    public static void setMode(Context context, int mode) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY, mode)
                .apply();

        applyMode(mode);
    }

    private static void applyMode(int mode) {

        if (mode == MODE_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_NO
            );
            return;
        }

        if (mode == MODE_DARK) {
            AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_YES
            );
            return;
        }

        AppCompatDelegate.setDefaultNightMode(
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        );
    }
}