package com.example.bloodlink.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.bloodlink.R;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.models.Profile;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Onglet "Profil" : a mettre dans le BottomNavigation de MainActivity. */
public class ProfileFragment extends Fragment {

    private TextView tvInitials, tvName, tvBlood;
    private ImageView ivAvatar;
    private SwitchMaterial swAvail;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle s) {
        return inf.inflate(R.layout.fragment_profile, parent, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        tvInitials = v.findViewById(R.id.tvInitials);
        tvName = v.findViewById(R.id.tvName);
        tvBlood = v.findViewById(R.id.tvBlood);
        ivAvatar = v.findViewById(R.id.ivAvatar);
        swAvail = v.findViewById(R.id.swAvail);

        v.findViewById(R.id.btnBack).setOnClickListener(x ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        v.findViewById(R.id.btnClock).setOnClickListener(x -> open(HistoryActivity.class));
        v.findViewById(R.id.btnEditAvatar).setOnClickListener(x -> open(EditProfileActivity.class));
        v.findViewById(R.id.avatarCard).setOnClickListener(x -> open(EditProfileActivity.class));
        v.findViewById(R.id.rowEdit).setOnClickListener(x -> open(EditProfileActivity.class));
        v.findViewById(R.id.rowRequests).setOnClickListener(x -> open(MyRequestsActivity.class));
        v.findViewById(R.id.rowHistory).setOnClickListener(x -> open(HistoryActivity.class));
        v.findViewById(R.id.rowSettings).setOnClickListener(x -> open(SettingsActivity.class));
        v.findViewById(R.id.rowHelp).setOnClickListener(x -> open(HelpSupportActivity.class));
        v.findViewById(R.id.rowLogout).setOnClickListener(x -> confirmLogout());
    }

    @Override public void onResume() { super.onResume(); loadProfile(); }   // recharge apres modification

    private void open(Class<?> c) { startActivity(new Intent(requireContext(), c)); }

    private void loadProfile() {
        String uid = SessionManager.getUserId(requireContext());
        if (uid == null) return;
        SupabaseClient.api(requireContext()).getProfile("eq." + uid)
                .enqueue(new ApiCallback<List<Profile>>(requireContext()) {
                    @Override public void onSuccess(List<Profile> list) {
                        if (!isAdded() || list == null || list.isEmpty()) return;
                        bind(list.get(0));
                    }
                });
    }

    private void bind(Profile p) {
        tvName.setText(p.fullName(requireContext()));
        tvInitials.setText(p.initials());
        tvBlood.setText(p.blood_group == null ? "—" : p.blood_group);
        if (p.avatar_url != null && !p.avatar_url.isEmpty()) {
            tvInitials.setVisibility(View.INVISIBLE);
            Glide.with(this).load(p.avatar_url).centerCrop().into(ivAvatar);
        } else {
            tvInitials.setVisibility(View.VISIBLE);
            ivAvatar.setImageDrawable(null);
        }
        // evite de declencher l'API quand on initialise le switch
        swAvail.setOnCheckedChangeListener(null);
        swAvail.setChecked(p.is_available == null || p.is_available);
        swAvail.setOnCheckedChangeListener((CompoundButton b, boolean checked) -> {
            Map<String, Object> body = new HashMap<>();
            body.put("is_available", checked);
            SupabaseClient.api(requireContext())
                    .updateProfile("eq." + SessionManager.getUserId(requireContext()), body)
                    .enqueue(new ApiCallback<Void>(requireContext()) {
                        @Override public void onSuccess(Void x) { }
                        @Override public void onFail(String m) { super.onFail(m); if (isAdded()) loadProfile(); }
                    });
        });
    }

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.logout)).setMessage(getString(R.string.logout_confirm))
                .setNegativeButton(getString(R.string.cancel), null)
                .setPositiveButton(getString(R.string.logout_btn), (d, w) -> {
                    SessionManager.clear(requireContext());
                    // >>> REMPLACER par l'Activity de connexion de ton collegue :
                    Intent i = new Intent(requireContext(), com.example.bloodlink.auth.LoginActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                }).show();
    }
}
