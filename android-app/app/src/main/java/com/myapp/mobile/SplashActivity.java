package com.myapp.mobile;


import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;


import androidx.appcompat.app.AppCompatActivity;


public class SplashActivity
        extends AppCompatActivity {


    @Override
    protected void onCreate(
            Bundle savedInstanceState
    ) {


        ThemeManager.applySavedMode(this);

        super.onCreate(
                savedInstanceState
        );


        setContentView(
                R.layout.activity_splash
        );


        View logo =
                findViewById(
                        R.id.logo
                );


        logo.setAlpha(
                0f
        );


        logo.setScaleX(
                0.7f
        );


        logo.setScaleY(
                0.7f
        );


        logo.animate()
                .alpha(
                        1f
                )
                .scaleX(
                        1f
                )
                .scaleY(
                        1f
                )
                .rotation(
                        360f
                )
                .setDuration(
                        1100
                )
                .start();


        new Handler(
                Looper.getMainLooper()
        )
        .postDelayed(
                () -> {


                    startActivity(
                            new Intent(
                                    this,
                                    MainActivity.class
                            )
                    );


                    finish();


                },
                1450
        );
    }
}