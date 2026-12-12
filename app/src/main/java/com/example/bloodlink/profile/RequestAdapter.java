package com.example.bloodlink.profile;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bloodlink.R;
import com.example.bloodlink.core.TimeUtils;
import com.example.bloodlink.core.models.RequestItem;

import java.util.List;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.VH> {
    public interface OnClick { void onClick(RequestItem r); }

    private final List<RequestItem> items;
    private final OnClick listener;

    public RequestAdapter(List<RequestItem> items, OnClick l) { this.items = items; this.listener = l; }

    static class VH extends RecyclerView.ViewHolder {
        TextView group, place, status, pill, time;
        VH(View v) {
            super(v);
            group = v.findViewById(R.id.tvGroup); place = v.findViewById(R.id.tvPlace);
            status = v.findViewById(R.id.tvStatus); pill = v.findViewById(R.id.tvPill); time = v.findViewById(R.id.tvTime);
        }
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_request, p, false));
    }

    @Override public void onBindViewHolder(@NonNull VH h, int i) {
        RequestItem r = items.get(i);
        h.group.setText("Groupe : " + r.blood_group);
        h.place.setText("Lieu : " + r.city + " • " + r.quantity + " poche(s)");
        h.status.setText(statusLabel(r.status));
        h.status.setTextColor(statusColor(h.itemView.getContext(), r.status));
        h.pill.setText(r.urgency);
        h.pill.getBackground().mutate().setTint(
                "Très urgent".equals(r.urgency) ? Color.parseColor("#B71C21")
                        : "Urgent".equals(r.urgency) ? Color.parseColor("#E8454B") : Color.parseColor("#4A3A3D"));
        h.time.setText(TimeUtils.ago(r.created_at));
        h.itemView.setOnClickListener(v -> listener.onClick(r));
    }

    @Override public int getItemCount() { return items.size(); }

    static String statusLabel(String s) {
        if ("accepte".equals(s)) return "Accepté";
        if ("termine".equals(s)) return "Terminé";
        if ("annule".equals(s)) return "Annulé";
        return "En attente";
    }
    static int statusColor(android.content.Context c, String s) {
        if ("accepte".equals(s) || "termine".equals(s)) return androidx.core.content.ContextCompat.getColor(c, R.color.bl_green);
        if ("annule".equals(s)) return androidx.core.content.ContextCompat.getColor(c, R.color.bl_gray);
        return androidx.core.content.ContextCompat.getColor(c, R.color.bl_amber);
    }
}
