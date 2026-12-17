package com.example.bloodlink.auth;

import android.util.Patterns;

/** Regles de validation des formulaires. */
public final class AuthRules {
    private AuthRules() {}

    /** Clavier arabe : ٠٥٥٥... -> 0555... (sinon la validation du numero echoue). */
    public static String latinDigits(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + (ch - '\u0660')));
            else if (ch >= '\u06F0' && ch <= '\u06F9') b.append((char) ('0' + (ch - '\u06F0')));
            else b.append(ch);
        }
        return b.toString();
    }

    public static boolean isName(String s) {
        return s.trim().matches("^\\p{L}[\\p{L} '\\-]{1,59}$");
    }
    public static boolean isEmail(String s) {
        return Patterns.EMAIL_ADDRESS.matcher(s.trim()).matches();
    }
    /** +213 555 12 34 56 / 0555 12 34 56 -> 0555123456 */
    public static String normalizePhone(String s) {
        String p = latinDigits(s).replaceAll("[\\s.\\-()]", "");
        if (p.startsWith("+213")) p = "0" + p.substring(4);
        else if (p.startsWith("00213")) p = "0" + p.substring(5);
        return p;
    }
    /** Mobile algerien : 05 / 06 / 07 + 8 chiffres */
    public static boolean isPhone(String normalized) {
        return normalized.matches("^0[567]\\d{8}$");
    }
    /** 8 caracteres min., au moins une lettre et un chiffre */
    public static boolean isStrongPassword(String s) {
        return s.length() >= 8 && s.matches(".*[A-Za-z].*") && s.matches(".*\\d.*");
    }
}
