package com.myapp.mobile;


import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;


import androidx.core.content.ContextCompat;


import java.util.ArrayList;
import java.util.List;
import java.util.Locale;


public final class SmsAlertManager {


    private SmsAlertManager() {
    }


    public static boolean hasPermission(
            Context context
    ) {


        return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED;
    }


    public static int sendFault(
            Context context,
            FaultDetector.Result fault,
            TelemetryData data
    ) {


        String message =
                "SOLAR HEALTH ALERT\n" +
                fault.title +
                "\n" +
                fault.message +
                "\nV=" +
                String.format(
                        Locale.US,
                        "%.2f",
                        data.voltage
                ) +
                "V I=" +
                String.format(
                        Locale.US,
                        "%.2f",
                        data.current
                ) +
                "A P=" +
                String.format(
                        Locale.US,
                        "%.1f",
                        data.power
                ) +
                "W Dust=" +
                String.format(
                        Locale.US,
                        "%.0f",
                        data.dust
                ) +
                "%";


        return sendToAll(
                context,
                message
        );
    }


    public static int sendTest(
            Context context
    ) {


        return sendToAll(
                context,
                "Solar Health test alert. SMS fault notification system is active."
        );
    }


    private static int sendToAll(
            Context context,
            String message
    ) {


        if (!hasPermission(context)) {

            return -1;
        }


        List<ContactStore.Contact> contacts =
                ContactStore.get(
                        context
                );


        SmsManager manager =
                SmsManager.getDefault();


        int sent =
                0;


        for (
                ContactStore.Contact contact :
                contacts
        ) {


            if (
                    contact.phone == null ||
                    contact.phone.trim().isEmpty()
            ) {

                continue;
            }


            try {


                ArrayList<String> parts =
                        manager.divideMessage(
                                message
                        );


                if (parts.size() > 1) {


                    manager.sendMultipartTextMessage(
                            contact.phone,
                            null,
                            parts,
                            null,
                            null
                    );


                } else {


                    manager.sendTextMessage(
                            contact.phone,
                            null,
                            message,
                            null,
                            null
                    );
                }


                sent++;


            } catch (Exception ignored) {
            }
        }


        return sent;
    }
}