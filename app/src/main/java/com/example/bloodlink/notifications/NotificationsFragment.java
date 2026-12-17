package com.example.bloodlink.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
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
import com.example.bloodlink.core.models.Notification;
import com.example.bloodlink.core.models.RequestItem;
import com.example.bloodlink.requests.RequestActions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Onglet « Alertes » : remplace le PlaceholderFragment qui occupait cet emplacement.
 * Lit la table Supabase "notifications" (une ligne = une notification d'un utilisateur ; les lignes
 * sont creees cote serveur par les triggers de supabase/notifications.sql, jamais par l'application).
 */
public class NotificationsFragment extends Fragment {
    private final List<Notification> items = new ArrayList<>();
    private NotificationAdapter adapter;
    private TextView empty, btnMarkAll;
    private ProgressBar progress;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle s) {
        return inf.inflate(R.layout.fragment_notifications, parent, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        ((TextView) v.findViewById(R.id.title)).setText(getString(R.string.notifications));
        empty = v.findViewById(R.id.empty);
        btnMarkAll = v.findViewById(R.id.btnMarkAll);
        progress = v.findViewById(R.id.progress);

        v.findViewById(R.id.btnBack).setOnClickListener(x ->
                ((MainActivity) requireActivity()).selectTab(R.id.nav_home));

        RecyclerView rv = v.findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NotificationAdapter(items, this::onItemClick);
        rv.setAdapter(adapter);

        btnMarkAll.setOnClickListener(x -> markAllRead());
    }

    @Override public void onResume() { super.onResume(); load(); }

    private void load() {
        String uid = SessionManager.getUserId(requireContext());
        if (uid == null) return;
        progress.setVisibility(View.VISIBLE);
        SupabaseClient.api(requireContext()).getNotifications("eq." + uid)
                .enqueue(new ApiCallback<List<Notification>>(requireContext()) {
                    @Override public void onSuccess(List<Notification> list) {
                        if (!isAdded()) return;
                        progress.setVisibility(View.GONE);
                        items.clear();
                        if (list != null) items.addAll(list);
                        adapter.notifyDataSetChanged();
                        empty.setText(getString(R.string.no_notifications));
                        refreshState();
                        refreshBadge();
                    }
                    @Override public void onFail(String message) {
                        if (!isAdded()) return;
                        progress.setVisibility(View.GONE);
                        if (handleExpired(message)) return;
                        empty.setText(getString(R.string.err_load_notifs));
                        refreshState();
                    }
                });
    }

    private void refreshState() {
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        btnMarkAll.setVisibility(unreadCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private int unreadCount() {
        int c = 0;
        for (Notification n : items) if (!n.is_read) c++;
        return c;
    }

    private void refreshBadge() {
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).refreshBadge();
    }

    /** Un appui : marque comme lue puis ouvre la demande concernee. */
    private void onItemClick(final Notification n, final int position) {
        if (!n.is_read) {
            n.is_read = true;                       // mise a jour immediate, annulee si le serveur refuse
            adapter.notifyItemChanged(position);
            refreshState();
            Map<String, Object> body = new HashMap<>();
            body.put("is_read", true);
            SupabaseClient.api(requireContext()).markNotificationRead("eq." + n.id, body)
                    .enqueue(new ApiCallback<Void>(requireContext()) {
                        @Override public void onSuccess(Void x) { if (isAdded()) refreshBadge(); }
                        @Override public void onFail(String m) {
                            if (!isAdded()) return;
                            n.is_read = false;
                            adapter.notifyDataSetChanged();
                            refreshState();
                        }
                    });
        }
        if (n.sender_id != null) RequestActions.showProfile(requireContext(), n.sender_id, n.request_id);
        else openRequest(n);
    }

    /** Charge la demande liee a la notification et affiche ses options (voir RequestActions). */
    private void openRequest(final Notification n) {
        if (n.request_id == null) return;   // demande supprimee : rien a ouvrir
        Map<String, String> filters = new HashMap<>();
        filters.put("id", "eq." + n.request_id);
        SupabaseClient.api(requireContext()).getRequests(filters)
                .enqueue(new ApiCallback<List<RequestItem>>(requireContext()) {
                    @Override public void onSuccess(List<RequestItem> list) {
                        if (!isAdded()) return;
                        if (list == null || list.isEmpty()) {
                            Toast.makeText(requireContext(), getString(R.string.request_gone), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if ("interesse".equals(n.type)) RequestActions.showInterested(requireContext(), list.get(0), null);
                        else RequestActions.show(requireContext(), list.get(0), null);
                    }
                });
    }

    private void markAllRead() {
        String uid = SessionManager.getUserId(requireContext());
        if (uid == null || unreadCount() == 0) return;
        for (Notification n : items) n.is_read = true;
        adapter.notifyDataSetChanged();
        refreshState();
        Map<String, Object> body = new HashMap<>();
        body.put("is_read", true);
        SupabaseClient.api(requireContext()).markAllNotificationsRead("eq." + uid, "eq.false", body)
                .enqueue(new ApiCallback<Void>(requireContext()) {
                    @Override public void onSuccess(Void x) { if (isAdded()) refreshBadge(); }
                    @Override public void onFail(String m) { if (isAdded()) load(); }   // recharge l'etat reel du serveur
                });
    }

    /** Jeton expire (401) : retour a la connexion (meme comportement que HomeFragment). */
    private boolean handleExpired(String message) {
        if (!isAdded() || !ApiCallback.isExpired(requireContext(), message)) return false;
        SessionManager.clear(requireContext());
        Toast.makeText(requireContext(), getString(R.string.err_session_expired), Toast.LENGTH_LONG).show();
        AuthNavigation.openLogin(requireActivity());
        return true;
    }
}
