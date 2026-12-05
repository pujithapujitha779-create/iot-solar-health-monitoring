package com.myapp.mobile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class SettingsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view =
                inflater.inflate(
                        R.layout.fragment_settings,
                        container,
                        false
                );

        TextView version =
                view.findViewById(
                        R.id.tvVersion
                );

        version.setText(
                "Solar Health v" +
                BuildConfig.VERSION_NAME
        );

        MaterialButton system =
                view.findViewById(
                        R.id.btnSystemTheme
                );

        MaterialButton light =
                view.findViewById(
                        R.id.btnLightTheme
                );

        MaterialButton dark =
                view.findViewById(
                        R.id.btnDarkTheme
                );

        MaterialButton about =
                view.findViewById(
                        R.id.btnAbout
                );

        MaterialButton privacy =
                view.findViewById(
                        R.id.btnPrivacy
                );

        MaterialButton requirements =
                view.findViewById(
                        R.id.btnRequirements
                );

        MaterialButton connection =
                view.findViewById(
                        R.id.btnConnection
                );

        system.setOnClickListener(
                v -> ThemeManager.setMode(
                        requireContext(),
                        ThemeManager.MODE_SYSTEM
                )
        );

        light.setOnClickListener(
                v -> ThemeManager.setMode(
                        requireContext(),
                        ThemeManager.MODE_LIGHT
                )
        );

        dark.setOnClickListener(
                v -> ThemeManager.setMode(
                        requireContext(),
                        ThemeManager.MODE_DARK
                )
        );

        about.setOnClickListener(
                v -> showInfo(
                        "About Solar Health",
                        "Solar Health is an Android-based solar panel monitoring and maintenance application. " +
                        "It reads live telemetry from an ESP32 controller, detects observable panel faults, " +
                        "supports automatic SMS alerts, provides servo and cleaning controls, and performs " +
                        "local household energy prediction without Firebase or a cloud account."
                )
        );

        privacy.setOnClickListener(
                v -> showInfo(
                        "Privacy and Local Data",
                        "Solar Health does not use Firebase, cloud authentication or cloud profile storage. " +
                        "Saved alert contacts, AI history, household load settings, theme preference and fault " +
                        "alert timing are stored locally on this Android device. SMS alerts are sent through " +
                        "the phone SIM only after SEND_SMS permission is granted. ESP32 telemetry is read from " +
                        "the local SolarHealth network at 192.168.4.1."
                )
        );

        requirements.setOnClickListener(
                v -> showInfo(
                        "System Requirements",
                        "Android 8.0 or newer is recommended. For live monitoring and control, connect the phone " +
                        "to the SolarHealth ESP32 Wi-Fi network. For automatic fault alerts, use an Android phone " +
                        "with SMS capability, an active SIM and SEND_SMS permission. The ESP32 must provide the " +
                        "/api/data endpoint and the configured control endpoints."
                )
        );

        connection.setOnClickListener(
                v -> {
                    TelemetryData latest =
                            Esp32Repository
                                    .get()
                                    .latest();

                    String state =
                            latest != null &&
                            latest.online
                                    ? "ONLINE"
                                    : "OFFLINE";

                    showInfo(
                            "ESP32 Connection",
                            "Base URL: http://192.168.4.1\n\n" +
                            "Current app state: " +
                            state +
                            "\n\nExpected telemetry endpoint: /api/data\n" +
                            "The phone must be connected to the SolarHealth ESP32 Wi-Fi network for live data and control."
                    );
                }
        );

        UiMotion.enter(
                view.findViewById(
                        R.id.settingsRoot
                )
        );

        return view;
    }

    private void showInfo(
            String title,
            String message
    ) {

        new MaterialAlertDialogBuilder(
                requireContext()
        )
        .setTitle(
                title
        )
        .setMessage(
                message
        )
        .setPositiveButton(
                "CLOSE",
                null
        )
        .show();
    }
}