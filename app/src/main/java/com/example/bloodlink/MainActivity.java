package com.example.bloodlink;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.bloodlink.auth.AuthNavigation;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.home.HomeFragment;
import com.example.bloodlink.home.PlaceholderFragment;
import com.example.bloodlink.profile.ProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Ecran principal : barre de navigation du bas + un fragment par onglet.
 *
 * POUR LES COLLEGUES : remplacer PlaceholderFragment par votre fragment dans fragmentFor() ci-dessous.
 *   nav_search        -> Recherche de donneurs
 *   nav_publish       -> Publier une demande
 *   nav_notifications -> Notifications
 */
public class MainActivity extends AppCompatActivity {
    private BottomNavigationView nav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.isLoggedIn(this)) {   // pas de compte connecte -> connexion
            AuthNavigation.openLogin(this);
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // pas de marge en haut : chaque ecran gere sa propre barre du haut (comme le profil de Dounia)
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });

        nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.container, fragmentFor(item.getItemId()))
                    .commit();
            return true;
        });
        if (savedInstanceState == null) nav.setSelectedItemId(R.id.nav_home);
    }

    private Fragment fragmentFor(int id) {
        if (id == R.id.nav_home) return new HomeFragment();
        if (id == R.id.nav_profile) return new ProfileFragment();               // module de Dounia
        if (id == R.id.nav_search) return PlaceholderFragment.of("Recherche de donneurs");   // TODO collegue
        if (id == R.id.nav_publish) return PlaceholderFragment.of("Publier une demande");    // TODO collegue
        return PlaceholderFragment.of("Notifications");                                      // TODO collegue
    }

    /** Appelee par les fragments (ex : les tuiles de l'accueil) pour changer d'onglet. */
    public void selectTab(int menuItemId) {
        nav.setSelectedItemId(menuItemId);
    }
}
