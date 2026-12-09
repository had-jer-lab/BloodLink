package com.example.bloodlink.requests;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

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
        // Pour l'instant : retour à l'écran précédent (ProfileActivity pendant les tests).
        // À l'intégration finale : remplacer par un Intent vers l'accueil de l'équipe.
        finish();
    }
}