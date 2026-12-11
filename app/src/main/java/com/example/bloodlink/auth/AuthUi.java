package com.example.bloodlink.auth;

import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.example.bloodlink.R;

/** Comportements communs : message d'erreur sous le champ, bordure rouge, oeil du mot de passe. */
public final class AuthUi {
    private AuthUi() {}

    public static void error(View field, TextView err, String message) {
        field.setBackgroundResource(R.drawable.auth_bg_input_error);
        err.setText(message);
        err.setVisibility(View.VISIBLE);
    }

    public static void clear(View field, TextView err) {
        field.setBackgroundResource(R.drawable.bg_input);   // fond normal de Dounia
        err.setVisibility(View.GONE);
    }

    /** Efface l'erreur des que l'utilisateur modifie le champ. */
    public static void watch(final EditText field, final TextView err) {
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { clear(field, err); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    /** Oeil : afficher / masquer le mot de passe. */
    public static void bindEye(View eye, final EditText input) {
        eye.setOnClickListener(v -> {
            boolean hidden = input.getTransformationMethod() instanceof PasswordTransformationMethod;
            input.setTransformationMethod(hidden
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            input.setSelection(input.getText().length());
        });
    }

    public static void setBusy(TextView button, boolean busy, String idleLabel, String busyLabel) {
        button.setEnabled(!busy);
        button.setAlpha(busy ? 0.6f : 1f);
        button.setText(busy ? busyLabel : idleLabel);
    }
}
