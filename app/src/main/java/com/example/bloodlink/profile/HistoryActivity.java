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
        ((TextView) findViewById(R.id.title)).setText(getString(R.string.my_history));
        final TextView empty = findViewById(R.id.empty);
        empty.setText(getString(R.string.no_donations));
        final ProgressBar progress = findViewById(R.id.progress);
        final RecyclerView rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        progress.setVisibility(View.VISIBLE);
        final String uid = SessionManager.getUserId(this);
        final java.util.List<Donation> all = new java.util.ArrayList<>();
        final Runnable render = () -> {
            progress.setVisibility(View.GONE);
            all.sort((x, y) -> String.valueOf(y.donated_at).compareTo(String.valueOf(x.donated_at)));
            empty.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
            rv.setAdapter(new DonationAdapter(all));
        };
        // 1) mes dons, puis 2) les dons recus (mes demandes terminees)
        SupabaseClient.api(this).getMyDonations("eq." + uid).enqueue(new ApiCallback<List<Donation>>(this) {
            @Override public void onSuccess(List<Donation> l) {
                if (l != null) all.addAll(l);
                SupabaseClient.api(HistoryActivity.this).getMyRequests("eq." + uid)
                        .enqueue(new ApiCallback<List<com.example.bloodlink.core.models.RequestItem>>(HistoryActivity.this) {
                    @Override public void onSuccess(List<com.example.bloodlink.core.models.RequestItem> mine) {
                        if (mine != null) for (com.example.bloodlink.core.models.RequestItem r : mine) {
                            if (!"termine".equals(r.status)) continue;
                            Donation d = new Donation();
                            d.status = "recu";
                            d.blood_group = r.blood_group;
                            d.place = r.hospital;
                            d.city = r.city;
                            d.donated_at = r.created_at;
                            all.add(d);
                        }
                        render.run();
                    }
                    @Override public void onFail(String m) { render.run(); super.onFail(m); }
                });
            }
            @Override public void onFail(String m) { progress.setVisibility(View.GONE); super.onFail(m); }
        });
    }
}
