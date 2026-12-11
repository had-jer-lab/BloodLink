package com.example.bloodlink.profile;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.RequestItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Mes demandes : uniquement celles du compte connecte. */
public class MyRequestsActivity extends AppCompatActivity {
    private RecyclerView rv;
    private TextView empty;
    private ProgressBar progress;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Mes demandes");
        ((TextView) findViewById(R.id.empty)).setText("Vous n'avez publié aucune demande.");
        rv = findViewById(R.id.recycler);
        empty = findViewById(R.id.empty);
        progress = findViewById(R.id.progress);
        rv.setLayoutManager(new LinearLayoutManager(this));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override protected void onResume() { super.onResume(); load(); }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        SupabaseClient.api(this).getMyRequests("eq." + SessionManager.getUserId(this))
                .enqueue(new ApiCallback<List<RequestItem>>(this) {
                    @Override public void onSuccess(List<RequestItem> l) {
                        progress.setVisibility(View.GONE);
                        empty.setVisibility(l == null || l.isEmpty() ? View.VISIBLE : View.GONE);
                        if (l != null) rv.setAdapter(new RequestAdapter(l, r -> options(r)));
                    }
                    @Override public void onFail(String m) { progress.setVisibility(View.GONE); super.onFail(m); }
                });
    }

    private void options(final RequestItem r) {
        final String[] opts = {"Voir le lieu sur la carte", "Marquer comme terminé", "Annuler la demande", "Supprimer"};
        new AlertDialog.Builder(this).setTitle("Groupe " + r.blood_group + " • " + r.city)
                .setItems(opts, (d, which) -> {
                    if (which == 0) openMap(r);
                    else if (which == 1) setStatus(r, "termine");
                    else if (which == 2) setStatus(r, "annule");
                    else confirmDelete(r);
                }).show();
    }

    /** Ouvre Google Maps sur l'hopital (sans cle API ni bibliotheque). */
    private void openMap(RequestItem r) {
        String place = (r.hospital == null || r.hospital.isEmpty() ? "" : r.hospital + ", ") + r.city;
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(place)));
        try { startActivity(i); }
        catch (Exception e) { android.widget.Toast.makeText(this, "Aucune application de carte", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    private void setStatus(RequestItem r, String status) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        SupabaseClient.api(this).updateRequest("eq." + r.id, body).enqueue(new ApiCallback<Void>(this) {
            @Override public void onSuccess(Void x) { load(); }
        });
    }

    private void confirmDelete(final RequestItem r) {
        new AlertDialog.Builder(this).setMessage("Supprimer définitivement cette demande ?")
                .setNegativeButton("Non", null)
                .setPositiveButton("Supprimer", (d, w) ->
                        SupabaseClient.api(this).deleteRequest("eq." + r.id).enqueue(new ApiCallback<Void>(this) {
                            @Override public void onSuccess(Void x) { load(); }
                        })).show();
    }
}
