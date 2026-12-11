package com.example.bloodlink.auth;

import org.json.JSONObject;

import retrofit2.Response;

/** Lit le message d'erreur renvoye par Supabase Auth. */
public final class AuthErrors {
    private AuthErrors() {}

    /** Code d'erreur (ex : invalid_credentials, user_already_exists, weak_password...) en minuscules, ou "". */
    public static String code(Response<?> r) {
        return field(r, "error_code", "error").toLowerCase();
    }

    /** Message lisible renvoye par le serveur, ou "". */
    public static String message(Response<?> r) {
        return field(r, "msg", "message", "error_description");
    }

    private static String field(Response<?> r, String... keys) {
        try {
            if (r.errorBody() == null) return "";
            JSONObject o = new JSONObject(r.errorBody().string());
            for (String k : keys) {
                String v = o.optString(k, "");
                if (!v.isEmpty()) return v;
            }
        } catch (Exception ignored) {}
        return "";
    }
}
