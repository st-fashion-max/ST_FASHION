package com.stfashion.admin;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * Menyimpan template balasan cepat hanya di penyimpanan lokal perangkat.
 * Tidak menggunakan Supabase atau Firebase.
 */
public final class QuickReplyStore {

    private static final String PREFS_NAME = "stfashion_local_preferences";
    private static final String KEY_TEMPLATES = "quick_reply_templates";

    private QuickReplyStore() {
        // Utility class.
    }

    public static synchronized List<String> getTemplates(Context context) {
        SharedPreferences preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        String stored = preferences.getString(KEY_TEMPLATES, null);

        if (stored == null) {
            List<String> defaults = createDefaultTemplates();
            saveTemplates(context, defaults);
            return defaults;
        }

        List<String> templates = new ArrayList<>();

        try {
            JSONArray array = new JSONArray(stored);
            for (int i = 0; i < array.length(); i++) {
                String value = array.optString(i, "").trim();
                if (!value.isEmpty()) {
                    templates.add(value);
                }
            }
        } catch (Exception ignored) {
            // Jika data lokal rusak, jangan membuat aplikasi crash.
            List<String> defaults = createDefaultTemplates();
            saveTemplates(context, defaults);
            return defaults;
        }

        return templates;
    }

    public static synchronized boolean addTemplate(Context context, String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }

        List<String> templates = getTemplates(context);
        templates.add(value.trim());
        return saveTemplates(context, templates);
    }

    public static synchronized boolean updateTemplate(
            Context context,
            int index,
            String value
    ) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }

        List<String> templates = getTemplates(context);
        if (index < 0 || index >= templates.size()) {
            return false;
        }

        templates.set(index, value.trim());
        return saveTemplates(context, templates);
    }

    public static synchronized boolean deleteTemplate(Context context, int index) {
        List<String> templates = getTemplates(context);
        if (index < 0 || index >= templates.size()) {
            return false;
        }

        templates.remove(index);
        return saveTemplates(context, templates);
    }

    private static boolean saveTemplates(Context context, List<String> templates) {
        JSONArray array = new JSONArray();
        for (String template : templates) {
            if (template != null && !template.trim().isEmpty()) {
                array.put(template.trim());
            }
        }

        SharedPreferences preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        return preferences.edit()
                .putString(KEY_TEMPLATES, array.toString())
                .commit();
    }

    private static List<String> createDefaultTemplates() {
        List<String> defaults = new ArrayList<>();
        defaults.add("Halo Kak, terima kasih sudah menghubungi ST.FASHION 😊");
        defaults.add("Baik, Kak. Kami bantu periksa terlebih dahulu.");
        defaults.add("Terima kasih sudah berbelanja di ST.FASHION 😊");
        return defaults;
    }
}
