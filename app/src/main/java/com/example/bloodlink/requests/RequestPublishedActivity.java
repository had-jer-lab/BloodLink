package com.example.bloodlink.requests;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.MainActivity;
import com.example.bloodlink.R;

/** Écran "Demande publiée avec succès !" */
public class RequestPublishedActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_published);

        findViewById(R.id.btnHome).setOnClickListener(v -> goHome());

        // Le bouton Retour du téléphone ramène aussi à l'accueil
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goHome();
            }
        });
    }

    private void goHome() {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("tab", R.id.nav_home);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }
}