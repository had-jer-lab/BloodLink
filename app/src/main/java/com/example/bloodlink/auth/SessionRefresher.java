package com.example.bloodlink.auth;

import android.content.Context;

import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.models.LoginResponse;

import java.util.HashMap;
import java.util.Map;

/**
 * Renouvelle le jeton d'acces (duree de vie ~1 h) avec le refresh token, EN COURS d'utilisation.
 * Meme appel que SplashActivity (AuthClient.refresh). Appele par l'Authenticator de SupabaseClient
 * quand une requete recoit 401 : l'utilisateur n'est plus deconnecte au milieu d'une session.
 */
public final class SessionRefresher {
    private SessionRefresher() {}

    /**
     * @param sentAuthHeader l'en-tete Authorization de la requete refusee
     * @return le jeton a utiliser pour rejouer la requete, ou null si le renouvellement est impossible
     */
    public static synchronized String renew(Context c, String sentAuthHeader) {
        String current = SessionManager.getToken(c);
        String refresh = SessionManager.getRefresh(c);
        if (current == null || refresh == null) return null;
        // un autre appel a deja renouvele le jeton pendant qu'on attendait : on le reutilise
        if (sentAuthHeader != null && !sentAuthHeader.equals("Bearer " + current)) return current;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("refresh_token", refresh);
            retrofit2.Response<LoginResponse> r = AuthClient.api().refresh(body).execute();
            LoginResponse b = r.body();
            if (r.isSuccessful() && b != null && b.access_token != null && b.user != null) {
                SessionManager.save(c, b.access_token, b.refresh_token, b.user.id, b.user.email);
                return b.access_token;
            }
        } catch (Exception ignored) { }
        return null;
    }
}
