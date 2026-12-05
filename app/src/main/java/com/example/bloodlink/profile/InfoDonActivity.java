package com.example.bloodlink.profile;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;

/** Informations sur le don : contenu statique (aucune base de donnees). */
public class InfoDonActivity extends AppCompatActivity {
    private static final String[][] SECTIONS = {
            {"Conditions pour donner",
                    "• Avoir entre 18 et 65 ans.\n• Peser au moins 50 kg.\n• Être en bonne santé le jour du don.\n"
                            + "• Se présenter avec une pièce d'identité.\n• Avoir mangé et bu normalement avant le don."},
            {"Qui peut donner ?",
                    "Toute personne adulte en bonne santé, sans fièvre ni fatigue importante, qui répond aux conditions ci-dessus. "
                            + "Un entretien avec le médecin du centre confirme votre aptitude avant chaque don."},
            {"Contre-indications",
                    "Temporaires : fièvre ou infection, traitement antibiotique en cours, grossesse et allaitement, "
                            + "chirurgie, tatouage ou piercing récents.\n\nDéfinitives : certaines maladies, notamment infectieuses ou chroniques graves. "
                            + "Dans tous les cas, c'est le médecin du centre de transfusion qui décide."},
            {"Durée du don",
                    "Le prélèvement dure environ 10 minutes. Avec l'accueil, l'entretien médical et le repos après le don, "
                            + "comptez environ une heure en tout."},
            {"Après le don",
                    "• Reposez-vous 10 à 15 minutes et prenez la collation proposée.\n• Buvez davantage d'eau pendant la journée.\n"
                            + "• Évitez les efforts physiques intenses jusqu'au lendemain.\n• Si vous vous sentez mal, allongez-vous et prévenez le personnel."},
            {"Bienfaits du don",
                    "Un seul don peut aider plusieurs patients (accidents, interventions, maladies du sang, accouchements). "
                            + "Il s'accompagne d'un contrôle rapide (tension, hémoglobine) et c'est avant tout un geste de solidarité."},
            {"Important",
                    "Ces informations sont générales. Les règles exactes (âge, délai entre deux dons...) sont fixées "
                            + "par le centre de transfusion sanguine de votre wilaya."}
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_info_don);
        ((TextView) findViewById(R.id.title)).setText("Informations sur le don");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        ExpandableSections.fill(this, (LinearLayout) findViewById(R.id.infoBox), SECTIONS);
    }
}
