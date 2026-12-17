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
import com.example.bloodlink.core.models.RequestItem;
import com.example.bloodlink.requests.RequestActions;

import java.util.List;

/** Mes demandes : uniquement celles du compte connecte. */
public class MyRequestsActivity extends AppCompatActivity {
    private RecyclerView rv;
    private TextView empty;
    private ProgressBar progress;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText(getString(R.string.my_requests));
        ((TextView) findViewById(R.id.empty)).setText(getString(R.string.no_requests_mine));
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
                        if (l != null) rv.setAdapter(new RequestAdapter(l, r -> RequestActions.show(MyRequestsActivity.this, r, MyRequestsActivity.this::load)));
                    }
                    @Override public void onFail(String m) { progress.setVisibility(View.GONE); super.onFail(m); }
                });
    }
}
