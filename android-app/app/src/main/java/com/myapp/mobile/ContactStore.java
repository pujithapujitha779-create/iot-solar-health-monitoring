package com.myapp.mobile;


import android.content.Context;
import android.content.SharedPreferences;


import org.json.JSONArray;
import org.json.JSONObject;


import java.util.ArrayList;
import java.util.List;


public final class ContactStore {


    public static class Contact {


        public String name;


        public String phone;


        public Contact(
                String name,
                String phone
        ) {

            this.name =
                    name;


            this.phone =
                    phone;
        }
    }


    private static final String PREF =
            "solar_contacts";


    private static final String KEY =
            "contacts";


    private ContactStore() {
    }


    public static List<Contact> get(
            Context context
    ) {


        List<Contact> contacts =
                new ArrayList<>();


        SharedPreferences pref =
                context.getSharedPreferences(
                        PREF,
                        Context.MODE_PRIVATE
                );


        String raw =
                pref.getString(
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


                contacts.add(
                        new Contact(
                                item.optString(
                                        "name",
                                        "Contact"
                                ),
                                item.optString(
                                        "phone",
                                        ""
                                )
                        )
                );
            }


        } catch (Exception ignored) {
        }


        return contacts;
    }


    public static void add(
            Context context,
            String name,
            String phone
    ) {


        List<Contact> contacts =
                get(
                        context
                );


        contacts.add(
                new Contact(
                        name,
                        normalizePhone(
                                phone
                        )
                )
        );


        save(
                context,
                contacts
        );
    }


    public static void remove(
            Context context,
            int index
    ) {


        List<Contact> contacts =
                get(
                        context
                );


        if (
                index >= 0 &&
                index < contacts.size()
        ) {


            contacts.remove(
                    index
            );


            save(
                    context,
                    contacts
            );
        }
    }


    public static int count(
            Context context
    ) {

        return get(
                context
        ).size();
    }


    private static void save(
            Context context,
            List<Contact> contacts
    ) {


        JSONArray array =
                new JSONArray();


        try {


            for (
                    Contact contact :
                    contacts
            ) {


                JSONObject item =
                        new JSONObject();


                item.put(
                        "name",
                        contact.name
                );


                item.put(
                        "phone",
                        contact.phone
                );


                array.put(
                        item
                );
            }


        } catch (Exception ignored) {
        }


        context.getSharedPreferences(
                PREF,
                Context.MODE_PRIVATE
        )
        .edit()
        .putString(
                KEY,
                array.toString()
        )
        .apply();
    }


    public static String normalizePhone(
            String phone
    ) {


        if (phone == null) {

            return "";
        }


        String cleaned =
                phone
                        .replace(
                                " ",
                                ""
                        )
                        .replace(
                                "-",
                                ""
                        )
                        .replace(
                                "(",
                                ""
                        )
                        .replace(
                                ")",
                                ""
                        );


        /*
         * Convenience for Indian 10-digit numbers.
         */

        if (
                cleaned.matches(
                        "\\d{10}"
                )
        ) {

            return "+91" +
                    cleaned;
        }


        return cleaned;
    }
}