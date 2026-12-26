package com.stfashion.admin;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Riwayat preview notifikasi omnichannel disimpan lokal di HP.
 * Bukan tabel Supabase/Firebase.
 */
public final class NotificationInboxStore {

    private static final String PREFS_NAME =
            "stfashion_omnichannel_local";

    private static final String KEY_NOTIFICATIONS =
            "captured_notifications";

    private static final int MAX_ITEMS = 100;

    private NotificationInboxStore() {
    }

    public static synchronized void upsert(
            Context context,
            JSONObject newRecord
    ) {
        if (context == null || newRecord == null) return;

        String key = newRecord.optString("notificationKey", "");
        if (key.isEmpty()) return;

        JSONArray oldItems = getAll(context);
        JSONArray updated = new JSONArray();

        // Item terbaru selalu diletakkan paling atas.
        updated.put(newRecord);

        for (int i = 0; i < oldItems.length(); i++) {
            JSONObject item = oldItems.optJSONObject(i);
            if (item == null) continue;

            String oldKey = item.optString("notificationKey", "");
            if (key.equals(oldKey)) continue;

            if (updated.length() >= MAX_ITEMS) break;
            updated.put(item);
        }

        SharedPreferences preferences =
                context.getApplicationContext().getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                );

        preferences.edit()
                .putString(KEY_NOTIFICATIONS, updated.toString())
                .apply();
    }

    public static synchronized JSONArray getAll(Context context) {
        SharedPreferences preferences =
                context.getApplicationContext().getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                );

        String stored = preferences.getString(KEY_NOTIFICATIONS, "[]");

        try {
            return new JSONArray(stored);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static synchronized int getCount(Context context) {
        return getAll(context).length();
    }

    public static synchronized void clearAll(Context context) {
        context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_NOTIFICATIONS)
                .apply();
    }
}
