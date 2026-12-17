package com.example.bloodlink.profile;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodlink.R;

public class AboutActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_about);
        ((TextView) findViewById(R.id.title)).setText(getString(R.string.about_title));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }
}
