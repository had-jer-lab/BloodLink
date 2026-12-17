package com.example.bloodlink.auth;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.bloodlink.R;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.models.LoginResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SignUpActivity extends AppCompatActivity {
    private String[] groups;   // 1er element = indication « Groupe sanguin » (dans la langue courante)

    private EditText etFirst, etLast, etEmail, etPhone, etCity, etPassword, etConfirm;
    private Spinner spBlood;
    private TextView errFirst, errLast, errEmail, errPhone, errCity, errBlood, errPassword, errConfirm, btnSignUp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);
        groups = new String[]{getString(R.string.signup_group_hint), "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};

        ((TextView) findViewById(R.id.title)).setText(getString(R.string.signup_title));   // titre de la barre bl_topbar
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        etFirst = findViewById(R.id.etFirst);       errFirst = findViewById(R.id.errFirst);
        etLast = findViewById(R.id.etLast);         errLast = findViewById(R.id.errLast);
        etEmail = findViewById(R.id.etEmail);       errEmail = findViewById(R.id.errEmail);
        etPhone = findViewById(R.id.etPhone);       errPhone = findViewById(R.id.errPhone);
        etCity = findViewById(R.id.etCity);
        com.example.bloodlink.core.CityPicker.bind(etCity);         errCity = findViewById(R.id.errCity);
        spBlood = findViewById(R.id.spBlood);       errBlood = findViewById(R.id.errBlood);
        etPassword = findViewById(R.id.etPassword); errPassword = findViewById(R.id.errPassword);
        etConfirm = findViewById(R.id.etConfirm);   errConfirm = findViewById(R.id.errConfirm);
        btnSignUp = findViewById(R.id.btnSignUp);

        AuthUi.watch(etFirst, errFirst);   AuthUi.watch(etLast, errLast);
        AuthUi.watch(etEmail, errEmail);   AuthUi.watch(etPhone, errPhone);
        AuthUi.watch(etCity, errCity);     AuthUi.watch(etPassword, errPassword);
        AuthUi.watch(etConfirm, errConfirm);
        AuthUi.bindEye(findViewById(R.id.eyePassword), etPassword);
        AuthUi.bindEye(findViewById(R.id.eyeConfirm), etConfirm);
        setupBloodSpinner();

        btnSignUp.setOnClickListener(v -> attemptSignUp());
        findViewById(R.id.tvLogin).setOnClickListener(v -> finish());
    }

    /** Liste des groupes : le 1er element est l'indication grisee (non selectionnable). */
    private void setupBloodSpinner() {
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, R.layout.item_spinner, groups) {
            @Override public View getView(int pos, View v, ViewGroup p) {
                TextView t = (TextView) super.getView(pos, v, p);
                t.setTextColor(ContextCompat.getColor(getContext(), pos == 0 ? R.color.bl_gray : R.color.bl_text));
                return t;
            }
            @Override public View getDropDownView(int pos, View v, ViewGroup p) {
                TextView t = (TextView) super.getDropDownView(pos, v, p);
                t.setTextColor(ContextCompat.getColor(getContext(), pos == 0 ? R.color.bl_gray : R.color.bl_text));
                return t;
            }
            @Override public boolean isEnabled(int pos) { return pos != 0; }
        };
        ad.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spBlood.setAdapter(ad);
        spBlood.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> a, View v, int pos, long id) {
                if (pos > 0) AuthUi.clear(spBlood, errBlood);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> a) {}
        });
    }

    private void attemptSignUp() {
        String first = etFirst.getText().toString().trim();
        String last = etLast.getText().toString().trim();
        String email = etEmail.getText().toString().trim().toLowerCase();
        String phone = AuthRules.normalizePhone(etPhone.getText().toString());
        String city = etCity.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirm.getText().toString();
        boolean ok = true;

        if (first.isEmpty()) { AuthUi.error(etFirst, errFirst, getString(R.string.err_first_required)); ok = false; }
        else if (!AuthRules.isName(first)) { AuthUi.error(etFirst, errFirst, getString(R.string.err_first_invalid)); ok = false; }

        if (last.isEmpty()) { AuthUi.error(etLast, errLast, getString(R.string.err_last_required)); ok = false; }
        else if (!AuthRules.isName(last)) { AuthUi.error(etLast, errLast, getString(R.string.err_last_invalid)); ok = false; }

        if (email.isEmpty()) { AuthUi.error(etEmail, errEmail, getString(R.string.err_email_required2)); ok = false; }
        else if (!AuthRules.isEmail(email)) { AuthUi.error(etEmail, errEmail, getString(R.string.err_email_invalid2)); ok = false; }

        if (phone.isEmpty()) { AuthUi.error(etPhone, errPhone, getString(R.string.err_phone_required)); ok = false; }
        else if (!AuthRules.isPhone(phone)) { AuthUi.error(etPhone, errPhone, getString(R.string.err_phone_invalid)); ok = false; }

        if (city.length() < 2) { AuthUi.error(etCity, errCity, getString(R.string.err_city_required)); ok = false; }

        if (spBlood.getSelectedItemPosition() == 0) { AuthUi.error(spBlood, errBlood, getString(R.string.err_blood_required)); ok = false; }

        if (password.isEmpty()) { AuthUi.error(etPassword, errPassword, getString(R.string.err_password_required2)); ok = false; }
        else if (!AuthRules.isStrongPassword(password)) { AuthUi.error(etPassword, errPassword, getString(R.string.err_password_weak_rule)); ok = false; }

        if (confirm.isEmpty()) { AuthUi.error(etConfirm, errConfirm, getString(R.string.err_confirm_required)); ok = false; }
        else if (!confirm.equals(password)) { AuthUi.error(etConfirm, errConfirm, getString(R.string.err_password_mismatch)); ok = false; }

        if (!ok) return;

        // memes cles que AuthHelper.signUp de Dounia : le trigger SQL les copie dans la table profiles
        Map<String, Object> data = new HashMap<>();
        data.put("first_name", first);
        data.put("last_name", last);
        data.put("phone", phone);
        data.put("blood_group", spBlood.getSelectedItem().toString());
        data.put("city", city);
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("data", data);

        AuthUi.setBusy(btnSignUp, true, getString(R.string.signup_btn), getString(R.string.signup_busy));
        AuthClient.api().signUp(body).enqueue(new Callback<LoginResponse>() {
            @Override public void onResponse(Call<LoginResponse> c, Response<LoginResponse> r) {
                AuthUi.setBusy(btnSignUp, false, getString(R.string.signup_btn), getString(R.string.signup_busy));
                if (r.isSuccessful()) {
                    LoginResponse b = r.body();
                    if (b != null && b.access_token != null && b.user != null) {
                        // confirmation d'email desactivee : le compte est deja connecte
                        SessionManager.save(SignUpActivity.this, b.access_token, b.refresh_token, b.user.id, b.user.email);
                        Toast.makeText(SignUpActivity.this, getString(R.string.signup_ok), Toast.LENGTH_SHORT).show();
                        AuthNavigation.openHome(SignUpActivity.this);
                    } else {
                        // confirmation d'email activee : pas de session tant que le lien n'est pas ouvert
                        Toast.makeText(SignUpActivity.this,
                                getString(R.string.signup_confirm_mail), Toast.LENGTH_LONG).show();
                        finish();   // retour a l'ecran de connexion
                    }
                    return;
                }
                String code = AuthErrors.code(r);
                String msg = AuthErrors.message(r).toLowerCase();
                if (code.equals("user_already_exists") || code.equals("email_exists") || msg.contains("already registered")) {
                    AuthUi.error(etEmail, errEmail, getString(R.string.err_email_exists));
                } else if (code.equals("weak_password")) {
                    AuthUi.error(etPassword, errPassword, getString(R.string.err_password_weak));
                } else if (code.contains("rate_limit")) {
                    Toast.makeText(SignUpActivity.this, getString(R.string.err_rate_limit), Toast.LENGTH_LONG).show();
                } else if (r.code() >= 500) {
                    Toast.makeText(SignUpActivity.this, getString(R.string.err_server_signup, String.valueOf(r.code())), Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(SignUpActivity.this, getString(R.string.err_signup_failed, String.valueOf(r.code())), Toast.LENGTH_LONG).show();
                }
            }
            @Override public void onFailure(Call<LoginResponse> c, Throwable t) {
                AuthUi.setBusy(btnSignUp, false, getString(R.string.signup_btn), getString(R.string.signup_busy));
                Toast.makeText(SignUpActivity.this, getString(R.string.err_no_internet), Toast.LENGTH_LONG).show();
            }
        });
    }
}
