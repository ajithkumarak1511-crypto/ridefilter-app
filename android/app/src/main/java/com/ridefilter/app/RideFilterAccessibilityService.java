package com.ridefilter.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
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
    private long lastStatusSaveTime = 0;

    private void recordEvent(String msg, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && (now - lastStatusSaveTime < 1500)) return;
        lastStatusSaveTime = now;
        SharedPreferences prefs = getSharedPreferences("RideFilterPrefs", MODE_PRIVATE);
        prefs.edit().putString("last_event", msg).apply();
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        recordEvent("CONNECTED: Watching ride cards (Accept / Accept in Xs).", true);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString().toLowerCase();
        if (pkg.equals(getPackageName().toLowerCase())) return;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        try {
            SharedPreferences prefs = getSharedPreferences("RideFilterPrefs", MODE_PRIVATE);
            String raw = prefs.getString("config_json", null);
            if (raw == null) {
                recordEvent("Open RideFilter app once to save filters.", true);
                return;
            }

            JSONObject cfg = new JSONObject(raw);
            if (!cfg.optBoolean("autoAccept", true)) {
                recordEvent("PAUSED: Auto Accept is OFF", false);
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
            AccessibilityNodeInfo acceptNode = findAcceptNodeAndCollectTexts(root, texts);
            if (acceptNode == null) return;

            String joined = android.text.TextUtils.join(" | ", texts);
            double fare = extractMainFare(joined);
            double[] kms = extractDistances(joined);

            JSONObject filters = cfg.optJSONObject("filters");
            if (filters == null) filters = new JSONObject();

            double minFare = filters.optDouble("minFare", 80.0);
            double maxFare = filters.isNull("maxFare") ? Double.MAX_VALUE : filters.optDouble("maxFare", Double.MAX_VALUE);
            double minPickup = filters.optDouble("minPickup", 0.0);
            double maxPickup = filters.isNull("maxPickup") ? Double.MAX_VALUE : filters.optDouble("maxPickup", Double.MAX_VALUE);
            double minDrop = filters.optDouble("minDrop", 0.0);
            double maxDrop = filters.isNull("maxDrop") ? Double.MAX_VALUE : filters.optDouble("maxDrop", Double.MAX_VALUE);
            int delaySec = filters.optInt("acceptDelay", 1);

            if (fare > 0 && (fare < minFare || fare > maxFare)) {
                recordEvent("SKIPPED ₹" + fare + " (need ₹" + minFare + "+)", false);
                return;
            }
            if (kms[0] >= 0 && (kms[0] < minPickup || kms[0] > maxPickup)) {
                recordEvent("SKIPPED pickup " + kms[0] + " km", false);
                return;
            }
            if (kms[1] >= 0 && (kms[1] < minDrop || kms[1] > maxDrop)) {
                recordEvent("SKIPPED drop " + kms[1] + " km", false);
                return;
            }

            if (cfg.optBoolean("onlyMyAreas", false)) {
                JSONArray areas = cfg.optJSONArray("areas");
                boolean matchedArea = false;
                String lowerText = joined.toLowerCase();
                if (areas != null) {
                    for (int i = 0; i < areas.length(); i++) {
                        JSONObject a = areas.optJSONObject(i);
                        if (a != null && a.optBoolean("enabled", true)) {
                            String name = a.optString("name", "").trim().toLowerCase();
                            if (!name.isEmpty() && lowerText.contains(name)) {
                                matchedArea = true;
                                break;
                            }
                        }
                    }
                }
                if (!matchedArea) {
                    recordEvent("SKIPPED: Area not in Go Areas", false);
                    return;
                }
            }

            long now = System.currentTimeMillis();
            if (now - lastAcceptTimestamp < 3500) return;
            lastAcceptTimestamp = now;

            Rect bounds = new Rect();
            acceptNode.getBoundsInScreen(bounds);

            recordEvent("MATCHED ₹" + (fare > 0 ? fare : "?") + " -> Accepting in " + delaySec + "s", true);
            handler.postDelayed(() -> triggerClick(acceptNode, bounds), delaySec * 1000L);
        } catch (Exception e) {
            recordEvent("ERR: " + e.getMessage(), true);
        }
    }

    private AccessibilityNodeInfo findAcceptNodeAndCollectTexts(AccessibilityNodeInfo node, List<String> texts) {
        if (node == null) return null;
        AccessibilityNodeInfo found = null;

        CharSequence txt = node.getText();
        CharSequence desc = node.getContentDescription();
        String combined = ((txt != null ? txt.toString() : "") + " " + (desc != null ? desc.toString() : "")).trim();

        if (!combined.isEmpty()) {
            texts.add(combined);
            String low = combined.toLowerCase();
            if (low.equals("accept") || low.startsWith("accept ") || low.contains("accept")) {
                found = node;
            }
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            AccessibilityNodeInfo childFound = findAcceptNodeAndCollectTexts(child, texts);
            if (childFound != null && found == null) {
                found = childFound;
            }
        }
        return found;
    }

    private void triggerClick(AccessibilityNodeInfo node, Rect bounds) {
        boolean clicked = false;
        AccessibilityNodeInfo curr = node;
        while (curr != null) {
            if (curr.isClickable()) {
                clicked = curr.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                if (clicked) break;
            }
            curr = curr.getParent();
        }

        if (!clicked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && bounds != null && !bounds.isEmpty()) {
            float cx = bounds.exactCenterX();
            float cy = bounds.exactCenterY();
            Path path = new Path();
            path.moveTo(cx, cy);
            GestureDescription.StrokeDescription stroke = new GestureDescription.StrokeDescription(path, 0, 80);
            GestureDescription.Builder builder = new GestureDescription.Builder();
            builder.addStroke(stroke);
            dispatchGesture(builder.build(), null, null);
            recordEvent("TAPPED at (" + (int) cx + ", " + (int) cy + ")", true);
        } else if (clicked) {
            recordEvent("CLICKED Accept!", true);
        } else {
            recordEvent("CLICK FAILED", true);
        }
    }

    private double extractMainFare(String text) {
        Matcher m = Pattern.compile("₹\\s*(\\d+(?:\\.\\d+)?)(?!\\s*/\\s*km)", Pattern.CASE_INSENSITIVE).matcher(text);
        if (m.find()) {
            try { return Double.parseDouble(m.group(1)); } catch (Exception ignored) {}
        }
        Matcher m2 = Pattern.compile("(?:₹|Rs\\.?|INR)\\s*(\\d+(?:\\.\\d+)?)", Pattern.CASE_INSENSITIVE).matcher(text);
        if (m2.find()) {
            try { return Double.parseDouble(m2.group(1)); } catch (Exception ignored) {}
        }
        return -1;
    }

    private double[] extractDistances(String text) {
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*km", Pattern.CASE_INSENSITIVE).matcher(text);
        double pickup = -1, drop = -1;
        if (m.find()) {
            try { pickup = Double.parseDouble(m.group(1)); } catch (Exception ignored) {}
        }
        if (m.find()) {
            try { drop = Double.parseDouble(m.group(1)); } catch (Exception ignored) {}
        }
        return new double[]{pickup, drop};
    }

    @Override
    public void onInterrupt() {
        recordEvent("Service interrupted", true);
    }
}
