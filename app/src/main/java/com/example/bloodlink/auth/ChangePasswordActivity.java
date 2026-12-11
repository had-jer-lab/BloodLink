package com.example.bloodlink.auth;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.models.LoginResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Changer le mot de passe : verifie l'ancien (reconnexion) puis envoie le nouveau a Supabase. */
public class ChangePasswordActivity extends AppCompatActivity {
    private EditText etCurrent, etNew, etConfirm;
    private TextView errCurrent, errNew, errConfirm, btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);
        ((TextView) findViewById(R.id.title)).setText("Changer le mot de passe");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        etCurrent = findViewById(R.id.etCurrent); errCurrent = findViewById(R.id.errCurrent);
        etNew = findViewById(R.id.etNew);         errNew = findViewById(R.id.errNew);
        etConfirm = findViewById(R.id.etConfirm); errConfirm = findViewById(R.id.errConfirm);
        btnSave = findViewById(R.id.btnSave);

        AuthUi.watch(etCurrent, errCurrent);
        AuthUi.watch(etNew, errNew);
        AuthUi.watch(etConfirm, errConfirm);
        AuthUi.bindEye(findViewById(R.id.eyeCurrent), etCurrent);
        AuthUi.bindEye(findViewById(R.id.eyeNew), etNew);
        AuthUi.bindEye(findViewById(R.id.eyeConfirm), etConfirm);
        btnSave.setOnClickListener(v -> save());
    }

    private void save() {
        final String current = etCurrent.getText().toString();
        final String newPass = etNew.getText().toString();
        String confirm = etConfirm.getText().toString();
        boolean ok = true;

        if (current.isEmpty()) { AuthUi.error(etCurrent, errCurrent, "Entrez votre mot de passe actuel"); ok = false; }
        if (newPass.isEmpty()) { AuthUi.error(etNew, errNew, "Entrez un nouveau mot de passe"); ok = false; }
        else if (!AuthRules.isStrongPassword(newPass)) { AuthUi.error(etNew, errNew, "8 caractères min., avec au moins une lettre et un chiffre"); ok = false; }
        else if (newPass.equals(current)) { AuthUi.error(etNew, errNew, "Le nouveau mot de passe doit être différent de l'ancien"); ok = false; }
        if (confirm.isEmpty()) { AuthUi.error(etConfirm, errConfirm, "Confirmez le nouveau mot de passe"); ok = false; }
        else if (!confirm.equals(newPass)) { AuthUi.error(etConfirm, errConfirm, "Les mots de passe ne correspondent pas"); ok = false; }
        if (!ok) return;

        String email = SessionManager.getEmail(this);
        if (email == null) { AuthNavigation.openLogin(this); return; }

        AuthUi.setBusy(btnSave, true, "Changer le mot de passe", "Vérification...");
        // 1) verifier l'ancien mot de passe
        Map<String, Object> login = new HashMap<>();
        login.put("email", email);
        login.put("password", current);
        AuthClient.api().login(login).enqueue(new Callback<LoginResponse>() {
            @Override public void onResponse(Call<LoginResponse> c, Response<LoginResponse> r) {
                LoginResponse b = r.body();
                if (r.isSuccessful() && b != null && b.access_token != null && b.user != null) {
                    SessionManager.save(ChangePasswordActivity.this, b.access_token, b.refresh_token, b.user.id, b.user.email);
                    updatePassword(b.access_token, newPass);
                } else {
                    done();
                    if (r.code() == 400 || r.code() == 401) AuthUi.error(etCurrent, errCurrent, "Mot de passe actuel incorrect");
                    else Toast.makeText(ChangePasswordActivity.this, "Erreur serveur (" + r.code() + ")", Toast.LENGTH_LONG).show();
                }
            }
            @Override public void onFailure(Call<LoginResponse> c, Throwable t) { done(); noNetwork(); }
        });
    }

    // 2) enregistrer le nouveau mot de passe
    private void updatePassword(String token, String newPass) {
        Map<String, Object> body = new HashMap<>();
        body.put("password", newPass);
        AuthClient.api().updatePassword("Bearer " + token, body).enqueue(new Callback<Void>() {
            @Override public void onResponse(Call<Void> c, Response<Void> r) {
                done();
                if (r.isSuccessful()) {
                    Toast.makeText(ChangePasswordActivity.this, "Mot de passe modifié", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                String code = AuthErrors.code(r);
                if (code.equals("same_password")) AuthUi.error(etNew, errNew, "Le nouveau mot de passe doit être différent de l'ancien");
                else if (code.equals("weak_password")) AuthUi.error(etNew, errNew, "Mot de passe trop faible");
                else Toast.makeText(ChangePasswordActivity.this, "Modification impossible (" + r.code() + ")", Toast.LENGTH_LONG).show();
            }
            @Override public void onFailure(Call<Void> c, Throwable t) { done(); noNetwork(); }
        });
    }

    private void done() { AuthUi.setBusy(btnSave, false, "Changer le mot de passe", "Vérification..."); }
    private void noNetwork() { Toast.makeText(this, "Pas de connexion internet", Toast.LENGTH_LONG).show(); }
}
