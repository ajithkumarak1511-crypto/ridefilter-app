package com.ridefilter.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int BG_DARK = Color.parseColor("#121212");
    private static final int CARD_BG = Color.parseColor("#1C1C1A");
    private static final int CARD_BORDER = Color.parseColor("#2E2C24");
    private static final int AMBER = Color.parseColor("#F5B727");
    private static final int TEXT_MAIN = Color.parseColor("#F4F4F2");
    private static final int TEXT_MUTED = Color.parseColor("#9E9D95");

    private SharedPreferences prefs;
    private JSONObject state;
    private LinearLayout contentContainer;
    private TextView accStatusView;
    private TextView lastEventView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("RideFilterPrefs", MODE_PRIVATE);
        state = loadOrCreateState();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG_DARK);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        );
        scroll.setLayoutParams(scrollParams);

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(contentContainer);

        LinearLayout bottomNav = buildBottomNav();

        root.addView(scroll);
        root.addView(bottomNav);
        setContentView(root);

        showHomeScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAccessibilityStatus();
    }

    private JSONObject loadOrCreateState() {
        try {
            String raw = prefs.getString("config_json", null);
            if (raw != null) return new JSONObject(raw);
        } catch (Exception ignored) {}

        JSONObject def = new JSONObject();
        try {
            def.put("autoAccept", true);
            def.put("onlyMyAreas", false);

            JSONObject apps = new JSONObject();
            apps.put("rapido", true);
            apps.put("ola", true);
            apps.put("porter", true);
            apps.put("uber", true);
            def.put("apps", apps);

            JSONObject filters = new JSONObject();
            filters.put("minFare", 80.0);
            filters.put("maxFare", JSONObject.NULL);
            filters.put("minPickup", 0.0);
            filters.put("maxPickup", 3.0);
            filters.put("minDrop", 0.0);
            filters.put("maxDrop", JSONObject.NULL);
            filters.put("acceptDelay", 1);
            def.put("filters", filters);

            JSONArray areas = new JSONArray();
            String[] defaults = {"Anna Nagar", "T. Nagar", "Velachery", "Adyar", "Tambaram"};
            for (String a : defaults) {
                JSONObject item = new JSONObject();
                item.put("name", a);
                item.put("enabled", true);
                areas.put(item);
            }
            def.put("areas", areas);
        } catch (Exception ignored) {}
        saveState(def);
        return def;
    }

    private void saveState(JSONObject obj) {
        state = obj;
        prefs.edit().putString("config_json", obj.toString()).apply();
    }

    private LinearLayout buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(Color.parseColor("#171715"));
        nav.setPadding(0, dp(8), 0, dp(10));

        String[] labels = {"Home", "Filters", "Areas", "Orders"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            Button btn = new Button(this);
            btn.setText(labels[i]);
            btn.setTextColor(AMBER);
            btn.setTextSize(13f);
            btn.setAllCaps(false);
            btn.setBackgroundColor(Color.TRANSPARENT);
            btn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            btn.setOnClickListener(v -> {
                if (idx == 0) showHomeScreen();
                else if (idx == 1) showFiltersScreen();
                else if (idx == 2) showAreasScreen();
                else showOrdersScreen();
            });
            nav.addView(btn);
        }
        return nav;
    }

    private void showHomeScreen() {
        contentContainer.removeAllViews();

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, 0, 0, dp(14));

        TextView brand = new TextView(this);
        brand.setText("RideFilter");
        brand.setTextColor(AMBER);
        brand.setTextSize(24f);
        brand.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch autoSw = new Switch(this);
        autoSw.setText("Auto Accept ");
        autoSw.setTextColor(TEXT_MAIN);
        autoSw.setChecked(state.optBoolean("autoAccept", true));
        autoSw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            try {
                state.put("autoAccept", isChecked);
                saveState(state);
                Toast.makeText(this, isChecked ? "Auto Accept ON" : "Auto Accept OFF", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });

        topBar.addView(brand);
        topBar.addView(autoSw);
        contentContainer.addView(topBar);

        LinearLayout permCard = createCard(true);
        TextView permCap = createCaption("ACCESSIBILITY SERVICE");
        accStatusView = new TextView(this);
        accStatusView.setTextSize(14f);
        accStatusView.setPadding(0, dp(4), 0, dp(6));

        lastEventView = new TextView(this);
        lastEventView.setTextColor(TEXT_MUTED);
        lastEventView.setTextSize(12f);

        Button openSettingsBtn = createAmberButton("Open Accessibility Settings");
        openSettingsBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
        });

        permCard.addView(permCap);
        permCard.addView(accStatusView);
        permCard.addView(lastEventView);
        permCard.addView(openSettingsBtn);
        contentContainer.addView(permCard);

        LinearLayout sumCard = createCard(false);
        JSONObject f = state.optJSONObject("filters");
        double minFare = f != null ? f.optDouble("minFare", 80) : 80;
        double maxPickup = f != null ? f.optDouble("maxPickup", 3) : 3;
        int delaySec = f != null ? f.optInt("acceptDelay", 1) : 1;
        boolean onlyAreas = state.optBoolean("onlyMyAreas", false);

        sumCard.addView(createCaption("ACTIVE RULES"));
        TextView sumText = new TextView(this);
        sumText.setTextColor(TEXT_MAIN);
        sumText.setTextSize(14f);
        sumText.setText(
            "Min Fare: ₹" + minFare +
            "\nMax Pickup: " + maxPickup + " km" +
            "\nAccept Delay: " + delaySec + " s" +
            "\nGo Areas Filter: " + (onlyAreas ? "ON (Listed areas only)" : "OFF (All areas allowed)")
        );
        sumCard.addView(sumText);
        contentContainer.addView(sumCard);

        LinearLayout appsCard = createCard(false);
        appsCard.addView(createCaption("TARGET APPS"));
        JSONObject apps = state.optJSONObject("apps");
        String[][] appList = {
            {"rapido", "Rapido Captain"},
            {"ola", "Ola Partner"},
            {"porter", "Porter"},
            {"uber", "Uber Driver"}
        };
        for (String[] item : appList) {
            final String key = item[0];
            Switch s = new Switch(this);
            s.setText(item[1]);
            s.setTextColor(TEXT_MAIN);
            s.setPadding(0, dp(8), 0, dp(8));
            s.setChecked(apps != null && apps.optBoolean(key, true));
            s.setOnCheckedChangeListener((bv, checked) -> {
                try {
                    JSONObject currentApps = state.optJSONObject("apps");
                    if (currentApps == null) currentApps = new JSONObject();
                    currentApps.put(key, checked);
                    state.put("apps", currentApps);
                    saveState(state);
                } catch (Exception ignored) {}
            });
            appsCard.addView(s);
        }
        contentContainer.addView(appsCard);

        refreshAccessibilityStatus();
    }

    private void refreshAccessibilityStatus() {
        if (accStatusView == null) return;
        boolean enabled = isAccessibilityEnabled(this);
        if (enabled) {
            accStatusView.setText("Status: ON (Watching ride cards)");
            accStatusView.setTextColor(AMBER);
        } else {
            accStatusView.setText("Status: OFF (Tap below to enable)");
            accStatusView.setTextColor(Color.parseColor("#FF7B72"));
        }
        if (lastEventView != null) {
            lastEventView.setText("Last Event: " + prefs.getString("last_event", "No ride events yet"));
        }
    }

    private void showFiltersScreen() {
        contentContainer.removeAllViews();

        TextView title = new TextView(this);
        title.setText("Order Filters");
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(22f);
        title.setPadding(0, 0, 0, dp(12));
        contentContainer.addView(title);

        JSONObject f = state.optJSONObject("filters");
        if (f == null) f = new JSONObject();

        LinearLayout fareCard = createCard(false);
        fareCard.addView(createCaption("FARE (₹)"));
        EditText minFareInput = createNumberInput("Min Fare (e.g. 80)", String.valueOf(f.optDouble("minFare", 80)));
        EditText maxFareInput = createNumberInput("Max Fare (empty = No limit)", f.isNull("maxFare") ? "" : String.valueOf(f.optDouble("maxFare")));
        fareCard.addView(minFareInput);
        fareCard.addView(maxFareInput);
        contentContainer.addView(fareCard);

        LinearLayout distCard = createCard(false);
        distCard.addView(createCaption("PICKUP & DROP DISTANCE (KM)"));
        EditText minPickupInput = createNumberInput("Min Pickup KM", String.valueOf(f.optDouble("minPickup", 0)));
        EditText maxPickupInput = createNumberInput("Max Pickup KM", String.valueOf(f.optDouble("maxPickup", 3)));
        EditText minDropInput = createNumberInput("Min Drop KM", String.valueOf(f.optDouble("minDrop", 0)));
        EditText maxDropInput = createNumberInput("Max Drop KM (empty = No limit)", f.isNull("maxDrop") ? "" : String.valueOf(f.optDouble("maxDrop")));
        distCard.addView(minPickupInput);
        distCard.addView(maxPickupInput);
        distCard.addView(minDropInput);
        distCard.addView(maxDropInput);
        contentContainer.addView(distCard);

        LinearLayout delayCard = createCard(false);
        int curDelay = f.optInt("acceptDelay", 1);
        TextView delayLabel = new TextView(this);
        delayLabel.setText("ACCEPT DELAY: " + curDelay + " s (0-10s)");
        delayLabel.setTextColor(AMBER);
        delayLabel.setTextSize(14f);

        SeekBar seek = new SeekBar(this);
        seek.setMax(10);
        seek.setProgress(curDelay);
        seek.setPadding(0, dp(12), 0, dp(8));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                delayLabel.setText("ACCEPT DELAY: " + progress + " s (0-10s)");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        delayCard.addView(delayLabel);
        delayCard.addView(seek);
        contentContainer.addView(delayCard);

        Button saveBtn = createAmberButton("Save Filters");
        saveBtn.setOnClickListener(v -> {
            try {
                JSONObject nf = new JSONObject();
                String minF = minFareInput.getText().toString().trim();
                String maxF = maxFareInput.getText().toString().trim();
                String minP = minPickupInput.getText().toString().trim();
                String maxP = maxPickupInput.getText().toString().trim();
                String minD = minDropInput.getText().toString().trim();
                String maxD = maxDropInput.getText().toString().trim();

                nf.put("minFare", minF.isEmpty() ? 0.0 : Double.parseDouble(minF));
                nf.put("maxFare", maxF.isEmpty() ? JSONObject.NULL : Double.parseDouble(maxF));
                nf.put("minPickup", minP.isEmpty() ? 0.0 : Double.parseDouble(minP));
                nf.put("maxPickup", maxP.isEmpty() ? 999.0 : Double.parseDouble(maxP));
                nf.put("minDrop", minD.isEmpty() ? 0.0 : Double.parseDouble(minD));
                nf.put("maxDrop", maxD.isEmpty() ? JSONObject.NULL : Double.parseDouble(maxD));
                nf.put("acceptDelay", seek.getProgress());

                state.put("filters", nf);
                saveState(state);
                Toast.makeText(this, "Filters saved", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Enter valid numbers", Toast.LENGTH_SHORT).show();
            }
        });
        contentContainer.addView(saveBtn);
    }

    private void showAreasScreen() {
        contentContainer.removeAllViews();

        TextView title = new TextView(this);
        title.setText("Go Areas");
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(22f);
        title.setPadding(0, 0, 0, dp(12));
        contentContainer.addView(title);

        LinearLayout toggleCard = createCard(true);
        Switch onlySw = new Switch(this);
        onlySw.setText("Only My Areas (OFF = All areas allowed)");
        onlySw.setTextColor(TEXT_MAIN);
        onlySw.setChecked(state.optBoolean("onlyMyAreas", false));
        onlySw.setOnCheckedChangeListener((bv, checked) -> {
            try {
                state.put("onlyMyAreas", checked);
                saveState(state);
                Toast.makeText(this, checked ? "Go Areas ON: Listed areas only" : "Go Areas OFF: All areas allowed", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });
        toggleCard.addView(onlySw);
        contentContainer.addView(toggleCard);

        LinearLayout addCard = createCard(false);
        addCard.addView(createCaption("ADD AREA"));
        EditText areaInput = new EditText(this);
        areaInput.setHint("Type area name (e.g. Thiruvottiyur)");
        areaInput.setHintTextColor(TEXT_MUTED);
        areaInput.setTextColor(TEXT_MAIN);
        areaInput.setBackgroundColor(Color.parseColor("#151513"));
        areaInput.setPadding(dp(12), dp(10), dp(12), dp(10));

        Button addBtn = createAmberButton("Add Area");
        addBtn.setOnClickListener(v -> {
            String name = areaInput.getText().toString().trim();
            if (name.isEmpty()) return;
            try {
                JSONArray arr = state.optJSONArray("areas");
                if (arr == null) arr = new JSONArray();
                JSONObject item = new JSONObject();
                item.put("name", name);
                item.put("enabled", true);
                arr.put(item);
                state.put("areas", arr);
                saveState(state);
                showAreasScreen();
            } catch (Exception ignored) {}
        });
        addCard.addView(areaInput);
        addCard.addView(addBtn);
        contentContainer.addView(addCard);

        LinearLayout listCard = createCard(false);
        JSONArray arr = state.optJSONArray("areas");
        int count = arr != null ? arr.length() : 0;
        listCard.addView(createCaption("YOUR AREAS (" + count + ")"));
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                final int idx = i;
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                CheckBox cb = new CheckBox(this);
                cb.setText((i + 1) + ". " + item.optString("name", ""));
                cb.setTextColor(TEXT_MAIN);
                cb.setChecked(item.optBoolean("enabled", true));
                cb.setOnCheckedChangeListener((bv, checked) -> {
                    try {
                        item.put("enabled", checked);
                        saveState(state);
                    } catch (Exception ignored) {}
                });
                listCard.addView(cb);
            }
        }
        contentContainer.addView(listCard);
    }

    private void showOrdersScreen() {
        contentContainer.removeAllViews();

        TextView title = new TextView(this);
        title.setText("Live Monitor & Status");
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(22f);
        title.setPadding(0, 0, 0, dp(12));
        contentContainer.addView(title);

        LinearLayout card = createCard(false);
        card.addView(createCaption("ACCESSIBILITY SERVICE EVENT"));
        TextView tv = new TextView(this);
        tv.setTextColor(TEXT_MAIN);
        tv.setTextSize(14f);
        tv.setText(prefs.getString("last_event", "No ride events recorded yet."));
        card.addView(tv);

        Button refreshBtn = createAmberButton("Refresh Status");
        refreshBtn.setOnClickListener(v -> showOrdersScreen());
        card.addView(refreshBtn);
        contentContainer.addView(card);
    }

    private EditText createNumberInput(String hint, String value) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(TEXT_MUTED);
        et.setText(value);
        et.setTextColor(TEXT_MAIN);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setBackgroundColor(Color.parseColor("#151513"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(8);
        et.setLayoutParams(lp);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        return et;
    }

    private LinearLayout createCard(boolean highlight) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = dp(14);
        card.setLayoutParams(lp);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(CARD_BG);
        gd.setCornerRadius(dp(14));
        gd.setStroke(dp(1), highlight ? AMBER : CARD_BORDER);
        card.setBackground(gd);
        return card;
    }

    private TextView createCaption(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(TEXT_MUTED);
        tv.setTextSize(11f);
        tv.setPadding(0, 0, 0, dp(6));
        return tv;
    }

    private Button createAmberButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(BG_DARK);
        b.setBackgroundColor(AMBER);
        b.setAllCaps(false);
        b.setTextSize(14f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(12);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int val) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(val * density);
    }

    public static boolean isAccessibilityEnabled(Context context) {
        String expected = context.getPackageName() + "/" + RideFilterAccessibilityService.class.getName();
        int accessibilityEnabled = 0;
        try {
            accessibilityEnabled = Settings.Secure.getInt(
                context.getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED
            );
        } catch (Settings.SettingNotFoundException ignored) {}
        if (accessibilityEnabled == 1) {
            String settingValue = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            );
            if (settingValue != null) {
                TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
                splitter.setString(settingValue);
                while (splitter.hasNext()) {
                    if (splitter.next().equalsIgnoreCase(expected)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
