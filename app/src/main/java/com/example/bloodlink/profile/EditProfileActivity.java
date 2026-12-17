package com.example.bloodlink.profile;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.SupabaseConfig;
import com.example.bloodlink.core.models.Profile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.RequestBody;

public class EditProfileActivity extends AppCompatActivity {
    private static final String[] GROUPS = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};

    private EditText etFirst, etLast, etPhone, etCity;
    private Spinner spBlood;
    private ImageView ivAvatar;
    private TextView tvInitials, tvSave;
    private Uri newPhoto;           // photo choisie mais pas encore envoyee
    private String uid;

    private final ActivityResultLauncher<String> picker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    newPhoto = uri;
                    tvInitials.setVisibility(View.INVISIBLE);
                    Glide.with(this).load(uri).centerCrop().into(ivAvatar);
                }
            });

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_edit_profile);
        uid = SessionManager.getUserId(this);

        etFirst = findViewById(R.id.etFirst);
        etLast = findViewById(R.id.etLast);
        etPhone = findViewById(R.id.etPhone);
        etCity = findViewById(R.id.etCity);
        com.example.bloodlink.core.CityPicker.bind(etCity);
        spBlood = findViewById(R.id.spBlood);
        ivAvatar = findViewById(R.id.ivAvatar);
        tvInitials = findViewById(R.id.tvInitials);
        tvSave = findViewById(R.id.btnSave);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, R.layout.item_spinner, GROUPS);
        ad.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spBlood.setAdapter(ad);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.avatarCard).setOnClickListener(v -> picker.launch("image/*"));
        findViewById(R.id.btnChangePhoto).setOnClickListener(v -> picker.launch("image/*"));
        tvSave.setOnClickListener(v -> save());

        load();
    }

    private void load() {
        SupabaseClient.api(this).getProfile("eq." + uid).enqueue(new ApiCallback<List<Profile>>(this) {
            @Override public void onSuccess(List<Profile> l) {
                if (l == null || l.isEmpty()) return;
                Profile p = l.get(0);
                etFirst.setText(p.first_name);
                etLast.setText(p.last_name);
                etPhone.setText(p.phone);
                etCity.setText(p.city);
                for (int i = 0; i < GROUPS.length; i++) if (GROUPS[i].equals(p.blood_group)) spBlood.setSelection(i);
                tvInitials.setText(p.initials());
                if (p.avatar_url != null && !p.avatar_url.isEmpty()) {
                    tvInitials.setVisibility(View.INVISIBLE);
                    Glide.with(EditProfileActivity.this).load(p.avatar_url).centerCrop().into(ivAvatar);
                }
            }
        });
    }

    private void save() {
        String first = etFirst.getText().toString().trim();
        String last = etLast.getText().toString().trim();
        if (first.isEmpty() || last.isEmpty()) {
            Toast.makeText(this, getString(R.string.err_names_required), Toast.LENGTH_SHORT).show();
            return;
        }
        tvSave.setEnabled(false);
        final Map<String, Object> body = new HashMap<>();
        body.put("first_name", first);
        body.put("last_name", last);
        body.put("phone", etPhone.getText().toString().trim());
        body.put("city", etCity.getText().toString().trim());
        body.put("blood_group", spBlood.getSelectedItem().toString());

        if (newPhoto == null) { patch(body); return; }

        byte[] jpg = compress(newPhoto);
        if (jpg == null) { tvSave.setEnabled(true); Toast.makeText(this, getString(R.string.err_photo_unreadable), Toast.LENGTH_SHORT).show(); return; }
        RequestBody rb = RequestBody.create(jpg, MediaType.parse("image/jpeg"));
        SupabaseClient.api(this).uploadAvatar(uid + "/avatar.jpg", rb).enqueue(new ApiCallback<Void>(this) {
            @Override public void onSuccess(Void x) {
                body.put("avatar_url", SupabaseConfig.URL + "/storage/v1/object/public/avatars/" + uid
                        + "/avatar.jpg?v=" + System.currentTimeMillis());   // ?v= evite le cache
                patch(body);
            }
            @Override public void onFail(String m) { tvSave.setEnabled(true); super.onFail(m); }
        });
    }

    private void patch(Map<String, Object> body) {
        SupabaseClient.api(this).updateProfile("eq." + uid, body).enqueue(new ApiCallback<Void>(this) {
            @Override public void onSuccess(Void x) {
                Toast.makeText(EditProfileActivity.this, getString(R.string.profile_updated), Toast.LENGTH_SHORT).show();
                finish();
            }
            @Override public void onFail(String m) { tvSave.setEnabled(true); super.onFail(m); }
        });
    }

    /** Reduit la photo (max 512 px) et la compresse en JPEG 80 %. */
    private byte[] compress(Uri uri) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) { BitmapFactory.decodeStream(in, null, o); }
            int sample = 1;
            while (o.outWidth / (sample * 2) >= 512 && o.outHeight / (sample * 2) >= 512) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(uri)) { bmp = BitmapFactory.decodeStream(in, null, o); }
            if (bmp == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, out);
            return out.toByteArray();
        } catch (Exception e) { return null; }
    }
}
