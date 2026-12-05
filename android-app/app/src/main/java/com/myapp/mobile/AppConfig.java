package com.myapp.mobile;


public final class AppConfig {


    public static final String ESP32_BASE_URL =
            "http://192.168.4.1";


    public static final long POLL_MS =
            1500;


    public static final long HISTORY_INTERVAL_MS =
            30000;


    public static final long SMS_COOLDOWN_MS =
            15 * 60 * 1000L;


    /*
     * Fault thresholds.
     * Tune these values for your actual solar panel.
     */

    public static final double MIN_DAY_LIGHT_PERCENT =
            35.0;


    public static final double PANEL_LOW_VOLTAGE =
            3.0;


    public static final double PANEL_HIGH_VOLTAGE =
            24.5;


    public static final double MIN_OUTPUT_CURRENT =
            0.04;


    public static final double CRITICAL_DUST_PERCENT =
            85.0;


    public static final double LDR_IMBALANCE_PERCENT =
            55.0;


    private AppConfig() {
    }
}