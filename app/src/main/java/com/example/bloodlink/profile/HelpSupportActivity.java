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
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_help_support);
        ((android.widget.TextView) findViewById(R.id.title)).setText(getString(R.string.help_support));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String[] q = getResources().getStringArray(R.array.faq_q), an = getResources().getStringArray(R.array.faq_a);
        String[][] faq = new String[q.length][];
        for (int i = 0; i < q.length; i++) faq[i] = new String[]{q[i], an[i]};
        ExpandableSections.fill(this, (LinearLayout) findViewById(R.id.faqBox), faq);
        findViewById(R.id.rowInfoDon).setOnClickListener(v -> startActivity(new Intent(this, InfoDonActivity.class)));
        findViewById(R.id.rowAbout).setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));
        findViewById(R.id.rowContact).setOnClickListener(v -> startActivity(new Intent(this, ContactActivity.class)));

        final EditText subject = findViewById(R.id.etSubject);
        final EditText message = findViewById(R.id.etMessage);
        findViewById(R.id.btnSend).setOnClickListener(v -> {
            String s = subject.getText().toString().trim(), m = message.getText().toString().trim();
            if (s.isEmpty() || m.isEmpty()) { Toast.makeText(this, getString(R.string.fill_subject_message), Toast.LENGTH_SHORT).show(); return; }
            Map<String, Object> body = new HashMap<>();
            body.put("subject", s);
            body.put("message", m);
            SupabaseClient.api(this).sendSupport(body).enqueue(new ApiCallback<Void>(this) {
                @Override public void onSuccess(Void x) {
                    subject.setText(""); message.setText("");
                    Toast.makeText(HelpSupportActivity.this, getString(R.string.support_sent), Toast.LENGTH_LONG).show();
                }
            });
        });

        findViewById(R.id.btnEmail).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + SUPPORT_EMAIL));
            i.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.support_mail_subject));
            try { startActivity(i); } catch (Exception e) { Toast.makeText(this, SUPPORT_EMAIL, Toast.LENGTH_LONG).show(); }
        });
        findViewById(R.id.btnTerms).setOnClickListener(v -> info(getString(R.string.terms_title), getString(R.string.terms_body)));
        findViewById(R.id.btnPrivacy).setOnClickListener(v -> info(getString(R.string.privacy_title), getString(R.string.privacy_body)));
    }

    private void info(String t, String m) {
        new AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton(getString(R.string.ok), null).show();
    }
}
