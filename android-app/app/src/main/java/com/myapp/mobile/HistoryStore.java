package com.myapp.mobile;


import android.content.Context;
import android.content.SharedPreferences;


import org.json.JSONArray;
import org.json.JSONObject;


import java.util.ArrayList;
import java.util.List;


public final class HistoryStore {


    public static class Sample {


        public long time;


        public double power;


        public double houseLoadW;


        public Sample(
                long time,
                double power,
                double houseLoadW
        ) {

            this.time =
                    time;


            this.power =
                    power;


            this.houseLoadW =
                    houseLoadW;
        }
    }


    private static final String PREF =
            "solar_ai_history";


    private static final String KEY =
            "samples";


    private static final String LAST =
            "last_sample";


    private HistoryStore() {
    }


    public static void add(
            Context context,
            TelemetryData data
    ) {


        if (
                data == null ||
                !data.online
        ) {

            return;
        }


        SharedPreferences pref =
                context.getSharedPreferences(
                        PREF,
                        Context.MODE_PRIVATE
                );


        long last =
                pref.getLong(
                        LAST,
                        0
                );


        long now =
                System.currentTimeMillis();


        if (
                now - last <
                AppConfig.HISTORY_INTERVAL_MS
        ) {

            return;
        }


        List<Sample> samples =
                get(
                        context
                );


        samples.add(
                new Sample(
                        now,
                        data.power,
                        data.houseLoadW
                )
        );


        while (
                samples.size() > 180
        ) {

            samples.remove(
                    0
            );
        }


        JSONArray array =
                new JSONArray();


        try {


            for (
                    Sample sample :
                    samples
            ) {


                JSONObject item =
                        new JSONObject();


                item.put(
                        "t",
                        sample.time
                );


                item.put(
                        "p",
                        sample.power
                );


                item.put(
                        "h",
                        sample.houseLoadW
                );


                array.put(
                        item
                );
            }


        } catch (Exception ignored) {
        }


        pref.edit()
                .putString(
                        KEY,
                        array.toString()
                )
                .putLong(
                        LAST,
                        now
                )
                .apply();
    }


    public static List<Sample> get(
            Context context
    ) {


        List<Sample> samples =
                new ArrayList<>();


        String raw =
                context
                        .getSharedPreferences(
                                PREF,
                                Context.MODE_PRIVATE
                        )
                        .getString(
                                KEY,
                                "[]"
                        );


        try {


            JSONArray array =
                    new JSONArray(
                            raw
                    );


            for (
                    int i = 0;
                    i < array.length();
                    i++
            ) {


                JSONObject item =
                        array.getJSONObject(
                                i
                        );


                samples.add(
                        new Sample(
                                item.optLong(
                                        "t"
                                ),
                                item.optDouble(
                                        "p"
                                ),
                                item.optDouble(
                                        "h"
                                )
                        )
                );
            }


        } catch (Exception ignored) {
        }


        return samples;
    }
}