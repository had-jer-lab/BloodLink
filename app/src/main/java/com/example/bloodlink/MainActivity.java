package com.example.bloodlink;
import android.content.Intent;
import com.example.bloodlink.search.SearchActivity;
import com.example.bloodlink.requests.PublishRequestActivity;

import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import com.example.bloodlink.core.NotificationHelper;
import java.util.HashSet;
import java.util.Set;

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
import com.example.bloodlink.notifications.NotificationsFragment;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.Notification;
import com.google.android.material.badge.BadgeDrawable;
import java.util.List;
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
            v.setPadding(bars.left, 0, bars.right, 0);
            return insets;
        });

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_search) {
                startActivity(new Intent(this, SearchActivity.class));
                return false;
            }
            if (id == R.id.nav_publish) {
                startActivity(new Intent(this, PublishRequestActivity.class));
                return false;
            }

            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.container, fragmentFor(id))
                    .commit();
            return true;
        });
        if (savedInstanceState == null) {
            int tab = getIntent().getIntExtra("tab", R.id.nav_home);
            nav.setSelectedItemId(tab);
        }
    }

    private Fragment fragmentFor(int id) {
        if (id == R.id.nav_home) return new HomeFragment();
        if (id == R.id.nav_profile) return new ProfileFragment();               // module de Dounia
        if (id == R.id.nav_search) return PlaceholderFragment.of(getString(R.string.search_title));   // TODO collegue
        if (id == R.id.nav_publish) return PlaceholderFragment.of(getString(R.string.publish_title));    // TODO collegue
        if (id == R.id.nav_notifications) return new NotificationsFragment();   // onglet Alertes (table Supabase notifications)
        return PlaceholderFragment.of(getString(R.string.notifications));
    }

    private final Handler poll = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refreshBadge();
            poll.postDelayed(this, 30_000);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        poll.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        poll.removeCallbacks(tick);
    }

    /** Notification Android pour chaque alerte nouvelle, seulement si les notifications sont activees. */
    private void alertNew(List<Notification> list) {
        SupabaseClient.api(this).getSettings("eq." + SessionManager.getUserId(this))
                .enqueue(new ApiCallback<List<com.example.bloodlink.core.models.UserSettings>>(this) {
                    @Override public void onSuccess(List<com.example.bloodlink.core.models.UserSettings> l) {
                        boolean enabled = l == null || l.isEmpty() || l.get(0).notifications_enabled;
                        if (!enabled) androidx.core.app.NotificationManagerCompat.from(MainActivity.this).cancelAll();
                        SharedPreferences p = getSharedPreferences("bloodlink_alerted", MODE_PRIVATE);
                        Set<String> seen = p.getStringSet("ids", new HashSet<>());
                        Set<String> unread = new HashSet<>();
                        for (Notification n : list) {
                            if (n.is_read) continue;
                            unread.add(n.id);
                            if (enabled && !seen.contains(n.id))
                                NotificationHelper.show(MainActivity.this, n.id.hashCode(), n.title, n.body);
                        }
                        p.edit().putStringSet("ids", unread).apply();
                    }
                    @Override public void onFail(String message) { /* reessaye au prochain tour */ }
                });
    }

    /** Pastille sur l'onglet Alertes = nombre de notifications non lues (table Supabase notifications). */
    public void refreshBadge() {
        if (nav == null) return;
        String uid = SessionManager.getUserId(this);
        if (uid == null) return;
        SupabaseClient.api(this).getNotifications("eq." + uid).enqueue(new ApiCallback<List<Notification>>(this) {
            @Override public void onSuccess(List<Notification> list) {
                if (isDestroyed()) return;
                if (list != null) alertNew(list);
                int unread = 0;
                if (list != null) for (Notification n : list) if (!n.is_read) unread++;
                if (unread > 0) {
                    BadgeDrawable badge = nav.getOrCreateBadge(R.id.nav_notifications);
                    badge.setNumber(unread);
                    badge.setVisible(true);
                } else {
                    nav.removeBadge(R.id.nav_notifications);
                }
            }
            @Override public void onFail(String message) { /* silencieux : la pastille n'est qu'un indicateur */ }
        });
    }

    /** Appelee par les fragments (ex : les tuiles de l'accueil) pour changer d'onglet. */
    public void selectTab(int menuItemId) {
        nav.setSelectedItemId(menuItemId);
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        int tab = intent.getIntExtra("tab", -1);
        if (tab != -1 && nav != null) nav.setSelectedItemId(tab);
    }
}