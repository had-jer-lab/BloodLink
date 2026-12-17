package com.example.bloodlink.core;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import com.example.bloodlink.R;
import android.annotation.SuppressLint;

public final class NotificationHelper {
    private static final String CHANNEL = "bloodlink_requests";
    private static final String PREFS = "bloodlink_settings";

    public static boolean isEnabled(Context c) {
        return c.getSharedPreferences(PREFS, 0).getBoolean("notif_enabled", true);
    }
    public static void setEnabled(Context c, boolean v) {
        c.getSharedPreferences(PREFS, 0).edit().putBoolean("notif_enabled", v).apply();
    }
    public static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL, LocaleHelper.localized(c).getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
            c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }
    public static boolean newRequestsEnabled(Context c) {
        return c.getSharedPreferences(PREFS, 0).getBoolean("notif_new_requests", true);
    }
    public static void setNewRequests(Context c, boolean v) {
        c.getSharedPreferences(PREFS, 0).edit().putBoolean("notif_new_requests", v).apply();
    }
    @SuppressLint("MissingPermission")
    public static void show(Context c, int id, String title, String text) {
        if (!isEnabled(c)) return;
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(android.app.PendingIntent.getActivity(c, 0,
                        new android.content.Intent(c, com.example.bloodlink.MainActivity.class)
                                .putExtra("tab", R.id.nav_notifications)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT));
        NotificationManagerCompat.from(c).notify(id, b.build());
    }
}