package com.example.bloodlink.profile;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.UserSettings;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import android.Manifest;
import android.content.res.Configuration;
import android.os.Build;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.example.bloodlink.auth.AuthNavigation;
import com.example.bloodlink.core.LocaleHelper;
import com.example.bloodlink.core.NotificationHelper;
import com.example.bloodlink.core.ThemeHelper;

/** Parametres (sans changement de mot de passe) : notifications, confidentialite, suppression du compte. */
public class SettingsActivity extends AppCompatActivity {
    private SwitchMaterial swNotif, swNew, swPhone , swDark, swSame;
    private String uid;

    private ActivityResultLauncher<String> askNotifPermission;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        askNotifPermission = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> { });
        setContentView(R.layout.activity_settings);
        uid = SessionManager.getUserId(this);
        swNotif = findViewById(R.id.swNotif);
        swNew = findViewById(R.id.swNew);
        swPhone = findViewById(R.id.swPhone);
        swDark = findViewById(R.id.swDark);
        swSame = findViewById(R.id.swSameGroup);
        boolean darkNow = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        swDark.setChecked(darkNow);
        swDark.setOnCheckedChangeListener((v, c) -> ThemeHelper.set(this, c ? "dark" : "light"));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());
        final android.widget.TextView tvLang = findViewById(R.id.tvLang);
        tvLang.setText(getString(R.string.set_language_name));
        findViewById(R.id.rowLang).setOnClickListener(v -> chooseLanguage());

        SupabaseClient.api(this).getSettings("eq." + uid).enqueue(new ApiCallback<List<UserSettings>>(this) {
            @Override public void onSuccess(List<UserSettings> l) {
                UserSettings s = (l == null || l.isEmpty()) ? new UserSettings() : l.get(0);
                swNotif.setChecked(s.notifications_enabled);
                swNew.setChecked(s.notify_new_requests);
                swPhone.setChecked(s.show_phone);
                swNew.setEnabled(s.notifications_enabled);
                swSame.setChecked(s.same_group_only);
                swSame.setOnCheckedChangeListener((v, c) -> update("same_group_only", c));
                NotificationHelper.setEnabled(SettingsActivity.this, s.notifications_enabled);
                NotificationHelper.setNewRequests(SettingsActivity.this, s.notify_new_requests);

                swNotif.setOnCheckedChangeListener((v, c) -> {
                    swNew.setEnabled(c);
                    NotificationHelper.setEnabled(SettingsActivity.this, c);
                    update("notifications_enabled", c);
                    if (c && Build.VERSION.SDK_INT >= 33)
                        askNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                });
                swNew.setOnCheckedChangeListener((v, c) -> {
                    NotificationHelper.setNewRequests(SettingsActivity.this, c);
                    update("notify_new_requests", c);
                });
                swPhone.setOnCheckedChangeListener((v, c) -> update("show_phone", c));
            }
        });
    }

    /** Choix de la langue : l'application se recree et passe en RTL pour l'arabe. */
    private void chooseLanguage() {
        final String[] names = {"Français", "العربية"};
        int checked = LocaleHelper.isArabic(this) ? 1 : 0;
        new AlertDialog.Builder(this).setTitle(getString(R.string.set_language))
                .setSingleChoiceItems(names, checked, (d, which) -> {
                    d.dismiss();
                    LocaleHelper.set(this, which == 1 ? LocaleHelper.AR : LocaleHelper.FR);
                })
                .setNegativeButton(getString(R.string.cancel), null).show();
    }

    private void update(String field, boolean value) {
        Map<String, Object> body = new HashMap<>();
        body.put(field, value);
        SupabaseClient.api(this).updateSettings("eq." + uid, body).enqueue(new ApiCallback<Void>(this) {
            @Override public void onSuccess(Void x) { }
        });
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this).setTitle(getString(R.string.delete_account))
                .setMessage(getString(R.string.delete_account_msg))
                .setNegativeButton(getString(R.string.cancel), null)
                .setPositiveButton(getString(R.string.act_delete), (d, w) ->
                        SupabaseClient.api(this).deleteAccount(new HashMap<>()).enqueue(new ApiCallback<Void>(this) {
                            @Override public void onSuccess(Void x) {
                                SessionManager.clear(SettingsActivity.this);
                                AuthNavigation.openLogin(SettingsActivity.this);   // retour a la connexion
                            }
                        })).show();
    }
}
