package com.example.bloodlink.profile;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;

/** Informations sur le don : contenu statique (aucune base de donnees). */
public class InfoDonActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_info_don);
        ((TextView) findViewById(R.id.title)).setText(getString(R.string.info_don_title));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        String[] t = getResources().getStringArray(R.array.info_t), a = getResources().getStringArray(R.array.info_a);
        String[][] sections = new String[t.length][];
        for (int i = 0; i < t.length; i++) sections[i] = new String[]{t[i], a[i]};
        ExpandableSections.fill(this, (LinearLayout) findViewById(R.id.infoBox), sections);
    }
}
