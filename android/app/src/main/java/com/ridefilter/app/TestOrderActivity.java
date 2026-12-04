package com.ridefilter.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class TestOrderActivity extends Activity {
    private TextView resultView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0F0F0E"));
        root.setPadding(dp(20), dp(20), dp(20), dp(20));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor("#1C1C19"));
        gd.setCornerRadius(dp(16));
        gd.setStroke(dp(2), Color.parseColor("#F5B727"));
        card.setBackground(gd);
        card.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView tag = new TextView(this);
        tag.setText("TEST RIDE REQUEST · RAPIDO CAPTAIN");
        tag.setTextColor(Color.parseColor("#F5B727"));
        tag.setTextSize(11f);
        tag.setTypeface(Typeface.DEFAULT_BOLD);

        TextView fare = new TextView(this);
        fare.setText("₹95 (Cash)");
        fare.setTextColor(Color.parseColor("#F5F5F3"));
        fare.setTextSize(28f);
        fare.setTypeface(Typeface.DEFAULT_BOLD);
        fare.setPadding(0, dp(6), 0, dp(6));

        TextView dist = new TextView(this);
        dist.setText("0.8 Km · Pickup: Anna Nagar\n3.4 Km · Drop: T. Nagar");
        dist.setTextColor(Color.parseColor("#D5D3C8"));
        dist.setTextSize(14f);
        dist.setLineSpacing(dp(4), 1f);
        dist.setPadding(0, 0, 0, dp(14));

        resultView = new TextView(this);
        resultView.setText("Waiting for Accessibility Service...");
        resultView.setTextColor(Color.parseColor("#9C9A90"));
        resultView.setTextSize(12f);
        resultView.setPadding(0, 0, 0, dp(12));

        Button acceptBtn = new Button(this);
        acceptBtn.setText("Accept");
        acceptBtn.setAllCaps(false);
        acceptBtn.setTextSize(15f);
        acceptBtn.setTypeface(Typeface.DEFAULT_BOLD);
        acceptBtn.setTextColor(Color.parseColor("#0F0F0E"));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#F5B727"));
        btnBg.setCornerRadius(dp(12));
        acceptBtn.setBackground(btnBg);
        acceptBtn.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        ));
        acceptBtn.setOnClickListener(v -> {
            resultView.setText("ACCEPTED! Accessibility click worked.");
            resultView.setTextColor(Color.parseColor("#3FB950"));
        });

        Button closeBtn = new Button(this);
        closeBtn.setText("Back to RideFilter");
        closeBtn.setAllCaps(false);
        closeBtn.setTextColor(Color.parseColor("#F5B727"));
        closeBtn.setBackgroundColor(Color.TRANSPARENT);
        closeBtn.setOnClickListener(v -> finish());

        card.addView(tag);
        card.addView(fare);
        card.addView(dist);
        card.addView(resultView);
        card.addView(acceptBtn);
        card.addView(closeBtn);

        root.addView(card);
        setContentView(root);
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}
