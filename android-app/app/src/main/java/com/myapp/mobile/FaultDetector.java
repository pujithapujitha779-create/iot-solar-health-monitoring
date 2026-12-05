package com.myapp.mobile;


import java.util.Locale;


public final class FaultDetector {


    public static class Result {


        public final boolean fault;


        public final String code;


        public final String title;


        public final String message;


        public Result(
                boolean fault,
                String code,
                String title,
                String message
        ) {

            this.fault =
                    fault;


            this.code =
                    code;


            this.title =
                    title;


            this.message =
                    message;
        }
    }


    private FaultDetector() {
    }


    public static Result detect(
            TelemetryData d
    ) {


        if (d == null) {

            return ok();
        }


        if (!d.online) {


            return new Result(
                    true,
                    "COMMUNICATION",
                    "Solar Controller Offline",
                    "Communication with the solar monitoring controller has been lost."
            );
        }


        double light =
                (
                        d.ldr1 +
                        d.ldr2
                ) / 2.0;


        /*
         * Panel voltage collapses even though sufficient light exists.
         */

        if (
                light >= AppConfig.MIN_DAY_LIGHT_PERCENT &&
                d.voltage < AppConfig.PANEL_LOW_VOLTAGE
        ) {


            return new Result(
                    true,
                    "PANEL_VOLTAGE_LOW",
                    "Solar Panel Output Fault",
                    String.format(
                            Locale.US,
                            "Panel voltage is abnormally low (%.2f V) while light level is %.0f%%. Check panel wiring, connector, fuse or panel output.",
                            d.voltage,
                            light
                    )
            );
        }


        /*
         * Voltage is available but practically no current is flowing.
         */

        if (
                light >= AppConfig.MIN_DAY_LIGHT_PERCENT &&
                d.voltage >= 8.0 &&
                d.current < AppConfig.MIN_OUTPUT_CURRENT
        ) {


            return new Result(
                    true,
                    "NO_CURRENT",
                    "Solar Current Fault",
                    String.format(
                            Locale.US,
                            "Voltage is %.2f V but output current is only %.3f A. Check load connection, cable continuity or output circuit.",
                            d.voltage,
                            d.current
                    )
            );
        }


        if (
                d.voltage >
                AppConfig.PANEL_HIGH_VOLTAGE
        ) {


            return new Result(
                    true,
                    "OVERVOLTAGE",
                    "Solar Over-Voltage",
                    String.format(
                            Locale.US,
                            "Panel voltage reached %.2f V, above the configured safe threshold.",
                            d.voltage
                    )
            );
        }


        if (
                d.dust >=
                AppConfig.CRITICAL_DUST_PERCENT
        ) {


            return new Result(
                    true,
                    "DUST_CRITICAL",
                    "Critical Panel Soiling",
                    String.format(
                            Locale.US,
                            "Panel dust level is %.0f%%. Immediate cleaning is recommended.",
                            d.dust
                    )
            );
        }


        double imbalance =
                Math.abs(
                        d.ldr1 -
                        d.ldr2
                );


        if (
                light >= 30 &&
                imbalance >=
                AppConfig.LDR_IMBALANCE_PERCENT
        ) {


            return new Result(
                    true,
                    "LIGHT_IMBALANCE",
                    "Panel Shading / Light Imbalance",
                    String.format(
                            Locale.US,
                            "Light sensor difference is %.0f%%. Partial shading, obstruction or sensor misalignment may be present.",
                            imbalance
                    )
            );
        }


        return ok();
    }


    private static Result ok() {


        return new Result(
                false,
                "NORMAL",
                "System Normal",
                "No solar fault detected."
        );
    }
}