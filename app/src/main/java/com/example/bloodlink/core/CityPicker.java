package com.example.bloodlink.core;

import android.app.AlertDialog;
import android.widget.EditText;

public final class CityPicker {
    private static final String[] CITIES = {"Tlemcen", "Maghnia", "Remchi", "Ghazaouet", "Sebdou",
            "Sidi Bel Abbès", "Oran", "Alger"};

    public static void bind(EditText field) {
        field.setFocusable(false);
        field.setOnClickListener(v -> new AlertDialog.Builder(v.getContext()).setTitle(v.getContext().getString(com.example.bloodlink.R.string.city))
                .setItems(CITIES, (d, i) -> field.setText(CITIES[i])).show());
    }
}
