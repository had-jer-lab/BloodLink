package com.example.bloodlink.notifications;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bloodlink.R;
import com.example.bloodlink.core.TimeUtils;
import com.example.bloodlink.core.models.Notification;

import java.util.List;

/** Liste des notifications (table Supabase "notifications") : point rouge = non lue. */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {
    public interface OnClick { void onClick(Notification n, int position); }

    private final List<Notification> items;
    private final OnClick listener;

    public NotificationAdapter(List<Notification> items, OnClick l) { this.items = items; this.listener = l; }

    static class VH extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView title, body, time;
        View dot;
        VH(View v) {
            super(v);
            icon = v.findViewById(R.id.ivIcon);
            title = v.findViewById(R.id.tvTitle);
            body = v.findViewById(R.id.tvBody);
            time = v.findViewById(R.id.tvTime);
            dot = v.findViewById(R.id.vDot);
        }
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_notification, p, false));
    }

    @Override public void onBindViewHolder(@NonNull VH h, int i) {
        Notification n = items.get(i);
        h.icon.setImageResource(iconFor(n.type));
        h.title.setText(n.title == null ? "" : n.title);
        boolean hasBody = n.body != null && !n.body.trim().isEmpty();
        h.body.setVisibility(hasBody ? View.VISIBLE : View.GONE);
        if (hasBody) h.body.setText(n.body);
        h.time.setText(TimeUtils.ago(n.created_at));
        h.dot.setVisibility(n.is_read ? View.INVISIBLE : View.VISIBLE);
        h.itemView.setAlpha(n.is_read ? 0.7f : 1f);
        h.itemView.setOnClickListener(v -> {
            int pos = h.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) listener.onClick(items.get(pos), pos);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    /** Types ecrits par les triggers SQL (voir supabase/notifications.sql). */
    static int iconFor(String type) {
        if ("new_request".equals(type)) return R.drawable.ic_blood_drop;
        if ("request_published".equals(type)) return R.drawable.ic_list;
        if ("donor_response".equals(type)) return R.drawable.ic_person;
        if ("request_status".equals(type)) return R.drawable.ic_info;
        return R.drawable.ic_bell;
    }
}
