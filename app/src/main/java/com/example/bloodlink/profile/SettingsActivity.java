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

/** Parametres (sans changement de mot de passe) : notifications, confidentialite, suppression du compte. */
public class SettingsActivity extends AppCompatActivity {
    private SwitchMaterial swNotif, swNew, swPhone;
    private String uid;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_settings);
        uid = SessionManager.getUserId(this);
        swNotif = findViewById(R.id.swNotif);
        swNew = findViewById(R.id.swNew);
        swPhone = findViewById(R.id.swPhone);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());

        SupabaseClient.api(this).getSettings("eq." + uid).enqueue(new ApiCallback<List<UserSettings>>(this) {
            @Override public void onSuccess(List<UserSettings> l) {
                UserSettings s = (l == null || l.isEmpty()) ? new UserSettings() : l.get(0);
                swNotif.setChecked(s.notifications_enabled);
                swNew.setChecked(s.notify_new_requests);
                swPhone.setChecked(s.show_phone);
                swNew.setEnabled(s.notifications_enabled);
                swNotif.setOnCheckedChangeListener((v, c) -> { swNew.setEnabled(c); update("notifications_enabled", c); });
                swNew.setOnCheckedChangeListener((v, c) -> update("notify_new_requests", c));
                swPhone.setOnCheckedChangeListener((v, c) -> update("show_phone", c));
            }
        });
    }

    private void update(String field, boolean value) {
        Map<String, Object> body = new HashMap<>();
        body.put(field, value);
        SupabaseClient.api(this).updateSettings("eq." + uid, body).enqueue(new ApiCallback<Void>(this) {
            @Override public void onSuccess(Void x) { }
        });
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this).setTitle("Supprimer mon compte")
                .setMessage("Votre profil, vos demandes et votre historique seront supprimés définitivement.")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Supprimer", (d, w) ->
                        SupabaseClient.api(this).deleteAccount(new HashMap<>()).enqueue(new ApiCallback<Void>(this) {
                            @Override public void onSuccess(Void x) {
                                SessionManager.clear(SettingsActivity.this);
                                // >>> REMPLACER par l'Activity de connexion de ton collegue :
                                Intent i = new Intent(SettingsActivity.this, ProfileActivity.class);
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(i);
                            }
                        })).show();
    }
}
