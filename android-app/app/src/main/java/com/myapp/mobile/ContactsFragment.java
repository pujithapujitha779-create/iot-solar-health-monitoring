package com.myapp.mobile;


import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;


import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;


import java.util.List;


public class ContactsFragment
        extends Fragment {


    private TextInputEditText name;


    private TextInputEditText phone;


    private LinearLayout list;


    private TextView status;


    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {


        View view =
                inflater.inflate(
                        R.layout.fragment_contacts,
                        container,
                        false
                );


        name =
                view.findViewById(
                        R.id.etName
                );


        phone =
                view.findViewById(
                        R.id.etPhone
                );


        list =
                view.findViewById(
                        R.id.contactList
                );


        status =
                view.findViewById(
                        R.id.tvStatus
                );


        MaterialButton add =
                view.findViewById(
                        R.id.btnAdd
                );


        MaterialButton permission =
                view.findViewById(
                        R.id.btnPermission
                );


        MaterialButton test =
                view.findViewById(
                        R.id.btnTest
                );


        add.setOnClickListener(
                v -> addContact()
        );


        permission.setOnClickListener(
                v -> {


                    if (
                            requireActivity()
                            instanceof MainActivity
                    ) {


                        (
                                (MainActivity)
                                requireActivity()
                        )
                        .requestSmsPermission();
                    }
                }
        );


        test.setOnClickListener(
                v -> {


                    if (
                            requireActivity()
                            instanceof MainActivity
                    ) {


                        (
                                (MainActivity)
                                requireActivity()
                        )
                        .sendTestSms();
                    }
                }
        );


        UiMotion.enter(
                view.findViewById(
                        R.id.contactRoot
                )
        );


        render();


        return view;
    }


    private void addContact() {


        String n =
                name.getText() == null

                        ? ""

                        :
                        name.getText()
                                .toString()
                                .trim();


        String p =
                phone.getText() == null

                        ? ""

                        :
                        phone.getText()
                                .toString()
                                .trim();


        if (n.isEmpty()) {


            n =
                    "Emergency Contact";
        }


        String normalized =
                ContactStore.normalizePhone(
                        p
                );


        if (
                normalized.length() < 8
        ) {


            Toast.makeText(
                    requireContext(),
                    "Enter a valid phone number",
                    Toast.LENGTH_SHORT
            ).show();


            return;
        }


        ContactStore.add(
                requireContext(),
                n,
                normalized
        );


        name.setText(
                ""
        );


        phone.setText(
                ""
        );


        render();


        Toast.makeText(
                requireContext(),
                "Contact added",
                Toast.LENGTH_SHORT
        ).show();
    }


    private void render() {


        list.removeAllViews();


        List<ContactStore.Contact> contacts =
                ContactStore.get(
                        requireContext()
                );


        status.setText(
                contacts.isEmpty()

                        ? "No alert contacts added"

                        :
                        contacts.size() +
                        " alert contact(s)"
        );


        for (
                int i = 0;
                i < contacts.size();
                i++
        ) {


            final int index =
                    i;


            ContactStore.Contact contact =
                    contacts.get(
                            i
                    );


            MaterialCardView card =
                    new MaterialCardView(
                            requireContext()
                    );


            card.setCardBackgroundColor(
                    requireContext()
                            .getColor(
                                    R.color.surface_card
                            )
            );


            card.setRadius(
                    22f
            );


            LinearLayout row =
                    new LinearLayout(
                            requireContext()
                    );


            row.setOrientation(
                    LinearLayout.HORIZONTAL
            );


            row.setPadding(
                    28,
                    24,
                    20,
                    24
            );


            TextView info =
                    new TextView(
                            requireContext()
                    );


            info.setText(
                    contact.name +
                    "\n" +
                    contact.phone
            );


            info.setTextColor(
                    requireContext()
                            .getColor(
                                    R.color.text
                            )
            );


            info.setTextSize(
                    16
            );


            LinearLayout.LayoutParams infoParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1
                    );


            row.addView(
                    info,
                    infoParams
            );


            MaterialButton delete =
                    new MaterialButton(
                            requireContext()
                    );


            delete.setText(
                    "DELETE"
            );


            delete.setOnClickListener(
                    v -> {


                        ContactStore.remove(
                                requireContext(),
                                index
                        );


                        render();
                    }
            );


            row.addView(
                    delete
            );


            card.addView(
                    row
            );


            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );


            cardParams.topMargin =
                    12;


            list.addView(
                    card,
                    cardParams
            );
        }
    }
}