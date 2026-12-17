package com.example.bloodlink.core;

import android.content.Context;

import com.example.bloodlink.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class TimeUtils {
    private static Date parse(String iso) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.parse(iso.substring(0, 19));
    }

    /** « il y a 5 min » / « منذ 5 د » (selon la langue de l'application). */
    public static String ago(Context c, String iso) {
        try {
            long m = (System.currentTimeMillis() - parse(iso).getTime()) / 60000;
            if (m < 1) return c.getString(R.string.time_now);
            if (m < 60) return c.getString(R.string.time_min, String.valueOf(m));
            long h = m / 60;
            if (h < 24) return c.getString(R.string.time_hour, String.valueOf(h));
            long d = h / 24;
            return d == 1 ? c.getString(R.string.time_yesterday) : c.getString(R.string.time_days, String.valueOf(d));
        } catch (Exception e) { return ""; }
    }

    /** true si la date ISO est dans le passe. */
    public static boolean isPast(String iso) {
        try { return parse(iso).getTime() < System.currentTimeMillis(); }
        catch (Exception e) { return false; }
    }

    /** « 13/12/2026 14:30 » (heure locale du telephone). Les chiffres restent latins dans les deux langues. */
    public static String dateTime(Context c, String iso) {
        try { return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(parse(iso)); }
        catch (Exception e) { return ""; }
    }

    /** Maintenant en UTC, pour les filtres PostgREST (needed_by.gt.<maintenant>). */
    public static String nowIso() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date());
    }

    public static String date(Context c, String iso) {
        try { return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(parse(iso)); }
        catch (Exception e) { return ""; }
    }
}
