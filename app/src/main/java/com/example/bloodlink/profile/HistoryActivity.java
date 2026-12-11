package com.example.bloodlink.profile;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.Donation;

import java.util.List;

/** Mon historique : dons du compte connecte. */
public class HistoryActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Mon historique");
        final TextView empty = findViewById(R.id.empty);
        empty.setText("Aucun don enregistré pour le moment.");
        final ProgressBar progress = findViewById(R.id.progress);
        final RecyclerView rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        progress.setVisibility(View.VISIBLE);
        SupabaseClient.api(this).getMyDonations("eq." + SessionManager.getUserId(this))
                .enqueue(new ApiCallback<List<Donation>>(this) {
                    @Override public void onSuccess(List<Donation> l) {
                        progress.setVisibility(View.GONE);
                        empty.setVisibility(l == null || l.isEmpty() ? View.VISIBLE : View.GONE);
                        if (l != null) rv.setAdapter(new DonationAdapter(l));
                    }
                    @Override public void onFail(String m) { progress.setVisibility(View.GONE); super.onFail(m); }
                });
    }
}
