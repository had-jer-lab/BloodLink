package com.example.bloodlink.core;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * POINT D'INTEGRATION AVEC LA PERSONNE DU LOGIN :
 * apres une connexion reussie elle appelle UNE fois :
 *   SessionManager.save(context, accessToken, refreshToken, userId, email);
 * Ensuite tous les ecrans (profil, mes demandes, historique...) affichent les donnees de ce compte.
 */
public class SessionManager {
    private static final String PREF = "bloodlink_session";

    private static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static void save(Context c, String accessToken, String refreshToken, String userId, String email) {
        p(c).edit().putString("access", accessToken).putString("refresh", refreshToken)
                .putString("uid", userId).putString("email", email).apply();
    }

    public static String getToken(Context c)  { return p(c).getString("access", null); }
    public static String getRefresh(Context c){ return p(c).getString("refresh", null); }
    public static String getUserId(Context c) { return p(c).getString("uid", null); }
    public static String getEmail(Context c)  { return p(c).getString("email", null); }
    public static boolean isLoggedIn(Context c) { return getToken(c) != null && getUserId(c) != null; }
    public static void clear(Context c) { p(c).edit().clear().apply(); }
}
