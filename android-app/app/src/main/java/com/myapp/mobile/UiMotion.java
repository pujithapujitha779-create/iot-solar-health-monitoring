package com.myapp.mobile;


import android.view.View;


public final class UiMotion {


    private UiMotion() {
    }


    public static void enter(
            View view
    ) {


        if (view == null) {

            return;
        }


        view.setAlpha(
                0f
        );


        view.setTranslationY(
                28f
        );


        view.animate()
                .alpha(
                        1f
                )
                .translationY(
                        0f
                )
                .setDuration(
                        420
                )
                .start();
    }
}