package com.ridefilter.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
    private static final int BG_MAIN = Color.parseColor("#0F0F0E");
    private static final int CARD_BG = Color.parseColor("#1A1A17");
    private static final int CARD_BORDER = Color.parseColor("#2E2B22");
    private static final int INPUT_BG = Color.parseColor("#131311");
    private static final int NAV_BG = Color.parseColor("#161614");
    private static final int AMBER = Color.parseColor("#F5B727");
    private static final int AMBER_BG = Color.parseColor("#2E240B");
    private static final int GREEN_OK = Color.parseColor("#3FB950");
    private static final int RED_OFF = Color.parseColor("#F85149");
    private static final int TEXT_MAIN = Color.parseColor("#F5F5F3");
    private static final int TEXT_MUTED = Color.parseColor("#9C9A90");

    private SharedPreferences prefs;
    private JSONObject state;
    private LinearLayout contentContainer;
    private TextView accBadgeView;
    private TextView lastEventView;
    private Button accActionBtn;
    private String currentTab = "home";

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable statusPoller = new Runnable() {
        @Override
        public void run() {
            refreshLiveStatus();
            uiHandler.postDelayed(this, 1500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("RideFilterPrefs", MODE_PRIVATE);
        state = loadOrCreateState();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_MAIN);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG_MAIN);
        scroll.setFillViewport(true);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(contentContainer);

        root.addView(scroll);
        root.addView(buildBottomNav());
        setContentView(root);

        renderCurrentTab();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshLiveStatus();
        uiHandler.removeCallbacks(statusPoller);
        uiHandler.postDelayed(statusPoller, 500);
    }

    @Override
    protected void onPause() {
        super.onPause();
        uiHandler.removeCallbacks(statusPoller);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            refreshLiveStatus();
        }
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
        nav.setBackgroundColor(NAV_BG);
        nav.setPadding(dp(6), dp(8), dp(6), dp(12));

        String[][] tabs = {
            {"home", "Home"},
            {"filters", "Filters"},
            {"areas", "Areas"},
            {"orders", "Orders"}
        };

        for (String[] t : tabs) {
            final String key = t[0];
            Button btn = new Button(this);
            btn.setText(t[1]);
            btn.setTextSize(13f);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setAllCaps(false);
            btn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));

            boolean active = key.equals(currentTab);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(10));
            bg.setColor(active ? AMBER_BG : Color.TRANSPARENT);
            btn.setBackground(bg);
            btn.setTextColor(active ? AMBER : TEXT_MUTED);

            btn.setOnClickListener(v -> {
                currentTab = key;
                renderCurrentTab();
                View parent = (View) v.getParent();
                if (parent instanceof LinearLayout) {
                    LinearLayout bar = (LinearLayout) parent;
                    bar.removeAllViews();
                    LinearLayout fresh = buildBottomNav();
                    while (fresh.getChildCount() > 0) {
                        View child = fresh.getChildAt(0);
                        fresh.removeViewAt(0);
                        bar.addView(child);
                    }
                }
            });
            nav.addView(btn);
        }
        return nav;
    }

    private void renderCurrentTab() {
        if ("filters".equals(currentTab)) showFiltersScreen();
        else if ("areas".equals(currentTab)) showAreasScreen();
        else if ("orders".equals(currentTab)) showOrdersScreen();
        else showHomeScreen();
    }

    private void showHomeScreen() {
        contentContainer.removeAllViews();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(16));

        TextView brand = new TextView(this);
        brand.setText("RideFilter");
        brand.setTextColor(AMBER);
        brand.setTextSize(25f);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch autoSw = new Switch(this);
        autoSw.setText("Auto Accept ");
        autoSw.setTextColor(TEXT_MAIN);
        autoSw.setTextSize(13f);
        autoSw.setChecked(state.optBoolean("autoAccept", true));
        autoSw.setOnCheckedChangeListener((bv, checked) -> {
            try {
                state.put("autoAccept", checked);
                saveState(state);
                Toast.makeText(this, checked ? "Auto Accept ON" : "Auto Accept OFF", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });

        header.addView(brand);
        header.addView(autoSw);
        contentContainer.addView(header);

        LinearLayout permCard = createCard(true);
        permCard.addView(createCaption("ACCESSIBILITY PERMISSION"));

        accBadgeView = new TextView(this);
        accBadgeView.setTextSize(15f);
        accBadgeView.setTypeface(Typeface.DEFAULT_BOLD);
        accBadgeView.setPadding(0, dp(2), 0, dp(6));

        lastEventView = new TextView(this);
        lastEventView.setTextColor(TEXT_MUTED);
        lastEventView.setTextSize(12f);

        accActionBtn = createAmberButton("Open Accessibility Settings");
        accActionBtn.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });

        permCard.addView(accBadgeView);
        permCard.addView(lastEventView);
        permCard.addView(accActionBtn);
        Button testBtn = new Button(this);
        testBtn.setText("Test Ride Card (₹95 · Anna Nagar)");
        testBtn.setAllCaps(false);
        testBtn.setTextColor(AMBER);
        testBtn.setBackgroundColor(AMBER_BG);
        testBtn.setOnClickListener(v -> startActivity(new Intent(this, TestOrderActivity.class)));
        permCard.addView(testBtn);
        contentContainer.addView(permCard);

        JSONObject f = state.optJSONObject("filters");
        double minFare = f != null ? f.optDouble("minFare", 80) : 80;
        double maxPickup = f != null ? f.optDouble("maxPickup", 3) : 3;
        int delaySec = f != null ? f.optInt("acceptDelay", 1) : 1;
        boolean onlyAreas = state.optBoolean("onlyMyAreas", false);

        LinearLayout sumCard = createCard(false);
        sumCard.addView(createCaption("CURRENT FILTER SUMMARY"));
        TextView sumTv = new TextView(this);
        sumTv.setTextColor(TEXT_MAIN);
        sumTv.setTextSize(14f);
        sumTv.setLineSpacing(dp(4), 1f);
        sumTv.setText(
            "Min Fare: ₹" + minFare +
            "\nMax Pickup: " + maxPickup + " km" +
            "\nAccept Delay: " + delaySec + " sec" +
            "\nGo Areas: " + (onlyAreas ? "ON (Listed areas only)" : "OFF (All areas allowed)")
        );
        sumCard.addView(sumTv);
        contentContainer.addView(sumCard);

        LinearLayout appsCard = createCard(false);
        appsCard.addView(createCaption("ACTIVE RIDE APPS"));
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
            s.setTextSize(14f);
            s.setPadding(0, dp(10), 0, dp(10));
            s.setChecked(apps != null && apps.optBoolean(key, true));
            s.setOnCheckedChangeListener((bv, checked) -> {
                try {
                    JSONObject cur = state.optJSONObject("apps");
                    if (cur == null) cur = new JSONObject();
                    cur.put(key, checked);
                    state.put("apps", cur);
                    saveState(state);
                } catch (Exception ignored) {}
            });
            appsCard.addView(s);
        }
        contentContainer.addView(appsCard);

        refreshLiveStatus();
    }

    private void refreshLiveStatus() {
        boolean enabled = isAccessibilityEnabled(this);
        if (accBadgeView != null) {
            if (enabled) {
                accBadgeView.setText("● Accessibility: ON (Active)");
                accBadgeView.setTextColor(GREEN_OK);
            } else {
                accBadgeView.setText("● Accessibility: OFF (Tap below)");
                accBadgeView.setTextColor(RED_OFF);
            }
        }
        if (accActionBtn != null) {
            accActionBtn.setText(enabled ? "Manage Accessibility Settings" : "Turn ON Accessibility Service");
        }
        if (lastEventView != null) {
            lastEventView.setText("Live Status: " + prefs.getString("last_event", "Waiting for ride screens"));
        }
    }

    private void showFiltersScreen() {
        contentContainer.removeAllViews();

        TextView title = new TextView(this);
        title.setText("Order Filters");
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(14));
        contentContainer.addView(title);

        JSONObject f = state.optJSONObject("filters");
        if (f == null) f = new JSONObject();

        LinearLayout fareCard = createCard(false);
        fareCard.addView(createCaption("FARE RANGE (₹)"));
        EditText minFareEt = createInput("Min Fare (e.g. 80)", String.valueOf(f.optDouble("minFare", 80)), true);
        EditText maxFareEt = createInput("Max Fare (empty = No limit)", f.isNull("maxFare") ? "" : String.valueOf(f.optDouble("maxFare")), true);
        fareCard.addView(minFareEt);
        fareCard.addView(maxFareEt);
        contentContainer.addView(fareCard);

        LinearLayout distCard = createCard(false);
        distCard.addView(createCaption("DISTANCE LIMITS (KM)"));
        EditText minPickEt = createInput("Min Pickup KM", String.valueOf(f.optDouble("minPickup", 0)), true);
        EditText maxPickEt = createInput("Max Pickup KM", String.valueOf(f.optDouble("maxPickup", 3)), true);
        EditText minDropEt = createInput("Min Drop KM", String.valueOf(f.optDouble("minDrop", 0)), true);
        EditText maxDropEt = createInput("Max Drop KM (empty = No limit)", f.isNull("maxDrop") ? "" : String.valueOf(f.optDouble("maxDrop")), true);
        distCard.addView(minPickEt);
        distCard.addView(maxPickEt);
        distCard.addView(minDropEt);
        distCard.addView(maxDropEt);
        contentContainer.addView(distCard);

        LinearLayout delayCard = createCard(false);
        int curDelay = f.optInt("acceptDelay", 1);
        TextView delayTv = new TextView(this);
        delayTv.setText("ACCEPT DELAY: " + curDelay + " sec");
        delayTv.setTextColor(AMBER);
        delayTv.setTypeface(Typeface.DEFAULT_BOLD);
        delayTv.setTextSize(14f);

        SeekBar seek = new SeekBar(this);
        seek.setMax(10);
        seek.setProgress(curDelay);
        seek.setPadding(0, dp(12), 0, dp(6));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) {
                delayTv.setText("ACCEPT DELAY: " + p + " sec");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        delayCard.addView(delayTv);
        delayCard.addView(seek);
        contentContainer.addView(delayCard);

        Button saveBtn = createAmberButton("Save Filters");
        saveBtn.setOnClickListener(v -> {
            try {
                JSONObject nf = new JSONObject();
                String a = minFareEt.getText().toString().trim();
                String b = maxFareEt.getText().toString().trim();
                String c = minPickEt.getText().toString().trim();
                String d = maxPickEt.getText().toString().trim();
                String e = minDropEt.getText().toString().trim();
                String g = maxDropEt.getText().toString().trim();

                nf.put("minFare", a.isEmpty() ? 0.0 : Double.parseDouble(a));
                nf.put("maxFare", b.isEmpty() ? JSONObject.NULL : Double.parseDouble(b));
                nf.put("minPickup", c.isEmpty() ? 0.0 : Double.parseDouble(c));
                nf.put("maxPickup", d.isEmpty() ? 999.0 : Double.parseDouble(d));
                nf.put("minDrop", e.isEmpty() ? 0.0 : Double.parseDouble(e));
                nf.put("maxDrop", g.isEmpty() ? JSONObject.NULL : Double.parseDouble(g));
                nf.put("acceptDelay", seek.getProgress());

                state.put("filters", nf);
                saveState(state);
                Toast.makeText(this, "Filters saved", Toast.LENGTH_SHORT).show();
            } catch (Exception ex) {
                Toast.makeText(this, "Check number fields", Toast.LENGTH_SHORT).show();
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
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(14));
        contentContainer.addView(title);

        LinearLayout toggleCard = createCard(true);
        Switch onlySw = new Switch(this);
        onlySw.setText("Filter by My Areas Only");
        onlySw.setTextColor(TEXT_MAIN);
        onlySw.setTextSize(14f);
        onlySw.setChecked(state.optBoolean("onlyMyAreas", false));
        onlySw.setOnCheckedChangeListener((bv, checked) -> {
            try {
                state.put("onlyMyAreas", checked);
                saveState(state);
                Toast.makeText(this, checked ? "Go Areas ON: Listed areas only" : "Go Areas OFF: All areas allowed", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });
        TextView sub = new TextView(this);
        sub.setText("OFF = accept all areas · ON = accept only checked areas below");
        sub.setTextColor(TEXT_MUTED);
        sub.setTextSize(12f);
        sub.setPadding(0, dp(4), 0, 0);

        toggleCard.addView(onlySw);
        toggleCard.addView(sub);
        contentContainer.addView(toggleCard);

        LinearLayout addCard = createCard(false);
        addCard.addView(createCaption("ADD NEW AREA"));
        EditText areaEt = createInput("Enter area name (e.g. Thiruvottiyur)", "", false);
        Button addBtn = createAmberButton("Add Area");
        addBtn.setOnClickListener(v -> {
            String name = areaEt.getText().toString().trim();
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
        addCard.addView(areaEt);
        addCard.addView(addBtn);
        contentContainer.addView(addCard);

        LinearLayout listCard = createCard(false);
        JSONArray arr = state.optJSONArray("areas");
        int count = arr != null ? arr.length() : 0;
        listCard.addView(createCaption("SAVED AREAS (" + count + ")"));
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                CheckBox cb = new CheckBox(this);
                cb.setText((i + 1) + ". " + item.optString("name", ""));
                cb.setTextColor(TEXT_MAIN);
                cb.setTextSize(14f);
                cb.setPadding(0, dp(6), 0, dp(6));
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
        title.setText("Orders & Live Log");
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(14));
        contentContainer.addView(title);

        LinearLayout card = createCard(false);
        card.addView(createCaption("LATEST ACCESSIBILITY SERVICE ACTIVITY"));
        TextView tv = new TextView(this);
        tv.setTextColor(TEXT_MAIN);
        tv.setTextSize(14f);
        tv.setLineSpacing(dp(4), 1f);
        tv.setText(prefs.getString("last_event", "No ride card events captured yet."));
        card.addView(tv);

        Button refreshBtn = createAmberButton("Refresh Log");
        refreshBtn.setOnClickListener(v -> showOrdersScreen());
        card.addView(refreshBtn);
        contentContainer.addView(card);
    }

    private EditText createInput(String hint, String value, boolean numeric) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(TEXT_MUTED);
        et.setText(value);
        et.setTextColor(TEXT_MAIN);
        et.setTextSize(14f);
        if (numeric) {
            et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        }
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(INPUT_BG);
        bg.setCornerRadius(dp(10));
        bg.setStroke(dp(1), CARD_BORDER);
        et.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(8);
        et.setLayoutParams(lp);
        et.setPadding(dp(12), dp(11), dp(12), dp(11));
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
        gd.setStroke(dp(highlight ? 2 : 1), highlight ? AMBER : CARD_BORDER);
        card.setBackground(gd);
        return card;
    }

    private TextView createCaption(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(TEXT_MUTED);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, 0, 0, dp(6));
        return tv;
    }

    private Button createAmberButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(BG_MAIN);
        b.setTextSize(14f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(AMBER);
        bg.setCornerRadius(dp(11));
        b.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
        );
        lp.topMargin = dp(12);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    public static boolean isAccessibilityEnabled(Context context) {
        String expected = context.getPackageName() + "/" + RideFilterAccessibilityService.class.getName();
        try {
            int enabled = Settings.Secure.getInt(
                context.getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED
            );
            if (enabled == 1) {
                String list = Settings.Secure.getString(
                    context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                );
                if (list != null) {
                    TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
                    splitter.setString(list);
                    while (splitter.hasNext()) {
                        if (splitter.next().equalsIgnoreCase(expected)) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        return false;
    }
}
