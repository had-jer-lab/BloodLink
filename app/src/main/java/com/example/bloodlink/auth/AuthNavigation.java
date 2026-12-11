package com.example.bloodlink.auth;

import android.app.Activity;
import android.content.Intent;

import com.example.bloodlink.MainActivity;

/** Apres connexion / inscription : ouvre MainActivity (accueil + barre de navigation). */
public final class AuthNavigation {
    private AuthNavigation() {}

    public static void openHome(Activity from) {
        Intent i = new Intent(from, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(i);
        from.finish();
    }

    public static void openLogin(Activity from) {
        Intent i = new Intent(from, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(i);
        from.finish();
    }
}
