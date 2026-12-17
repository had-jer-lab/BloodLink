package com.example.bloodlink;
import com.example.bloodlink.core.ThemeHelper;
import android.app.Application;

public class BloodLinkApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        com.example.bloodlink.core.LocaleHelper.apply(this);   // langue choisie (fr / ar)
        ThemeHelper.apply(this);
        com.example.bloodlink.core.NotificationHelper.createChannel(this);
    }
}