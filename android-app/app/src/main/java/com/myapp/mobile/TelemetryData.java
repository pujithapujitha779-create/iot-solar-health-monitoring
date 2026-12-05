package com.myapp.mobile;


import org.json.JSONObject;


public class TelemetryData {


    public boolean online;


    public long timestamp;


    public double voltage;


    public double current;


    public double power;


    public double dust;


    public double dustDensity;


    public double ldr1;


    public double ldr2;


    public double houseLoadW;


    public int servo = 90;


    public int threshold = 55;


    public boolean relay;


    public boolean cleaning;


    public String mode = "--";


    public static TelemetryData offline() {


        TelemetryData d =
                new TelemetryData();


        d.online =
                false;


        d.timestamp =
                System.currentTimeMillis();


        return d;
    }


    public static TelemetryData fromJson(
            String jsonText
    ) throws Exception {


        JSONObject json =
                new JSONObject(
                        jsonText
                );


        TelemetryData d =
                new TelemetryData();


        d.online =
                true;


        d.timestamp =
                System.currentTimeMillis();


        d.voltage =
                number(
                        json,
                        "voltage",
                        "panelVoltage"
                );


        d.current =
                number(
                        json,
                        "current",
                        "panelCurrent"
                );


        d.power =
                number(
                        json,
                        "power",
                        "panelPower"
                );


        if (
                d.power <= 0 &&
                d.voltage > 0 &&
                d.current > 0
        ) {

            d.power =
                    d.voltage *
                    d.current;
        }


        d.dust =
                percent(
                        number(
                                json,
                                "dust",
                                "dustPercent"
                        )
                );


        d.dustDensity =
                number(
                        json,
                        "dustDensity"
                );


        d.ldr1 =
                percent(
                        number(
                                json,
                                "ldr1",
                                "light1"
                        )
                );


        d.ldr2 =
                percent(
                        number(
                                json,
                                "ldr2",
                                "light2"
                        )
                );


        d.houseLoadW =
                number(
                        json,
                        "houseLoadW",
                        "loadPower",
                        "housePower"
                );


        d.servo =
                integer(
                        json,
                        90,
                        "servo",
                        "servoAngle"
                );


        d.threshold =
                integer(
                        json,
                        55,
                        "threshold"
                );


        d.relay =
                bool(
                        json,
                        "relay"
                );


        d.cleaning =
                bool(
                        json,
                        "cleaning"
                );


        d.mode =
                string(
                        json,
                        "--",
                        "mode"
                );


        return d;
    }


    private static double percent(
            double value
    ) {


        if (value < 0) {

            return 0;
        }


        /*
         * Some ESP32 projects send 0-4095 ADC readings.
         */

        if (value > 100 && value <= 4095) {

            return Math.min(
                    100,
                    value / 4095.0 * 100.0
            );
        }


        return Math.min(
                100,
                value
        );
    }


    private static double number(
            JSONObject json,
            String... names
    ) {


        for (String name : names) {


            if (!json.has(name)) {

                continue;
            }


            try {

                return json.getDouble(
                        name
                );

            } catch (Exception ignored) {
            }
        }


        return 0;
    }


    private static int integer(
            JSONObject json,
            int fallback,
            String... names
    ) {


        for (String name : names) {


            try {

                if (json.has(name)) {

                    return json.getInt(
                            name
                    );
                }

            } catch (Exception ignored) {
            }
        }


        return fallback;
    }


    private static boolean bool(
            JSONObject json,
            String name
    ) {


        try {

            return json.optBoolean(
                    name,
                    false
            );

        } catch (Exception ignored) {

            return false;
        }
    }


    private static String string(
            JSONObject json,
            String fallback,
            String name
    ) {


        try {

            return json.optString(
                    name,
                    fallback
            );

        } catch (Exception ignored) {

            return fallback;
        }
    }
}