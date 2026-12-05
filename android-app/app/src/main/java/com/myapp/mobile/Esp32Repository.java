package com.myapp.mobile;


import android.os.Handler;
import android.os.Looper;


import java.io.BufferedReader;
import java.io.InputStreamReader;


import java.net.HttpURLConnection;
import java.net.URL;


import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class Esp32Repository {


    public interface Listener {


        void onTelemetry(
                TelemetryData data
        );
    }


    public interface CommandCallback {


        void onResult(
                boolean success,
                String message
        );
    }


    private static final Esp32Repository INSTANCE =
            new Esp32Repository();


    private final Handler handler =
            new Handler(
                    Looper.getMainLooper()
            );


    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();


    private final CopyOnWriteArrayList<Listener> listeners =
            new CopyOnWriteArrayList<>();


    private boolean running;


    private int failedCount;


    private TelemetryData lastData =
            TelemetryData.offline();


    private final Runnable poll =
            new Runnable() {


                @Override
                public void run() {


                    if (!running) {

                        return;
                    }


                    loadTelemetry();


                    handler.postDelayed(
                            this,
                            AppConfig.POLL_MS
                    );
                }
            };


    public static Esp32Repository get() {

        return INSTANCE;
    }


    public void addListener(
            Listener listener
    ) {


        if (
                listener != null &&
                !listeners.contains(listener)
        ) {

            listeners.add(
                    listener
            );


            listener.onTelemetry(
                    lastData
            );
        }
    }


    public void removeListener(
            Listener listener
    ) {

        listeners.remove(
                listener
        );
    }


    public void start() {


        if (running) {

            return;
        }


        running =
                true;


        handler.post(
                poll
        );
    }


    public void stop() {


        running =
                false;


        handler.removeCallbacks(
                poll
        );
    }


    public TelemetryData latest() {

        return lastData;
    }


    private void loadTelemetry() {


        executor.execute(
                () -> {


                    HttpURLConnection connection =
                            null;


                    try {


                        URL url =
                                new URL(
                                        AppConfig.ESP32_BASE_URL +
                                        "/api/data"
                                );


                        connection =
                                (HttpURLConnection)
                                        url.openConnection();


                        connection.setConnectTimeout(
                                1800
                        );


                        connection.setReadTimeout(
                                1800
                        );


                        connection.setRequestMethod(
                                "GET"
                        );


                        int code =
                                connection.getResponseCode();


                        if (
                                code < 200 ||
                                code >= 300
                        ) {

                            throw new Exception(
                                    "HTTP " +
                                    code
                            );
                        }


                        BufferedReader reader =
                                new BufferedReader(
                                        new InputStreamReader(
                                                connection.getInputStream()
                                        )
                                );


                        StringBuilder body =
                                new StringBuilder();


                        String line;


                        while (
                                (line = reader.readLine()) != null
                        ) {

                            body.append(
                                    line
                            );
                        }


                        reader.close();


                        TelemetryData data =
                                TelemetryData.fromJson(
                                        body.toString()
                                );


                        failedCount =
                                0;


                        lastData =
                                data;


                        emit(
                                data
                        );


                    } catch (Exception ignored) {


                        failedCount++;


                        if (failedCount >= 3) {


                            TelemetryData offline =
                                    TelemetryData.offline();


                            lastData =
                                    offline;


                            emit(
                                    offline
                            );
                        }


                    } finally {


                        if (connection != null) {

                            connection.disconnect();
                        }
                    }
                }
        );
    }


    private void emit(
            TelemetryData data
    ) {


        handler.post(
                () -> {


                    for (
                            Listener listener :
                            listeners
                    ) {

                        listener.onTelemetry(
                                data
                        );
                    }
                }
        );
    }


    public void command(
            String path,
            CommandCallback callback
    ) {


        executor.execute(
                () -> {


                    HttpURLConnection connection =
                            null;


                    boolean success =
                            false;


                    String message;


                    try {


                        URL url =
                                new URL(
                                        AppConfig.ESP32_BASE_URL +
                                        path
                                );


                        connection =
                                (HttpURLConnection)
                                        url.openConnection();


                        connection.setConnectTimeout(
                                2200
                        );


                        connection.setReadTimeout(
                                2200
                        );


                        connection.setRequestMethod(
                                "GET"
                        );


                        int code =
                                connection.getResponseCode();


                        success =
                                code >= 200 &&
                                code < 300;


                        message =
                                success
                                        ? "Command sent"
                                        : "ESP32 HTTP " + code;


                    } catch (Exception e) {


                        message =
                                "ESP32 unavailable";


                    } finally {


                        if (connection != null) {

                            connection.disconnect();
                        }
                    }


                    final boolean result =
                            success;


                    final String resultMessage =
                            message;


                    handler.post(
                            () -> {


                                if (callback != null) {

                                    callback.onResult(
                                            result,
                                            resultMessage
                                    );
                                }
                            }
                    );
                }
        );
    }
}