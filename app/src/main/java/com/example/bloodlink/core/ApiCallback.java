package com.example.bloodlink.core;

import android.content.Context;
import android.widget.Toast;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Callback simple : onSuccess(body) ou message d'erreur automatique. */
public abstract class ApiCallback<T> implements Callback<T> {
    private final Context ctx;
    protected ApiCallback(Context ctx) { this.ctx = ctx.getApplicationContext(); }

    public abstract void onSuccess(T body);
    public void onFail(String message) { Toast.makeText(ctx, message, Toast.LENGTH_LONG).show(); }

    @Override public void onResponse(Call<T> call, Response<T> r) {
        if (r.isSuccessful()) onSuccess(r.body());
        else if (r.code() == 401) onFail("Session expirée, reconnectez-vous.");
        else onFail("Erreur serveur (" + r.code() + ")");
    }
    @Override public void onFailure(Call<T> call, Throwable t) { onFail("Pas de connexion internet."); }
}
