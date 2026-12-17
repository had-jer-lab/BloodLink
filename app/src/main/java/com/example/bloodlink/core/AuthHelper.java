package com.example.bloodlink.core;

import android.content.Context;

import com.example.bloodlink.R;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;

/** Aide pour le login/inscription (utile pour tester ou a reutiliser par le collegue). */
public class AuthHelper {

    public static void login(final Context c, String email, String password, final ApiCallback<Void> cb) {
        Map<String, Object> b = new HashMap<>();
        b.put("email", email);
        b.put("password", password);
        SupabaseClient.api(c).login(b).enqueue(new ApiCallback<com.example.bloodlink.core.models.LoginResponse>(c) {
            @Override public void onSuccess(com.example.bloodlink.core.models.LoginResponse r) {
                SessionManager.save(c, r.access_token, r.refresh_token, r.user.id, r.user.email);
                cb.onSuccess(null);
            }
            @Override public void onFail(String m) { cb.onFail(c.getString(R.string.err_bad_credentials)); }
        });
    }

    /** Inscription : les champs sont copies automatiquement dans la table profiles par le trigger SQL. */
    public static Call<com.example.bloodlink.core.models.LoginResponse> signUp(Context c, String email, String password,
            String firstName, String lastName, String phone, String bloodGroup, String city) {
        Map<String, Object> data = new HashMap<>();
        data.put("first_name", firstName);
        data.put("last_name", lastName);
        data.put("phone", phone);
        data.put("blood_group", bloodGroup);
        data.put("city", city);
        Map<String, Object> b = new HashMap<>();
        b.put("email", email);
        b.put("password", password);
        b.put("data", data);
        return SupabaseClient.api(c).signUp(b);
    }

}
