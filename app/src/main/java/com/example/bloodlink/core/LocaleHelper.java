package com.example.bloodlink.core;

import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * Choix de la langue de l'application : "" (langue du telephone), "fr" ou "ar".
 * Le choix est memorise ici et applique au demarrage (BloodLinkApp) puis a chaque changement.
 * En arabe, Android passe automatiquement l'interface en RTL (supportsRtl=true dans le manifest).
 */
public final class LocaleHelper {
    private static final String PREFS = "bloodlink_settings";
    private static final String KEY = "lang";
    public static final String FR = "fr", AR = "ar";

    private LocaleHelper() {}

    /** "" = langue du telephone, sinon "fr" ou "ar". */
    public static String get(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, 0).getString(KEY, "");
    }

    public static void set(Context c, String lang) {
        c.getApplicationContext().getSharedPreferences(PREFS, 0).edit().putString(KEY, lang).apply();
        apply(c);   // recree automatiquement les ecrans ouverts
    }

    public static void apply(Context c) {
        String l = get(c);
        if (l.isEmpty()) return;   // jamais choisi : on suit la langue du telephone
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag(l)));
    }

    /** ar-DZ : chiffres latins (comme en Algerie) et textes arabes. */
    private static String tag(String l) { return AR.equals(l) ? "ar-DZ" : l; }

    /** Langue reellement affichee dans ce contexte. */
    public static Locale locale(Context c) {
        return c.getResources().getConfiguration().getLocales().get(0);
    }

    public static boolean isArabic(Context c) {
        return "ar".equals(locale(c).getLanguage());
    }

    /**
     * Contexte dans la bonne langue, meme pour le contexte d'application (toasts, notifications Android) :
     * avant Android 13 la langue choisie dans l'app ne s'applique qu'aux ecrans, pas au contexte d'application.
     */
    public static Context localized(Context c) {
        String l = get(c);
        if (l.isEmpty()) return c;
        Locale loc = Locale.forLanguageTag(tag(l));
        Configuration cfg = new Configuration(c.getResources().getConfiguration());
        cfg.setLocale(loc);
        cfg.setLayoutDirection(loc);
        return c.createConfigurationContext(cfg);
    }

    /**
     * Force l'affichage de gauche a droite (groupes sanguins "A+", numeros "+213...") :
     * sans cela, dans une phrase arabe, "A+" s'afficherait "+A".
     */
    public static String ltr(String s) {
        return s == null ? null : "\u202A" + s + "\u202C";
    }
}
