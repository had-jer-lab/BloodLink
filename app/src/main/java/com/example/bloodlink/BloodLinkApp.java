package com.example.bloodlink;
import com.example.bloodlink.core.ThemeHelper;
import android.app.Application;

public class BloodLinkApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        ThemeHelper.apply(this);
    }
}