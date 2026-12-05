package com.example.bloodlink.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SupabaseClient;

import java.util.HashMap;
import java.util.Map;

public class HelpSupportActivity extends AppCompatActivity {
    private static final String SUPPORT_EMAIL = "support@bloodlink.dz";   // <- a changer

    private static final String[][] FAQ = {
            {"Qui peut donner du sang ?", "Toute personne en bonne santé, âgée de 18 à 65 ans et pesant au moins 50 kg."},
            {"Quel délai entre deux dons ?", "Il faut respecter un délai de quelques mois entre deux dons. Le délai exact est fixé par le centre de transfusion de votre wilaya."},
            {"Comment publier une demande ?", "Onglet « Demande » : choisissez le groupe sanguin, la quantité, le lieu et le degré d'urgence, puis publiez."},
            {"Comment devenir disponible ?", "Dans votre profil, activez l'option « Disponibilité » pour apparaître dans la recherche de donneurs."},
            {"Mes données sont-elles protégées ?", "Oui. Vous pouvez masquer votre numéro dans Paramètres. Seul vous pouvez modifier vos informations."}
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_help_support);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ExpandableSections.fill(this, (LinearLayout) findViewById(R.id.faqBox), FAQ);
        findViewById(R.id.rowInfoDon).setOnClickListener(v -> startActivity(new Intent(this, InfoDonActivity.class)));
        findViewById(R.id.rowAbout).setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));
        findViewById(R.id.rowContact).setOnClickListener(v -> startActivity(new Intent(this, ContactActivity.class)));

        final EditText subject = findViewById(R.id.etSubject);
        final EditText message = findViewById(R.id.etMessage);
        findViewById(R.id.btnSend).setOnClickListener(v -> {
            String s = subject.getText().toString().trim(), m = message.getText().toString().trim();
            if (s.isEmpty() || m.isEmpty()) { Toast.makeText(this, "Remplissez l'objet et le message", Toast.LENGTH_SHORT).show(); return; }
            Map<String, Object> body = new HashMap<>();
            body.put("subject", s);
            body.put("message", m);
            SupabaseClient.api(this).sendSupport(body).enqueue(new ApiCallback<Void>(this) {
                @Override public void onSuccess(Void x) {
                    subject.setText(""); message.setText("");
                    Toast.makeText(HelpSupportActivity.this, "Message envoyé. Merci !", Toast.LENGTH_LONG).show();
                }
            });
        });

        findViewById(R.id.btnEmail).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + SUPPORT_EMAIL));
            i.putExtra(Intent.EXTRA_SUBJECT, "Support BloodLink");
            try { startActivity(i); } catch (Exception e) { Toast.makeText(this, SUPPORT_EMAIL, Toast.LENGTH_LONG).show(); }
        });
        findViewById(R.id.btnTerms).setOnClickListener(v -> info("Conditions d'utilisation",
                "BloodLink met en relation donneurs et demandeurs de sang. L'application ne remplace pas un avis médical. "
                        + "Les informations publiées doivent être exactes."));
        findViewById(R.id.btnPrivacy).setOnClickListener(v -> info("Politique de confidentialité",
                "Vos données (nom, groupe sanguin, ville, téléphone) servent uniquement à vous mettre en relation. "
                        + "Vous pouvez les modifier ou supprimer votre compte à tout moment."));
    }

    private void info(String t, String m) {
        new AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK", null).show();
    }
}
