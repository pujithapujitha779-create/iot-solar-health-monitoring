package com.myapp.mobile;


import android.content.Context;


import java.util.List;


public final class EnergyPredictor {


    public static class Prediction {


        public String model;


        public double predictedPowerW;


        public double nextHourSolarKWh;


        public double nextHourHouseKWh;


        public double dailyHouseKWh;


        public double solarCoverage;


        public String trend;


        public String recommendation;
    }


    private EnergyPredictor() {
    }


    public static void saveManualLoad(
            Context context,
            double watts
    ) {


        context.getSharedPreferences(
                "solar_ai",
                Context.MODE_PRIVATE
        )
        .edit()
        .putFloat(
                "house_load_w",
                (float) watts
        )
        .apply();
    }


    public static double manualLoad(
            Context context
    ) {


        return context.getSharedPreferences(
                "solar_ai",
                Context.MODE_PRIVATE
        )
        .getFloat(
                "house_load_w",
                600f
        );
    }


    public static Prediction predict(
            Context context,
            TelemetryData latest
    ) {


        List<HistoryStore.Sample> samples =
                HistoryStore.get(
                        context
                );


        Prediction p =
                new Prediction();


        p.model =
                "Adaptive EWMA + Linear Trend";


        double latestPower =
                latest == null
                        ? 0
                        : latest.power;


        if (samples.isEmpty()) {


            p.predictedPowerW =
                    latestPower;


            p.trend =
                    "Learning";


        } else {


            int start =
                    Math.max(
                            0,
                            samples.size() - 40
                    );


            double weighted =
                    0;


            double totalWeight =
                    0;


            int weight =
                    1;


            for (
                    int i = start;
                    i < samples.size();
                    i++
            ) {


                weighted +=
                        samples.get(i).power *
                        weight;


                totalWeight +=
                        weight;


                weight++;
            }


            double ewma =
                    totalWeight > 0
                            ? weighted /
                            totalWeight
                            : latestPower;


            /*
             * Linear regression over sample index.
             */

            int n =
                    samples.size() -
                    start;


            double sumX =
                    0;


            double sumY =
                    0;


            double sumXY =
                    0;


            double sumXX =
                    0;


            for (
                    int i = 0;
                    i < n;
                    i++
            ) {


                double x =
                        i;


                double y =
                        samples
                                .get(
                                        start + i
                                )
                                .power;


                sumX +=
                        x;


                sumY +=
                        y;


                sumXY +=
                        x * y;


                sumXX +=
                        x * x;
            }


            double denominator =
                    n * sumXX -
                    sumX * sumX;


            double slope =
                    denominator == 0
                            ? 0
                            :
                            (
                                    n * sumXY -
                                    sumX * sumY
                            )
                            /
                            denominator;


            double futureTrend =
                    slope * 5.0;


            double prediction =
                    ewma +
                    futureTrend;


            double cap =
                    Math.max(
                            10,
                            ewma * 1.45
                    );


            p.predictedPowerW =
                    Math.max(
                            0,
                            Math.min(
                                    prediction,
                                    cap
                            )
                    );


            double trendRatio =
                    ewma <= 1
                            ? 0
                            :
                            slope /
                            ewma *
                            100.0;


            if (trendRatio > 1.5) {


                p.trend =
                        "Increasing";


            } else if (trendRatio < -1.5) {


                p.trend =
                        "Decreasing";


            } else {


                p.trend =
                        "Stable";
            }
        }


        double houseLoad =
                latest != null &&
                latest.houseLoadW > 0

                        ? latest.houseLoadW

                        : manualLoad(
                                context
                        );


        p.nextHourSolarKWh =
                p.predictedPowerW /
                1000.0;


        p.nextHourHouseKWh =
                houseLoad /
                1000.0;


        p.dailyHouseKWh =
                houseLoad *
                24.0 /
                1000.0;


        p.solarCoverage =
                houseLoad <= 0

                        ? 0

                        :
                        Math.min(
                                100,
                                p.predictedPowerW /
                                houseLoad *
                                100.0
                        );


        if (p.solarCoverage >= 90) {


            p.recommendation =
                    "Solar generation is expected to cover almost the complete current household demand. This is a good period to operate flexible loads such as charging, pumping or washing.";


        } else if (p.solarCoverage >= 60) {


            p.recommendation =
                    "Solar can support most of the present household load. Keep high-power appliances staggered to reduce grid dependency.";


        } else if (p.solarCoverage >= 30) {


            p.recommendation =
                    "Solar contribution is moderate. Prioritize essential loads on solar and shift heavy appliances to a higher-generation period.";


        } else {


            p.recommendation =
                    "Predicted solar contribution is low compared with household demand. Grid or battery support will be required; avoid unnecessary high-power loads.";
        }


        if (
                latest != null &&
                latest.dust >= 70
        ) {


            p.recommendation +=
                    " Panel soiling is also high, so cleaning may improve generation.";
        }


        return p;
    }
}