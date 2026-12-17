package com.example.bloodlink.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bloodlink.MainActivity;
import com.example.bloodlink.R;
import com.example.bloodlink.auth.AuthNavigation;
import com.example.bloodlink.core.ApiCallback;
import com.example.bloodlink.core.SessionManager;
import com.example.bloodlink.core.SupabaseClient;
import com.example.bloodlink.core.TimeUtils;
import com.example.bloodlink.core.models.Profile;
import com.example.bloodlink.core.models.RequestItem;
import com.example.bloodlink.profile.RequestAdapter;
import com.example.bloodlink.requests.RequestActions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** Onglet « Accueil » : salutation, raccourcis et dernieres demandes de sang (donnees Supabase). */
public class HomeFragment extends Fragment {
    private static final int MAX_REQUESTS = 5;

    private TextView tvHello, tvEmpty;
    private final List<RequestItem> items = new ArrayList<>();
    private RequestAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle s) {
        return inf.inflate(R.layout.fragment_home, parent, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        tvHello = v.findViewById(R.id.tvHello);
        tvEmpty = v.findViewById(R.id.tvEmpty);

        RecyclerView rv = v.findViewById(R.id.rvRequests);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setNestedScrollingEnabled(false);
        adapter = new RequestAdapter(items, r -> {
            if (r.user_id != null && r.user_id.equals(SessionManager.getUserId(requireContext()))) openMyRequests();
            else RequestActions.show(requireContext(), r, this::loadRequests);
        });
        rv.setAdapter(adapter);

        v.findViewById(R.id.btnBell).setOnClickListener(x -> goTo(R.id.nav_notifications));
        v.findViewById(R.id.banner).setOnClickListener(x -> goTo(R.id.nav_publish));
        v.findViewById(R.id.tileSearch).setOnClickListener(x -> goTo(R.id.nav_search));
        v.findViewById(R.id.tilePublish).setOnClickListener(x -> goTo(R.id.nav_publish));
        v.findViewById(R.id.tileNotifs).setOnClickListener(x -> goTo(R.id.nav_notifications));
        v.findViewById(R.id.tileProfile).setOnClickListener(x -> goTo(R.id.nav_profile));
        v.findViewById(R.id.btnSeeAll).setOnClickListener(x -> openMyRequests());
    }

    @Override
    public void onResume() {
        super.onResume();
        loadGreeting();
        loadRequests();
    }

    private void openMyRequests() {
        startActivity(new android.content.Intent(requireContext(),
                com.example.bloodlink.profile.MyRequestsActivity.class));
    }

    private void goTo(int tabId) {
        ((MainActivity) requireActivity()).selectTab(tabId);
    }

    /** « Bonjour <prenom> » depuis la table profiles. */
    private void loadGreeting() {
        String uid = SessionManager.getUserId(requireContext());
        SupabaseClient.api(requireContext()).getProfile("eq." + uid)
                .enqueue(new ApiCallback<List<Profile>>(requireContext()) {
                    @Override public void onSuccess(List<Profile> l) {
                        if (!isAdded() || l == null || l.isEmpty()) return;
                        String f = l.get(0).first_name;
                        tvHello.setText(f == null || f.isEmpty() ? getString(R.string.home_hello_default) : getString(R.string.home_hello, f));
                    }
                    @Override public void onFail(String message) { handleExpired(message); }
                });
    }

    private void loadRequests() {
        Map<String, String> filters = new HashMap<>();
        filters.put("status", "eq.en_attente");                                            // ni terminees ni annulees
        filters.put("or", "(needed_by.is.null,needed_by.gt." + TimeUtils.nowIso() + ")");   // ni expirees
        SupabaseClient.api(requireContext()).getRequests(filters)
                .enqueue(new ApiCallback<List<RequestItem>>(requireContext()) {
                    @Override public void onSuccess(List<RequestItem> list) {
                        if (!isAdded()) return;
                        items.clear();
                        if (list != null) items.addAll(list.subList(0, Math.min(MAX_REQUESTS, list.size())));
                        adapter.notifyDataSetChanged();
                        tvEmpty.setText(getString(R.string.no_requests));
                        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onFail(String message) {
                        if (!isAdded()) return;
                        if (handleExpired(message)) return;
                        tvEmpty.setText(getString(R.string.err_load_requests));
                        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                });
    }

    /** Jeton expire (401) : retour a la connexion. */
    private boolean handleExpired(String message) {
        if (!isAdded() || !ApiCallback.isExpired(requireContext(), message)) return false;
        SessionManager.clear(requireContext());
        Toast.makeText(requireContext(), getString(R.string.err_session_expired), Toast.LENGTH_LONG).show();
        AuthNavigation.openLogin(requireActivity());
        return true;
    }
}
