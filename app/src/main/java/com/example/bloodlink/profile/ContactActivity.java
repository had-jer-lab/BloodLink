package com.example.bloodlink.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;

/** Contactez-nous : modifie les 2 valeurs dans res/values/bl_strings.xml */
public class ContactActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_contact);
        ((TextView) findViewById(R.id.title)).setText(getString(R.string.contact_title));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        final String phone = getString(R.string.bl_contact_phone);
        final String mail = getString(R.string.bl_contact_email);
        ((TextView) findViewById(R.id.tvPhone)).setText(phone);
        ((TextView) findViewById(R.id.tvMail)).setText(mail);

        findViewById(R.id.rowPhone).setOnClickListener(v ->
                start(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.replace(" ", "")))));
        findViewById(R.id.rowMail).setOnClickListener(v ->
                start(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + mail))));
    }

    private void start(Intent i) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, getString(R.string.app_not_found), Toast.LENGTH_SHORT).show(); }
    }
}
