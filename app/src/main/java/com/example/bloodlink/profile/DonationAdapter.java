package com.example.bloodlink.profile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bloodlink.R;
import com.example.bloodlink.core.TimeUtils;
import com.example.bloodlink.core.models.Donation;

import java.util.List;

public class DonationAdapter extends RecyclerView.Adapter<DonationAdapter.VH> {
    private final List<Donation> items;
    public DonationAdapter(List<Donation> items) { this.items = items; }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, place, date;
        VH(View v) {
            super(v);
            title = v.findViewById(R.id.tvTitle); place = v.findViewById(R.id.tvPlace); date = v.findViewById(R.id.tvDate);
        }
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_donation, p, false));
    }

    @Override public void onBindViewHolder(@NonNull VH h, int i) {
        Donation d = items.get(i);
        android.content.Context ctx = h.itemView.getContext();
        String bg = com.example.bloodlink.core.LocaleHelper.ltr(d.blood_group == null ? "" : d.blood_group);
        h.title.setText(ctx.getString("recu".equals(d.status) ? R.string.don_received : R.string.don_given, bg));
        h.place.setText((d.place == null ? "" : d.place + " – ") + (d.city == null ? "" : d.city));
        h.date.setText(TimeUtils.date(ctx, d.donated_at));
    }

    @Override public int getItemCount() { return items.size(); }
}
