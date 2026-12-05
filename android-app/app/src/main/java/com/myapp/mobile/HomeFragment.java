package com.myapp.mobile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Locale;

public class HomeFragment
        extends Fragment
        implements Esp32Repository.Listener {

    private TextView online;
    private TextView fault;
    private TextView power;
    private TextView voltage;
    private TextView current;
    private TextView dust;
    private TextView ldr;
    private TextView mode;
    private TextView sms;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view =
                inflater.inflate(
                        R.layout.fragment_home,
                        container,
                        false
                );

        online =
                view.findViewById(
                        R.id.tvOnline
                );

        fault =
                view.findViewById(
                        R.id.tvFault
                );

        power =
                view.findViewById(
                        R.id.tvPower
                );

        voltage =
                view.findViewById(
                        R.id.tvVoltage
                );

        current =
                view.findViewById(
                        R.id.tvCurrent
                );

        dust =
                view.findViewById(
                        R.id.tvDust
                );

        ldr =
                view.findViewById(
                        R.id.tvLdr
                );

        mode =
                view.findViewById(
                        R.id.tvMode
                );

        sms =
                view.findViewById(
                        R.id.tvSms
                );

        UiMotion.enter(
                view.findViewById(
                        R.id.homeRoot
                )
        );

        updateSmsStatus();

        return view;
    }

    @Override
    public void onStart() {

        super.onStart();

        Esp32Repository
                .get()
                .addListener(
                        this
                );

        updateSmsStatus();
    }

    @Override
    public void onStop() {

        Esp32Repository
                .get()
                .removeListener(
                        this
                );

        super.onStop();
    }

    private void updateSmsStatus() {

        if (!isAdded() || sms == null) {
            return;
        }

        int count =
                ContactStore.count(
                        requireContext()
                );

        sms.setText(
                "SMS alerts: " +
                count +
                " contact(s)"
        );
    }

    @Override
    public void onTelemetry(
            TelemetryData data
    ) {

        if (
                !isAdded() ||
                getContext() == null
        ) {
            return;
        }

        if (data == null) {

            showOffline(
                    "No telemetry received"
            );

            return;
        }

        if (!data.online) {

            showOffline(
                    "Connect the phone to the SolarHealth ESP32 Wi-Fi network"
            );

            return;
        }

        online.setText(
                "ESP32 ONLINE"
        );

        online.setTextColor(
                requireContext()
                        .getColor(
                                R.color.green
                        )
        );

        FaultDetector.Result result =
                FaultDetector.detect(
                        data
                );

        if (
                result != null &&
                result.fault
        ) {

            fault.setText(
                    "FAULT: " +
                    result.title +
                    "\n" +
                    result.message
            );

            fault.setTextColor(
                    requireContext()
                            .getColor(
                                    R.color.red
                            )
            );

        } else {

            fault.setText(
                    "No solar fault detected"
            );

            fault.setTextColor(
                    requireContext()
                            .getColor(
                                    R.color.green
                            )
            );
        }

        power.setText(
                String.format(
                        Locale.US,
                        "POWER\n%.1f W",
                        data.power
                )
        );

        voltage.setText(
                String.format(
                        Locale.US,
                        "VOLTAGE\n%.2f V",
                        data.voltage
                )
        );

        current.setText(
                String.format(
                        Locale.US,
                        "CURRENT\n%.2f A",
                        data.current
                )
        );

        dust.setText(
                String.format(
                        Locale.US,
                        "DUST\n%.0f %%",
                        data.dust
                )
        );

        ldr.setText(
                String.format(
                        Locale.US,
                        "Light sensors: %.0f%% / %.0f%%",
                        data.ldr1,
                        data.ldr2
                )
        );

        String modeValue =
                data.mode == null ||
                data.mode.trim().isEmpty()

                        ? "--"

                        :
                        data.mode.toUpperCase(
                                Locale.US
                        );

        mode.setText(
                "Mode: " +
                modeValue
        );

        updateSmsStatus();
    }

    private void showOffline(
            String message
    ) {

        if (
                !isAdded() ||
                online == null ||
                fault == null
        ) {
            return;
        }

        online.setText(
                "ESP32 OFFLINE"
        );

        online.setTextColor(
                requireContext()
                        .getColor(
                                R.color.red
                        )
        );

        fault.setText(
                message
        );

        fault.setTextColor(
                requireContext()
                        .getColor(
                                R.color.text2
                        )
        );
    }
}