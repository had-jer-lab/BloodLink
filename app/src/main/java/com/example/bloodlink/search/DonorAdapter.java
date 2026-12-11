package com.example.bloodlink.search;
import com.example.bloodlink.R;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class DonorAdapter extends RecyclerView.Adapter<DonorAdapter.VH> {

    private final List<Donor> all = new ArrayList<>();
    private final List<Donor> shown = new ArrayList<>();
    private final int[] colors = {
            Color.parseColor("#C62828"), Color.parseColor("#8E24AA"),
            Color.parseColor("#1976D2"), Color.parseColor("#2E9E4F"),
            Color.parseColor("#D9822B")
    };

    public DonorAdapter(List<Donor> list) {
        all.addAll(list);
        shown.addAll(list);
    }

    // تعويض كل البيانات (بعد التحميل من Supabase)
    public void setData(List<Donor> list) {
        all.clear();
        all.addAll(list);
        shown.clear();
        shown.addAll(list);
        notifyDataSetChanged();
    }

    // فلترة حسب الفصيلة والنص
    public void filter(String group, String query) {
        shown.clear();
        String q = query.toLowerCase();
        for (Donor d : all) {
            boolean okGroup = group.equals("Tous") || d.bloodType.equals(group);
            boolean okQuery = q.isEmpty()
                    || d.bloodType.toLowerCase().contains(q)
                    || d.name.toLowerCase().contains(q)
                    || d.city.toLowerCase().contains(q);
            if (okGroup && okQuery) shown.add(d);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_donor, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Donor d = shown.get(position);
        h.tvInitials.setText(d.getInitials());
        h.tvInitials.getBackground().mutate().setTint(colors[position % colors.length]);
        h.tvName.setText(d.name);
        h.tvInfo.setText(d.bloodType + " • " + d.city);
        h.tvStatus.setVisibility(d.available ? View.VISIBLE : View.INVISIBLE);


        boolean canCall = d.showPhone && d.phone != null && !d.phone.trim().isEmpty();
        h.btnCall.setVisibility(canCall ? View.VISIBLE : View.GONE);
        h.btnCall.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + d.phone.trim()));
            v.getContext().startActivity(i);
        });
    }

    @Override
    public int getItemCount() { return shown.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvInitials, tvName, tvInfo, tvStatus;
        ImageView btnCall;

        VH(View v) {
            super(v);
            tvInitials = v.findViewById(R.id.tvInitials);
            tvName = v.findViewById(R.id.tvName);
            tvInfo = v.findViewById(R.id.tvInfo);
            tvStatus = v.findViewById(R.id.tvStatus);
            btnCall = v.findViewById(R.id.btnCall);
        }
    }
}
