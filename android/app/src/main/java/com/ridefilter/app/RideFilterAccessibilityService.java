package com.ridefilter.app;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RideFilterAccessibilityService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastAcceptTimestamp = 0;

    private void recordEvent(String msg) {
        SharedPreferences prefs = getSharedPreferences("RideFilterPrefs", MODE_PRIVATE);
        prefs.edit().putString("last_event", msg).apply();
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        recordEvent("Accessibility Service connected and watching ride apps.");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        try {
            SharedPreferences prefs = getSharedPreferences("RideFilterPrefs", MODE_PRIVATE);
            String raw = prefs.getString("config_json", null);
            if (raw == null) {
                recordEvent("Open RideFilter app once and save settings.");
                return;
            }

            JSONObject cfg = new JSONObject(raw);
            if (!cfg.optBoolean("autoAccept", false)) {
                recordEvent("Auto Accept is OFF (" + pkg + ")");
                return;
            }

            JSONObject apps = cfg.optJSONObject("apps");
            if (apps != null) {
                if (pkg.contains("rapido") && !apps.optBoolean("rapido", true)) return;
                if (pkg.contains("ola") && !apps.optBoolean("ola", true)) return;
                if (pkg.contains("porter") && !apps.optBoolean("porter", true)) return;
                if (pkg.contains("uber") && !apps.optBoolean("uber", true)) return;
            }

            List<String> texts = new ArrayList<>();
            AccessibilityNodeInfo acceptBtn = findAcceptButtonAndCollectTexts(root, texts);
            if (acceptBtn == null) return;

            String joined = android.text.TextUtils.join(" ", texts);
            double fare = extractFare(joined);
            double[] kms = extractDistances(joined);

            JSONObject filters = cfg.getJSONObject("filters");
            double minFare = filters.optDouble("minFare", 80);
            double maxFare = filters.isNull("maxFare") ? Double.MAX_VALUE : filters.optDouble("maxFare", Double.MAX_VALUE);
            double minPickup = filters.optDouble("minPickup", 0);
            double maxPickup = filters.isNull("maxPickup") ? Double.MAX_VALUE : filters.optDouble("maxPickup", Double.MAX_VALUE);
            double minDrop = filters.optDouble("minDrop", 0);
            double maxDrop = filters.isNull("maxDrop") ? Double.MAX_VALUE : filters.optDouble("maxDrop", Double.MAX_VALUE);
            int delaySec = filters.optInt("acceptDelay", 1);

            if (fare > 0 && (fare < minFare || fare > maxFare)) {
                recordEvent("SKIP fare ₹" + fare + " (min ₹" + minFare + ")");
                return;
            }
            if (kms[0] >= 0 && (kms[0] < minPickup || kms[0] > maxPickup)) {
                recordEvent("SKIP pickup " + kms[0] + "km");
                return;
            }
            if (kms[1] >= 0 && (kms[1] < minDrop || kms[1] > maxDrop)) {
                recordEvent("SKIP drop " + kms[1] + "km");
                return;
            }

            if (cfg.optBoolean("onlyMyAreas", false)) {
                JSONArray areas = cfg.optJSONArray("areas");
                boolean matchedArea = false;
                String lowerText = joined.toLowerCase();
                if (areas != null) {
                    for (int i = 0; i < areas.length(); i++) {
                        JSONObject a = areas.getJSONObject(i);
                        if (a.optBoolean("enabled", true)) {
                            String name = a.optString("name", "").trim().toLowerCase();
                            if (!name.isEmpty() && lowerText.contains(name)) {
                                matchedArea = true;
                                break;
                            }
                        }
                    }
                }
                if (!matchedArea) {
                    recordEvent("SKIP area not in Go Areas");
                    return;
                }
            }

            long now = System.currentTimeMillis();
            if (now - lastAcceptTimestamp < 4000) return;
            lastAcceptTimestamp = now;

            recordEvent("ACCEPT order ₹" + fare + " in " + delaySec + "s");
            final AccessibilityNodeInfo target = acceptBtn;
            handler.postDelayed(() -> performClickOnNode(target), delaySec * 1000L);
        } catch (Exception ignored) {
        }
    }

    private AccessibilityNodeInfo findAcceptButtonAndCollectTexts(AccessibilityNodeInfo node, List<String> texts) {
        if (node == null) return null;
        AccessibilityNodeInfo foundBtn = null;
        if (node.getText() != null) {
            String t = node.getText().toString().trim();
            if (!t.isEmpty()) {
                texts.add(t);
                String low = t.toLowerCase();
                if (low.equals("accept") || low.equals("accept ride") || low.equals("accept order") || low.contains("accept")) {
                    foundBtn = node;
                }
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo childRes = findAcceptButtonAndCollectTexts(node.getChild(i), texts);
            if (childRes != null && foundBtn == null) {
                foundBtn = childRes;
            }
        }
        return foundBtn;
    }

    private void performClickOnNode(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo curr = node;
        while (curr != null) {
            if (curr.isClickable()) {
                curr.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                return;
            }
            curr = curr.getParent();
        }
    }

    private double extractFare(String text) {
        Matcher m = Pattern.compile("(?:₹|Rs\\.?|INR)\\s*(\\d+(?:\\.\\d+)?)", Pattern.CASE_INSENSITIVE).matcher(text);
        if (m.find()) return Double.parseDouble(m.group(1));
        return -1;
    }

    private double[] extractDistances(String text) {
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*km", Pattern.CASE_INSENSITIVE).matcher(text);
        double pickup = -1, drop = -1;
        if (m.find()) pickup = Double.parseDouble(m.group(1));
        if (m.find()) drop = Double.parseDouble(m.group(1));
        return new double[]{pickup, drop};
    }

    @Override
    public void onInterrupt() {}
}
