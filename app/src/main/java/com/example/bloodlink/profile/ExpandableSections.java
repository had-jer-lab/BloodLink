package com.example.bloodlink.profile;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.bloodlink.R;

/** Remplit un LinearLayout avec des sections qui s'ouvrent/se ferment au clic : {{titre, texte}, ...} */
public class ExpandableSections {
    public static void fill(Context c, LinearLayout box, String[][] data) {
        for (String[] qa : data) {
            View item = LayoutInflater.from(c).inflate(R.layout.item_faq, box, false);
            final TextView ans = item.findViewById(R.id.tvAnswer);
            ((TextView) item.findViewById(R.id.tvQuestion)).setText(qa[0]);
            ans.setText(qa[1]);
            item.setOnClickListener(v ->
                    ans.setVisibility(ans.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
            box.addView(item);
        }
    }
}
