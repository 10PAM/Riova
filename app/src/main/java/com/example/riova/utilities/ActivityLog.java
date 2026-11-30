/*
Programmer (Team Novelty) {
    - Fulya Bilgin, CWU Student ID: 50593580
}
File: ActivityLog.java
About: Records a short, rolling feed of the user's recent in-app activity
       (e.g. "Started a journal", "Finished a 5-minute meditation",
       "Completed a daily goal") and exposes it to the Dashboard.

       Storage mirrors the rest of the app: a local SharedPreferences copy is
       always kept (so it works offline and for guests), and when the user is
       signed in the same list is synced to their Firestore document under the
       ADDITIONAL map -> recent_activity, matching the design-doc database tree.

       A separate lightweight meditation log (minutes + timestamp) backs the
       Dashboard's "minutes this week" stat.
*/

package com.example.riova.utilities;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ActivityLog {

    // Local SharedPreferences keys (kept in the shared riova_prefs file).
    private static final String KEY_RECENT_ACTIVITY = "recent_activity";
    private static final String KEY_MEDITATION_LOG = "meditation_log";

    // Firestore ADDITIONAL map and its fields.
    private static final String FIELD_ADDITIONAL = "additional";
    private static final String FIELD_RECENT_ACTIVITY = "recent_activity";
    private static final String FIELD_FAVORITES = "favorite_quotes";

    // Local favorites key (saved mindfulness quotes).
    private static final String KEY_FAVORITES = "favorite_quotes";

    private static final int MAX_ENTRIES = 10;
    private static final int MAX_MEDITATION_ENTRIES = 60;

    private ActivityLog() { }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(Constants.KEY_PREFERENCE_NAME, Context.MODE_PRIVATE);
    }

    private static boolean isSignedIn(SharedPreferences p) {
        return p.getBoolean(Constants.KEY_IS_SIGNED_IN, false)
                && p.getString(Constants.KEY_USER_ID, null) != null;
    }

    private static JSONArray load(SharedPreferences p, String key) {
        try {
            return new JSONArray(p.getString(key, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /**
     * Records one activity entry. Saves locally (newest first, capped) and, when
     * the user is signed in, syncs the list to Firestore. Safe to call from any
     * page with any context.
     *
     * @param context any context.
     * @param message the human-readable activity text, e.g. "Started a journal".
     */
    public static void record(Context context, String message) {
        if (context == null || message == null || message.trim().isEmpty()) {
            return;
        }
        SharedPreferences p = prefs(context);
        JSONArray existing = load(p, KEY_RECENT_ACTIVITY);

        JSONObject entry = new JSONObject();
        try {
            entry.put("t", System.currentTimeMillis());
            entry.put("m", message.trim());
        } catch (JSONException e) {
            return;
        }

        JSONArray updated = new JSONArray();
        updated.put(entry); // newest first
        for (int i = 0; i < existing.length() && updated.length() < MAX_ENTRIES; i++) {
            updated.put(existing.opt(i));
        }
        p.edit().putString(KEY_RECENT_ACTIVITY, updated.toString()).apply();

        if (isSignedIn(p)) {
            pushToCloud(p, updated);
        }
    }

    /**
     * Records a completed meditation session's length, for the weekly stat.
     *
     * @param context any context.
     * @param minutes the session length in minutes.
     */
    public static void recordMeditationMinutes(Context context, int minutes) {
        if (context == null || minutes <= 0) {
            return;
        }
        SharedPreferences p = prefs(context);
        JSONArray existing = load(p, KEY_MEDITATION_LOG);

        JSONObject entry = new JSONObject();
        try {
            entry.put("t", System.currentTimeMillis());
            entry.put("min", minutes);
        } catch (JSONException e) {
            return;
        }

        JSONArray updated = new JSONArray();
        updated.put(entry);
        for (int i = 0; i < existing.length() && updated.length() < MAX_MEDITATION_ENTRIES; i++) {
            updated.put(existing.opt(i));
        }
        p.edit().putString(KEY_MEDITATION_LOG, updated.toString()).apply();
    }

    /**
     * @param context any context.
     * @return total meditation minutes recorded in the last 7 days.
     */
    public static int minutesThisWeek(Context context) {
        JSONArray log = load(prefs(context), KEY_MEDITATION_LOG);
        long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7);
        int total = 0;
        for (int i = 0; i < log.length(); i++) {
            JSONObject o = log.optJSONObject(i);
            if (o != null && o.optLong("t", 0L) >= cutoff) {
                total += o.optInt("min", 0);
            }
        }
        return total;
    }

    /**
     * @param context any context.
     * @param max     maximum number of entries to return.
     * @return up to {@code max} recent activity entries as display strings
     *         ("message  ·  2h ago"), newest first.
     */
    public static List<String> getRecent(Context context, int max) {
        JSONArray array = load(prefs(context), KEY_RECENT_ACTIVITY);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < array.length() && out.size() < max; i++) {
            JSONObject o = array.optJSONObject(i);
            if (o == null) {
                continue;
            }
            String message = o.optString("m", "");
            long time = o.optLong("t", 0L);
            out.add(time > 0 ? message + "  ·  " + relativeTime(time) : message);
        }
        return out;
    }

    /**
     * Pulls the signed-in user's recent activity from Firestore into local
     * storage, then runs onDone (immediately for a guest). Lets the Dashboard
     * show cloud activity after the user signs in on a fresh device.
     *
     * @param context any context.
     * @param onDone  work to run after the pull finishes (e.g. refresh the UI).
     */
    public static void pull(Context context, Runnable onDone) {
        SharedPreferences p = prefs(context);
        if (!isSignedIn(p)) {
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        String userId = p.getString(Constants.KEY_USER_ID, null);
        FirebaseFirestore.getInstance()
                .collection(Constants.KEY_COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null
                            && task.getResult().exists()) {
                        Object additional = task.getResult().get(FIELD_ADDITIONAL);
                        if (additional instanceof Map) {
                            Object raw = ((Map<?, ?>) additional).get(FIELD_RECENT_ACTIVITY);
                            if (raw instanceof List) {
                                p.edit().putString(KEY_RECENT_ACTIVITY,
                                        fromCloudList((List<?>) raw).toString()).apply();
                            }
                        }
                    }
                    if (onDone != null) {
                        onDone.run();
                    }
                });
    }

    private static JSONArray fromCloudList(List<?> list) {
        JSONArray array = new JSONArray();
        for (Object item : list) {
            if (!(item instanceof Map)) {
                continue;
            }
            Map<?, ?> m = (Map<?, ?>) item;
            JSONObject o = new JSONObject();
            try {
                Object t = m.get("t");
                o.put("t", t instanceof Number ? ((Number) t).longValue() : 0L);
                o.put("m", String.valueOf(m.get("m")));
                array.put(o);
            } catch (JSONException ignored) {
                // Skip malformed entries.
            }
        }
        return array;
    }

    private static void pushToCloud(SharedPreferences p, JSONArray array) {
        String userId = p.getString(Constants.KEY_USER_ID, null);
        if (userId == null) {
            return;
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject o = array.optJSONObject(i);
            if (o == null) {
                continue;
            }
            Map<String, Object> m = new HashMap<>();
            m.put("t", o.optLong("t"));
            m.put("m", o.optString("m"));
            list.add(m);
        }
        Map<String, Object> additional = new HashMap<>();
        additional.put(FIELD_RECENT_ACTIVITY, list);
        Map<String, Object> document = new HashMap<>();
        document.put(FIELD_ADDITIONAL, additional);

        FirebaseFirestore.getInstance()
                .collection(Constants.KEY_COLLECTION_USERS)
                .document(userId)
                .set(document, SetOptions.merge());
    }

    // ---- Favorite quotes (local + cloud) -------------------------------------

    /**
     * @param context any context.
     * @return the saved favorite quotes, newest-added last.
     */
    public static JSONArray getFavorites(Context context) {
        return load(prefs(context), KEY_FAVORITES);
    }

    /**
     * Adds a quote to favorites (local), skipping blanks and duplicates, and
     * syncs the list to Firestore when the user is signed in.
     *
     * @param context any context.
     * @param quote   the quote to save.
     */
    public static void addFavorite(Context context, String quote) {
        if (context == null || quote == null || quote.trim().isEmpty()) {
            return;
        }
        SharedPreferences p = prefs(context);
        JSONArray favorites = load(p, KEY_FAVORITES);
        for (int i = 0; i < favorites.length(); i++) {
            if (quote.equals(favorites.optString(i))) {
                return; // already saved
            }
        }
        favorites.put(quote);
        p.edit().putString(KEY_FAVORITES, favorites.toString()).apply();
        pushFavorites(p, favorites);
    }

    /**
     * Clears all favorites locally and, when signed in, in the cloud.
     *
     * @param context any context.
     */
    public static void clearFavorites(Context context) {
        SharedPreferences p = prefs(context);
        p.edit().remove(KEY_FAVORITES).apply();
        pushFavorites(p, new JSONArray());
    }

    /**
     * Pulls cloud favorites (signed-in only), merges them with the local list as
     * a union, saves the merged list, and runs onDone. Lets saved quotes follow
     * the user across devices.
     *
     * @param context any context.
     * @param onDone  work to run after the pull finishes.
     */
    public static void pullFavorites(Context context, Runnable onDone) {
        SharedPreferences p = prefs(context);
        if (!isSignedIn(p)) {
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        String userId = p.getString(Constants.KEY_USER_ID, null);
        FirebaseFirestore.getInstance()
                .collection(Constants.KEY_COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null
                            && task.getResult().exists()) {
                        Object additional = task.getResult().get(FIELD_ADDITIONAL);
                        if (additional instanceof Map) {
                            Object raw = ((Map<?, ?>) additional).get(FIELD_FAVORITES);
                            if (raw instanceof List) {
                                mergeFavorites(p, (List<?>) raw);
                            }
                        }
                    }
                    if (onDone != null) {
                        onDone.run();
                    }
                });
    }

    private static void mergeFavorites(SharedPreferences p, List<?> cloud) {
        // Union of local + cloud, preserving order and removing duplicates.
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        JSONArray local = load(p, KEY_FAVORITES);
        for (int i = 0; i < local.length(); i++) {
            String s = local.optString(i, "");
            if (!s.isEmpty()) {
                set.add(s);
            }
        }
        for (Object o : cloud) {
            if (o != null) {
                String s = String.valueOf(o);
                if (!s.isEmpty()) {
                    set.add(s);
                }
            }
        }
        JSONArray merged = new JSONArray();
        for (String s : set) {
            merged.put(s);
        }
        p.edit().putString(KEY_FAVORITES, merged.toString()).apply();
        // Push the union back so both sides converge.
        pushFavorites(p, merged);
    }

    private static void pushFavorites(SharedPreferences p, JSONArray favorites) {
        if (!isSignedIn(p)) {
            return;
        }
        String userId = p.getString(Constants.KEY_USER_ID, null);
        if (userId == null) {
            return;
        }
        List<String> list = new ArrayList<>();
        for (int i = 0; i < favorites.length(); i++) {
            String s = favorites.optString(i, "");
            if (!s.isEmpty()) {
                list.add(s);
            }
        }
        Map<String, Object> additional = new HashMap<>();
        additional.put(FIELD_FAVORITES, list);
        Map<String, Object> document = new HashMap<>();
        document.put(FIELD_ADDITIONAL, additional);

        FirebaseFirestore.getInstance()
                .collection(Constants.KEY_COLLECTION_USERS)
                .document(userId)
                .set(document, SetOptions.merge());
    }

    private static String relativeTime(long millis) {
        long diff = System.currentTimeMillis() - millis;
        if (diff < TimeUnit.MINUTES.toMillis(1)) {
            return "just now";
        }
        long minutes = TimeUnit.MILLISECONDS.toMinutes(diff);
        if (minutes < 60) {
            return minutes + "m ago";
        }
        long hours = TimeUnit.MILLISECONDS.toHours(diff);
        if (hours < 24) {
            return hours + "h ago";
        }
        long days = TimeUnit.MILLISECONDS.toDays(diff);
        if (days < 7) {
            return days + "d ago";
        }
        return (days / 7) + "w ago";
    }
}
