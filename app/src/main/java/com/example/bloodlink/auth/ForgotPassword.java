package com.example.bloodlink.auth;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.LoginResponse;

import java.util.HashMap;
import java.util.Map;

/** Mot de passe oublie : email -> code recu -> nouveau mot de passe. */
final class ForgotPassword {

    static void start(Context c, String typed) {
        EditText email = field(c, c.getString(R.string.email), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setText(typed);
        new AlertDialog.Builder(c).setTitle(c.getString(R.string.fp_title)).setView(email)
                .setNegativeButton(c.getString(R.string.cancel), null)
                .setPositiveButton(c.getString(R.string.fp_send_code), (d, w) -> {
                    String mail = email.getText().toString().trim().toLowerCase();
                    Map<String, Object> b = new HashMap<>();
                    b.put("email", mail);
                    SupabaseClient.api(c).recover(b).enqueue(new ApiCallback<Void>(c) {
                        @Override public void onSuccess(Void x) { askCode(c, mail); }
                    });
                }).show();
    }

    private static void askCode(Context c, String mail) {
        EditText code = field(c, c.getString(R.string.fp_code_hint), InputType.TYPE_CLASS_NUMBER);
        EditText pass = field(c, c.getString(R.string.fp_new_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(code);
        box.addView(pass);
        AlertDialog dialog = new AlertDialog.Builder(c).setTitle(c.getString(R.string.fp_new_title)).setView(box)
                .setNegativeButton(c.getString(R.string.cancel), null)
                .setPositiveButton(c.getString(R.string.fp_validate), null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String p = pass.getText().toString();
            if (p.length() < 8) { pass.setError(c.getString(R.string.fp_min8)); return; }
            Map<String, Object> b = new HashMap<>();
            b.put("type", "recovery");
            b.put("email", mail);
            b.put("token", code.getText().toString().trim());
            SupabaseClient.api(c).verifyCode(b).enqueue(new ApiCallback<LoginResponse>(c) {
                @Override public void onSuccess(LoginResponse r) {
                    Map<String, Object> body = new HashMap<>();
                    body.put("password", p);
                    SupabaseClient.api(c).setPassword("Bearer " + r.access_token, body).enqueue(new ApiCallback<Void>(c) {
                        @Override public void onSuccess(Void x) {
                            dialog.dismiss();
                            Toast.makeText(c, c.getString(R.string.fp_changed), Toast.LENGTH_LONG).show();
                        }
                    });
                }
                @Override public void onFail(String m) { code.setError(c.getString(R.string.fp_bad_code)); }
            });
        });
    }

    private static EditText field(Context c, String hint, int type) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setInputType(type);
        return e;
    }
}
