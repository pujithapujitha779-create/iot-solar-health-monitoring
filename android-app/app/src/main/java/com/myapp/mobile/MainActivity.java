package com.myapp.mobile;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity
        extends AppCompatActivity
        implements Esp32Repository.Listener {

    private static final int SMS_PERMISSION = 501;

    private boolean hadTelemetry;

    @Override
    protected void onCreate(
            Bundle savedInstanceState
    ) {

        ThemeManager.applySavedMode(
                this
        );

        super.onCreate(
                savedInstanceState
        );

        setContentView(
                R.layout.activity_main
        );

        BottomNavigationView nav =
                findViewById(
                        R.id.bottomNav
                );

        nav.setOnItemSelectedListener(
                item -> {

                    Fragment fragment;

                    int id =
                            item.getItemId();

                    if (id == R.id.navControl) {

                        fragment =
                                new ControlFragment();

                    } else if (id == R.id.navAi) {

                        fragment =
                                new AiFragment();

                    } else if (id == R.id.navContacts) {

                        fragment =
                                new ContactsFragment();

                    } else if (id == R.id.navSettings) {

                        fragment =
                                new SettingsFragment();

                    } else {

                        fragment =
                                new HomeFragment();
                    }

                    getSupportFragmentManager()
                            .beginTransaction()
                            .setCustomAnimations(
                                    android.R.anim.fade_in,
                                    android.R.anim.fade_out
                            )
                            .replace(
                                    R.id.container,
                                    fragment
                            )
                            .commit();

                    return true;
                }
        );

        if (savedInstanceState == null) {

            nav.setSelectedItemId(
                    R.id.navHome
            );
        }
    }

    @Override
    protected void onStart() {

        super.onStart();

        Esp32Repository
                .get()
                .addListener(
                        this
                );

        Esp32Repository
                .get()
                .start();
    }

    @Override
    protected void onStop() {

        Esp32Repository
                .get()
                .removeListener(
                        this
                );

        super.onStop();
    }

    @Override
    public void onTelemetry(
            TelemetryData data
    ) {

        if (data.online) {

            hadTelemetry =
                    true;

            HistoryStore.add(
                    this,
                    data
            );
        }

        if (
                !hadTelemetry &&
                !data.online
        ) {

            return;
        }

        FaultDetector.Result fault =
                FaultDetector.detect(
                        data
                );

        if (!fault.fault) {

            getSharedPreferences(
                    "fault_alert",
                    MODE_PRIVATE
            )
            .edit()
            .putString(
                    "last_fault",
                    ""
            )
            .apply();

            return;
        }

        sendFaultIfRequired(
                fault,
                data
        );
    }

    private void sendFaultIfRequired(
            FaultDetector.Result fault,
            TelemetryData data
    ) {

        if (
                ContactStore.count(
                        this
                ) == 0
        ) {

            return;
        }

        if (
                !SmsAlertManager.hasPermission(
                        this
                )
        ) {

            return;
        }

        long now =
                System.currentTimeMillis();

        String lastFault =
                getSharedPreferences(
                        "fault_alert",
                        MODE_PRIVATE
                )
                .getString(
                        "last_fault",
                        ""
                );

        long lastTime =
                getSharedPreferences(
                        "fault_alert",
                        MODE_PRIVATE
                )
                .getLong(
                        "last_time",
                        0
                );

        boolean sameFault =
                fault.code.equals(
                        lastFault
                );

        if (
                sameFault &&
                now - lastTime <
                AppConfig.SMS_COOLDOWN_MS
        ) {

            return;
        }

        int sent =
                SmsAlertManager.sendFault(
                        this,
                        fault,
                        data
                );

        if (sent > 0) {

            getSharedPreferences(
                    "fault_alert",
                    MODE_PRIVATE
            )
            .edit()
            .putString(
                    "last_fault",
                    fault.code
            )
            .putLong(
                    "last_time",
                    now
            )
            .apply();
        }
    }

    public void requestSmsPermission() {

        if (
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.SEND_SMS
                ) ==
                PackageManager.PERMISSION_GRANTED
        ) {

            Toast.makeText(
                    this,
                    "SMS alerts are already enabled",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        ActivityCompat.requestPermissions(
                this,
                new String[] {
                        Manifest.permission.SEND_SMS
                },
                SMS_PERMISSION
        );
    }

    public void sendTestSms() {

        if (
                !SmsAlertManager.hasPermission(
                        this
                )
        ) {

            requestSmsPermission();

            return;
        }

        int sent =
                SmsAlertManager.sendTest(
                        this
                );

        Toast.makeText(
                this,
                sent > 0
                        ? "Test alert sent to " +
                        sent +
                        " contact(s)"
                        : "Add at least one valid contact",
                Toast.LENGTH_LONG
        ).show();
    }
}