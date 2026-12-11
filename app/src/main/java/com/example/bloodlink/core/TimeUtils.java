package com.example.bloodlink.core;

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

    public static String ago(String iso) {
        try {
            long m = (System.currentTimeMillis() - parse(iso).getTime()) / 60000;
            if (m < 1) return "à l'instant";
            if (m < 60) return "il y a " + m + " min";
            long h = m / 60;
            if (h < 24) return "il y a " + h + "h";
            long d = h / 24;
            return d == 1 ? "hier" : "il y a " + d + " j";
        } catch (Exception e) { return ""; }
    }

    public static String date(String iso) {
        try { return new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(parse(iso)); }
        catch (Exception e) { return ""; }
    }
}
