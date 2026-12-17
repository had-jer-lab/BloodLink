package com.example.bloodlink.search;
import com.example.bloodlink.R;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.content.Intent;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class SearchActivity extends AppCompatActivity {

    private static final String SUPABASE_URL = "https://qdbdsbvnfpvouuuapcin.supabase.co";
    private static final String ANON_KEY = "sb_publishable_yHGF5Vjbkyr8X-tHNCjHDg_X92DpRWz";

    private DonorAdapter adapter;
    private String selectedGroup = "Tous";
    private EditText etSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);   // comme MainActivity : la barre du bas se comporte pareil sur les deux ecrans
        setContentView(R.layout.activity_search);
        final View searchContent = findViewById(R.id.searchContent);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, 0);   // meme regle que MainActivity
            searchContent.setPadding(0, bars.top, 0, 0);           // ici le haut est gere par l'ecran lui-meme
            return insets;
        });

        etSearch = findViewById(R.id.etSearch);
        ChipGroup chipGroup = findViewById(R.id.chipGroup);
        RecyclerView rv = findViewById(R.id.recyclerDonors);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        adapter = new DonorAdapter(new ArrayList<>());
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        String[] groups = {"Tous", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
        ColorStateList bg = ContextCompat.getColorStateList(this, R.color.chip_bg);
        for (String g : groups) {
            Chip chip = new Chip(this);
            chip.setText(g.equals("Tous") ? getString(R.string.all) : g);   // "Tous" reste la cle interne du filtre
            chip.setCheckable(true);
            chip.setChecked(g.equals("Tous"));
            chip.setChipBackgroundColor(bg);
            chip.setTextColor(ContextCompat.getColorStateList(this, R.color.chip_text));
            chip.setChipStrokeColor(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.bl_line)));
            chip.setChipStrokeWidth(2f);
            chip.setCheckedIconVisible(false);
            chip.setOnClickListener(v -> {
                selectedGroup = g;
                adapter.filter(selectedGroup, etSearch.getText().toString());
            });
            chipGroup.addView(chip);
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                adapter.filter(selectedGroup, s.toString());
            }
            public void afterTextChanged(Editable s) {}
        });;

        loadDonors();



        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_search);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_search) return true;               // نحن فيها أصلاً
            if (id == R.id.nav_publish) {
                startActivity(new Intent(this, com.example.bloodlink.requests.PublishRequestActivity.class));
                return false;
            }
            Intent i = new Intent(this, com.example.bloodlink.MainActivity.class);
            i.putExtra("tab", id);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
            return false;
        });
    }

    private void loadDonors() {
        new Thread(() -> {
            List<Donor> list = new ArrayList<>();
            String error = null;
            try {
                String urlProfiles = SUPABASE_URL + "/rest/v1/profiles"
                        + "?select=id,first_name,last_name,blood_group,city,phone,is_available"
                        + "&is_available=eq.true&blood_group=not.is.null&order=first_name.asc&limit=200";
                JSONArray profiles = new JSONArray(httpGet(urlProfiles));

                String urlSettings = SUPABASE_URL + "/rest/v1/user_settings"
                        + "?select=user_id,show_phone&show_phone=eq.false";
                JSONArray settings = new JSONArray(httpGet(urlSettings));

                Map<String, Boolean> hiddenPhone = new HashMap<>();
                for (int i = 0; i < settings.length(); i++) {
                    hiddenPhone.put(settings.getJSONObject(i).optString("user_id"), true);
                }

                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.getJSONObject(i);
                    String id = o.optString("id");
                    boolean showPhone = !hiddenPhone.containsKey(id);

                    String fn = o.isNull("first_name") ? "" : o.optString("first_name");
                    String ln = o.isNull("last_name") ? "" : o.optString("last_name");
                    String bgp = o.isNull("blood_group") ? "-" : o.optString("blood_group");
                    String city = o.isNull("city") ? "-" : o.optString("city");
                    String phone = (showPhone && !o.isNull("phone")) ? o.optString("phone") : "";
                    boolean av = o.optBoolean("is_available", false);

                    Donor d = new Donor((fn + " " + ln).trim(), bgp, city, phone, av);
                    d.id = id;
                    d.showPhone = showPhone;
                    list.add(d);
                }
            } catch (Exception e) {
                error = getString(R.string.err_connection);
            }

            final String err = error;
            runOnUiThread(() -> {
                if (err != null) {
                    Toast.makeText(this, err, Toast.LENGTH_LONG).show();
                } else {
                    adapter.setData(list);
                    adapter.filter(selectedGroup, etSearch.getText().toString());
                }
            });
        }).start();
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        try {
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("apikey", ANON_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + com.example.bloodlink.core.SessionManager.getToken(this));

            int code = conn.getResponseCode();
            if (code != 200) throw new Exception("HTTP " + code);

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }
}
