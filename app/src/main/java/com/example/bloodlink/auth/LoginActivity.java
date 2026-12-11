package com.example.bloodlink.auth;

import android.content.Intent;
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

public class LoginActivity extends AppCompatActivity {
    private EditText etEmail, etPassword;
    private TextView errEmail, errPassword, btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        errEmail = findViewById(R.id.errEmail);
        errPassword = findViewById(R.id.errPassword);
        btnLogin = findViewById(R.id.btnLogin);

        AuthUi.watch(etEmail, errEmail);
        AuthUi.watch(etPassword, errPassword);
        AuthUi.bindEye(findViewById(R.id.eyePassword), etPassword);

        btnLogin.setOnClickListener(v -> attemptLogin());
        findViewById(R.id.tvSignUp).setOnClickListener(v ->
                startActivity(new Intent(this, SignUpActivity.class)));
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim().toLowerCase();
        String password = etPassword.getText().toString();
        boolean ok = true;

        if (email.isEmpty()) { AuthUi.error(etEmail, errEmail, "Entrez votre email"); ok = false; }
        else if (!AuthRules.isEmail(email)) { AuthUi.error(etEmail, errEmail, "Adresse email invalide"); ok = false; }
        if (password.isEmpty()) { AuthUi.error(etPassword, errPassword, "Entrez votre mot de passe"); ok = false; }
        if (!ok) return;

        AuthUi.setBusy(btnLogin, true, "Se connecter", "Connexion...");
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);
        AuthClient.api().login(body).enqueue(new Callback<LoginResponse>() {
            @Override public void onResponse(Call<LoginResponse> c, Response<LoginResponse> r) {
                AuthUi.setBusy(btnLogin, false, "Se connecter", "Connexion...");
                LoginResponse b = r.body();
                if (r.isSuccessful() && b != null && b.access_token != null && b.user != null) {
                    SessionManager.save(LoginActivity.this, b.access_token, b.refresh_token, b.user.id, b.user.email);
                    AuthNavigation.openHome(LoginActivity.this);
                    return;
                }
                String code = AuthErrors.code(r);
                String msg = AuthErrors.message(r).toLowerCase();
                if (code.equals("email_not_confirmed") || msg.contains("not confirmed")) {
                    AuthUi.error(etEmail, errEmail, "Email non confirmé : ouvrez le lien reçu par mail");
                } else if (r.code() == 400 || r.code() == 401) {
                    AuthUi.error(etPassword, errPassword, "Email ou mot de passe incorrect");
                } else {
                    Toast.makeText(LoginActivity.this, "Erreur serveur (" + r.code() + ")", Toast.LENGTH_LONG).show();
                }
            }
            @Override public void onFailure(Call<LoginResponse> c, Throwable t) {
                AuthUi.setBusy(btnLogin, false, "Se connecter", "Connexion...");
                Toast.makeText(LoginActivity.this, "Pas de connexion internet", Toast.LENGTH_LONG).show();
            }
        });
    }
}
