package com.example.bloodlink.profile;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bloodlink.R;
import com.example.bloodlink.core.LocaleHelper;
import com.example.bloodlink.core.TimeUtils;
import com.example.bloodlink.core.models.RequestItem;

import java.util.List;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.VH> {
    public interface OnClick { void onClick(RequestItem r); }

    private final List<RequestItem> items;
    private final OnClick listener;

    public RequestAdapter(List<RequestItem> items, OnClick l) { this.items = items; this.listener = l; }

    static class VH extends RecyclerView.ViewHolder {
        TextView group, place, status, pill, time, deadline;
        VH(View v) {
            super(v);
            group = v.findViewById(R.id.tvGroup); place = v.findViewById(R.id.tvPlace);
            status = v.findViewById(R.id.tvStatus); pill = v.findViewById(R.id.tvPill); time = v.findViewById(R.id.tvTime);
            deadline = v.findViewById(R.id.tvDeadline);
        }
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_request, p, false));
    }

    @Override public void onBindViewHolder(@NonNull VH h, int i) {
        RequestItem r = items.get(i);
        final android.content.Context ctx = h.itemView.getContext();
        h.group.setText(ctx.getString(R.string.req_group, LocaleHelper.ltr(r.blood_group)));
        h.place.setText(ctx.getString(R.string.req_place,
                r.hospital == null || r.hospital.trim().isEmpty() ? "" : r.hospital.trim() + ", ",
                r.city, String.valueOf(r.quantity)));
        if (r.needed_by != null && !r.needed_by.isEmpty()) {
            h.deadline.setVisibility(View.VISIBLE);
            h.deadline.setText(ctx.getString(R.string.req_before, TimeUtils.dateTime(ctx, r.needed_by)));
        } else {
            h.deadline.setVisibility(View.GONE);
        }
        if (r.isExpired()) {   // date limite depassee et jamais traitee
            h.status.setText(ctx.getString(R.string.status_expired));
            h.status.setTextColor(androidx.core.content.ContextCompat.getColor(h.itemView.getContext(), R.color.bl_gray));
        } else {
            h.status.setText(statusLabel(ctx, r.status));
            h.status.setTextColor(statusColor(h.itemView.getContext(), r.status));
        }
        h.pill.setText(urgencyLabel(ctx, r.urgency));
        h.pill.getBackground().mutate().setTint(
                "Très urgent".equals(r.urgency) ? Color.parseColor("#B71C21")
                        : "Urgent".equals(r.urgency) ? Color.parseColor("#E8454B") : Color.parseColor("#4A3A3D"));
        h.time.setText(TimeUtils.ago(ctx, r.created_at));
        h.itemView.setOnClickListener(v -> listener.onClick(r));
    }

    @Override public int getItemCount() { return items.size(); }

    /** Les valeurs enregistrees en base restent en francais ; seul l'affichage est traduit. */
    static String statusLabel(android.content.Context c, String s) {
        if ("accepte".equals(s)) return c.getString(R.string.status_accepted);
        if ("termine".equals(s)) return c.getString(R.string.status_done);
        if ("annule".equals(s)) return c.getString(R.string.status_cancelled);
        if ("supprime".equals(s)) return c.getString(R.string.status_deleted);
        return c.getString(R.string.status_pending);
    }
    public static String urgencyLabel(android.content.Context c, String u) {
        if ("Très urgent".equals(u)) return c.getString(R.string.urgency_very_urgent);
        if ("Urgent".equals(u)) return c.getString(R.string.urgency_urgent);
        return c.getString(R.string.urgency_normal);
    }
    static int statusColor(android.content.Context c, String s) {
        if ("accepte".equals(s) || "termine".equals(s)) return androidx.core.content.ContextCompat.getColor(c, R.color.bl_green);
        if ("annule".equals(s) || "supprime".equals(s)) return androidx.core.content.ContextCompat.getColor(c, R.color.bl_gray);
        return androidx.core.content.ContextCompat.getColor(c, R.color.bl_amber);
    }
}
