package com.myapp.mobile;


import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;


import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;


public class ControlFragment
        extends Fragment
        implements Esp32Repository.Listener {


    private TextView status;


    private TextView servoText;


    private TextView thresholdText;


    private Slider servo;


    private Slider threshold;


    private boolean servoMoving;


    private boolean thresholdMoving;


    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {


        View view =
                inflater.inflate(
                        R.layout.fragment_control,
                        container,
                        false
                );


        status =
                view.findViewById(
                        R.id.tvCommand
                );


        servoText =
                view.findViewById(
                        R.id.tvServo
                );


        thresholdText =
                view.findViewById(
                        R.id.tvThreshold
                );


        servo =
                view.findViewById(
                        R.id.sliderServo
                );


        threshold =
                view.findViewById(
                        R.id.sliderThreshold
                );


        servo.setValueFrom(
                0f
        );


        servo.setValueTo(
                180f
        );


        servo.setStepSize(
                1f
        );


        servo.setValue(
                90f
        );


        threshold.setValueFrom(
                20f
        );


        threshold.setValueTo(
                95f
        );


        threshold.setStepSize(
                1f
        );


        threshold.setValue(
                55f
        );


        MaterialButton auto =
                view.findViewById(
                        R.id.btnAuto
                );


        MaterialButton manual =
                view.findViewById(
                        R.id.btnManual
                );


        MaterialButton pumpOn =
                view.findViewById(
                        R.id.btnPumpOn
                );


        MaterialButton pumpOff =
                view.findViewById(
                        R.id.btnPumpOff
                );


        MaterialButton clean =
                view.findViewById(
                        R.id.btnClean
                );


        auto.setOnClickListener(
                v -> send(
                        "/api/mode?value=auto",
                        "AUTO mode enabled"
                )
        );


        manual.setOnClickListener(
                v -> send(
                        "/api/mode?value=manual",
                        "MANUAL mode enabled"
                )
        );


        pumpOn.setOnClickListener(
                v -> send(
                        "/api/relay?state=1",
                        "Pump ON"
                )
        );


        pumpOff.setOnClickListener(
                v -> send(
                        "/api/relay?state=0",
                        "Pump OFF"
                )
        );


        clean.setOnClickListener(
                v -> send(
                        "/api/wipe",
                        "Cleaning cycle started"
                )
        );


        servo.addOnChangeListener(
                (slider, value, fromUser) ->

                        servoText.setText(
                                Math.round(value) +
                                "Â deg"
                        )
        );


        servo.addOnSliderTouchListener(
                new Slider.OnSliderTouchListener() {


                    @Override
                    public void onStartTrackingTouch(
                            @NonNull Slider slider
                    ) {

                        servoMoving =
                                true;
                    }


                    @Override
                    public void onStopTrackingTouch(
                            @NonNull Slider slider
                    ) {


                        servoMoving =
                                false;


                        int angle =
                                Math.round(
                                        slider.getValue()
                                );


                        send(
                                "/api/servo?angle=" +
                                angle,
                                "Servo moved to " +
                                angle +
                                "Â deg"
                        );
                    }
                }
        );


        threshold.addOnChangeListener(
                (slider, value, fromUser) ->

                        thresholdText.setText(
                                Math.round(value) +
                                "%"
                        )
        );


        threshold.addOnSliderTouchListener(
                new Slider.OnSliderTouchListener() {


                    @Override
                    public void onStartTrackingTouch(
                            @NonNull Slider slider
                    ) {

                        thresholdMoving =
                                true;
                    }


                    @Override
                    public void onStopTrackingTouch(
                            @NonNull Slider slider
                    ) {


                        thresholdMoving =
                                false;


                        int value =
                                Math.round(
                                        slider.getValue()
                                );


                        send(
                                "/api/threshold?value=" +
                                value,
                                "Threshold set to " +
                                value +
                                "%"
                        );
                    }
                }
        );


        UiMotion.enter(
                view.findViewById(
                        R.id.controlRoot
                )
        );


        return view;
    }


    private void send(
            String path,
            String success
    ) {


        status.setText(
                "Sending..."
        );


        Esp32Repository
                .get()
                .command(
                        path,
                        (ok, message) -> {


                            if (!isAdded()) {

                                return;
                            }


                            status.setText(
                                    ok
                                            ? success
                                            : message
                            );


                            Toast.makeText(
                                    requireContext(),
                                    ok
                                            ? success
                                            : message,
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                );
    }


    @Override
    public void onStart() {


        super.onStart();


        Esp32Repository
                .get()
                .addListener(
                        this
                );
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


    @Override
    public void onTelemetry(
            TelemetryData data
    ) {


        if (
                !data.online ||
                !isAdded()
        ) {

            return;
        }


        if (!servoMoving) {


            float value =
                    Math.max(
                            0,
                            Math.min(
                                    180,
                                    data.servo
                            )
                    );


            servo.setValue(
                    value
            );


            servoText.setText(
                    Math.round(value) +
                    "Â deg"
            );
        }


        if (!thresholdMoving) {


            float value =
                    Math.max(
                            20,
                            Math.min(
                                    95,
                                    data.threshold
                            )
                    );


            threshold.setValue(
                    value
            );


            thresholdText.setText(
                    Math.round(value) +
                    "%"
            );
        }
    }
}