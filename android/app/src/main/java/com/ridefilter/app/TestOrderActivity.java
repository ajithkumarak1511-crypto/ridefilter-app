package com.ridefilter.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class TestOrderActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 80, 48, 48);
        box.setBackgroundColor(Color.parseColor("#121212"));

        TextView tv = new TextView(this);
        tv.setText("TEST ORDER: ₹95 · 0.8 Km · Anna Nagar to T. Nagar");
        tv.setTextColor(Color.parseColor("#F5B727"));
        tv.setTextSize(18f);

        TextView status = new TextView(this);
        status.setText("Waiting for Accessibility click...");
        status.setTextColor(Color.WHITE);
        status.setPadding(0, 24, 0, 32);

        Button acceptBtn = new Button(this);
        acceptBtn.setText("Accept");
        acceptBtn.setAllCaps(false);
        acceptBtn.setBackgroundColor(Color.parseColor("#F5B727"));
        acceptBtn.setTextColor(Color.BLACK);
        acceptBtn.setOnClickListener(v -> status.setText("ACCEPTED BY ACCESSIBILITY!"));

        Button backBtn = new Button(this);
        backBtn.setText("Back");
        backBtn.setAllCaps(false);
        backBtn.setOnClickListener(v -> finish());

        box.addView(tv);
        box.addView(status);
        box.addView(acceptBtn);
        box.addView(backBtn);
        setContentView(box);
    }
}
