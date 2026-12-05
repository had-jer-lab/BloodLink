package com.example.bloodlink.profile;

import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentContainerView;

import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.AuthHelper;
import com.example.bloodlink.core.SessionManager;

/**
 * Activity de TEST pour travailler seule, sans attendre les autres.
 * Si aucun compte n'est connecte, demande email/mot de passe (compte cree dans Supabase).
 * Quand tout est integre dans MainActivity, cette classe n'est plus necessaire.
 */
public class ProfileActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_profile_host);
        if (!SessionManager.isLoggedIn(this)) devLogin();
        else show();
    }

    private void show() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.host, new ProfileFragment()).commitAllowingStateLoss();
    }

    private void devLogin() {
        final EditText email = new EditText(this);
        email.setHint("Email");
        email.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        final EditText pass = new EditText(this);
        pass.setHint("Mot de passe");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 16, 48, 0);
        box.addView(email);
        box.addView(pass);
        new AlertDialog.Builder(this).setTitle("Connexion (test)").setView(box).setCancelable(false)
                .setPositiveButton("OK", (d, w) ->
                        AuthHelper.login(this, email.getText().toString().trim(), pass.getText().toString(),
                                new ApiCallback<Void>(this) {
                                    @Override public void onSuccess(Void x) { show(); }
                                    @Override public void onFail(String m) {
                                        Toast.makeText(ProfileActivity.this, m, Toast.LENGTH_LONG).show();
                                        devLogin();
                                    }
                                })).show();
    }
}
