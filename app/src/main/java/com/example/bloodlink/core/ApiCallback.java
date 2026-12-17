package com.example.bloodlink.core;

import android.content.Context;
import android.widget.Toast;

import com.example.bloodlink.R;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Callback simple : onSuccess(body) ou message d'erreur automatique. */
public abstract class ApiCallback<T> implements Callback<T> {
    private final Context ctx;
    protected ApiCallback(Context ctx) { this.ctx = LocaleHelper.localized(ctx.getApplicationContext()); }

    /** true si ce message d'erreur est « session expiree » (compare dans la langue courante). */
    public static boolean isExpired(Context c, String message) {
        return message != null && message.equals(LocaleHelper.localized(c.getApplicationContext()).getString(R.string.err_session_expired));
    }

    public abstract void onSuccess(T body);
    public void onFail(String message) { Toast.makeText(ctx, message, Toast.LENGTH_LONG).show(); }

    @Override public void onResponse(Call<T> call, Response<T> r) {
        if (r.isSuccessful()) onSuccess(r.body());
        else if (r.code() == 401) onFail(ctx.getString(R.string.err_session_expired));
        else onFail(ctx.getString(R.string.err_server, String.valueOf(r.code())));
    }
    @Override public void onFailure(Call<T> call, Throwable t) { onFail(ctx.getString(R.string.err_no_internet)); }
}
