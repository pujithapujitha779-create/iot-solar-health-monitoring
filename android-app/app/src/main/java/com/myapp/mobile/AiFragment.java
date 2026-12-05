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
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;


import java.util.Locale;


public class AiFragment
        extends Fragment
        implements Esp32Repository.Listener {


    private TextInputEditText loadInput;


    private TextView model;


    private TextView solar;


    private TextView house;


    private TextView daily;


    private TextView coverage;


    private TextView trend;


    private TextView recommendation;


    private LinearProgressIndicator progress;


    private TelemetryData latest;


    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {


        View view =
                inflater.inflate(
                        R.layout.fragment_ai,
                        container,
                        false
                );


        loadInput =
                view.findViewById(
                        R.id.etHouseLoad
                );


        model =
                view.findViewById(
                        R.id.tvModel
                );


        solar =
                view.findViewById(
                        R.id.tvSolarHour
                );


        house =
                view.findViewById(
                        R.id.tvHouseHour
                );


        daily =
                view.findViewById(
                        R.id.tvDaily
                );


        coverage =
                view.findViewById(
                        R.id.tvCoverage
                );


        trend =
                view.findViewById(
                        R.id.tvTrend
                );


        recommendation =
                view.findViewById(
                        R.id.tvRecommendation
                );


        progress =
                view.findViewById(
                        R.id.progressCoverage
                );


        loadInput.setText(
                String.format(
                        Locale.US,
                        "%.0f",
                        EnergyPredictor.manualLoad(
                                requireContext()
                        )
                )
        );


        MaterialButton save =
                view.findViewById(
                        R.id.btnSaveLoad
                );


        save.setOnClickListener(
                v -> {


                    try {


                        double watts =
                                Double.parseDouble(
                                        loadInput
                                                .getText()
                                                .toString()
                                                .trim()
                                );


                        if (
                                watts <= 0 ||
                                watts > 20000
                        ) {

                            throw new Exception();
                        }


                        EnergyPredictor.saveManualLoad(
                                requireContext(),
                                watts
                        );


                        Toast.makeText(
                                requireContext(),
                                "Household load updated",
                                Toast.LENGTH_SHORT
                        ).show();


                        updatePrediction();


                    } catch (Exception e) {


                        Toast.makeText(
                                requireContext(),
                                "Enter a valid load in watts",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );


        UiMotion.enter(
                view.findViewById(
                        R.id.aiRoot
                )
        );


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


        latest =
                Esp32Repository
                        .get()
                        .latest();


        updatePrediction();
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


        latest =
                data;


        if (data.online) {


            updatePrediction();
        }
    }


    private void updatePrediction() {


        if (!isAdded()) {

            return;
        }


        EnergyPredictor.Prediction p =
                EnergyPredictor.predict(
                        requireContext(),
                        latest
                );


        model.setText(
                "Model: " +
                p.model
        );


        solar.setText(
                String.format(
                        Locale.US,
                        "Predicted solar next hour: %.3f kWh",
                        p.nextHourSolarKWh
                )
        );


        house.setText(
                String.format(
                        Locale.US,
                        "House consumption next hour: %.3f kWh",
                        p.nextHourHouseKWh
                )
        );


        daily.setText(
                String.format(
                        Locale.US,
                        "Estimated daily household use: %.2f kWh",
                        p.dailyHouseKWh
                )
        );


        coverage.setText(
                String.format(
                        Locale.US,
                        "Solar coverage: %.0f%%",
                        p.solarCoverage
                )
        );


        progress.setProgressCompat(
                (int) Math.round(
                        p.solarCoverage
                ),
                true
        );


        trend.setText(
                "Generation trend: " +
                p.trend
        );


        recommendation.setText(
                p.recommendation
        );
    }
}