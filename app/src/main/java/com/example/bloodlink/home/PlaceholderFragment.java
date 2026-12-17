package com.example.bloodlink.home;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.bloodlink.R;

/** Onglet « bientot disponible » en attendant le fragment du collegue concerne. */
public class PlaceholderFragment extends Fragment {
    private static final String ARG_TITLE = "title";

    public static PlaceholderFragment of(String title) {
        PlaceholderFragment f = new PlaceholderFragment();
        Bundle b = new Bundle();
        b.putString(ARG_TITLE, title);
        f.setArguments(b);
        return f;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle s) {
        FrameLayout root = new FrameLayout(requireContext());
        root.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bl_bg));
        TextView t = new TextView(requireContext());
        String title = getArguments() == null ? "" : getArguments().getString(ARG_TITLE, "");
        t.setText(title + "\n\n" + getString(R.string.coming_soon));
        t.setGravity(Gravity.CENTER);
        t.setTextColor(ContextCompat.getColor(requireContext(), R.color.bl_gray));
        t.setTextSize(18);
        root.addView(t, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return root;
    }
}
