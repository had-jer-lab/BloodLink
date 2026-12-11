package com.example.bloodlink.auth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.models.LoginResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Ecran de depart : ouvre l'accueil si une session existe (jeton rafraichi), sinon la connexion. */
public class SplashActivity extends AppCompatActivity {
    private static final long MIN_DELAY_MS = 1500;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long start;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        start = System.currentTimeMillis();

        if (!SessionManager.isLoggedIn(this) || SessionManager.getRefresh(this) == null) {
            goAfterDelay(false);
            return;
        }
        // le jeton d'acces expire (1 h) : on le renouvelle avec le refresh token
        Map<String, Object> body = new HashMap<>();
        body.put("refresh_token", SessionManager.getRefresh(this));
        AuthClient.api().refresh(body).enqueue(new Callback<LoginResponse>() {
            @Override public void onResponse(Call<LoginResponse> c, Response<LoginResponse> r) {
                LoginResponse b = r.body();
                if (r.isSuccessful() && b != null && b.access_token != null && b.user != null) {
                    SessionManager.save(SplashActivity.this, b.access_token, b.refresh_token, b.user.id, b.user.email);
                    goAfterDelay(true);
                } else if (r.code() == 400 || r.code() == 401 || r.code() == 403) {
                    SessionManager.clear(SplashActivity.this);   // session expiree / invalide
                    goAfterDelay(false);
                } else {
                    goAfterDelay(true);                           // erreur serveur : on garde la session
                }
            }
            @Override public void onFailure(Call<LoginResponse> c, Throwable t) {
                goAfterDelay(true);                               // hors ligne : on garde la session
            }
        });
    }

    private void goAfterDelay(final boolean home) {
        long wait = Math.max(0, MIN_DELAY_MS - (System.currentTimeMillis() - start));
        handler.postDelayed(() -> {
            if (isFinishing()) return;
            if (home) AuthNavigation.openHome(this); else AuthNavigation.openLogin(this);
        }, wait);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
