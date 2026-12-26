package com.stfashion.admin;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Menyimpan master kategori dan ukuran produk secara lokal di perangkat Admin.
 * Data produk tetap disimpan di Supabase; kelas ini tidak membuat tabel cloud.
 */
public final class ProductOptionStore {

    private static final String PREFS = "stfashion_product_options_v1";
    private static final String KEY_CATEGORIES = "categories";
    private static final String KEY_SIZES = "sizes";

    private static final String[] DEFAULT_CATEGORIES = {
            "Kaos", "Kemeja", "Jaket", "Celana", "Rok",
            "Dress", "Hijab", "Setelan", "Aksesoris", "Lainnya"
    };

    private static final String[] DEFAULT_SIZES = {
            "XS", "S", "M", "L", "XL", "XXL", "XXXL", "All Size"
    };

    private ProductOptionStore() { }

    public static List<String> getCategories(Context context) {
        return getOptions(context, KEY_CATEGORIES, DEFAULT_CATEGORIES);
    }

    public static List<String> getSizes(Context context) {
        return getOptions(context, KEY_SIZES, DEFAULT_SIZES);
    }

    public static String addCategory(Context context, String value) {
        return addOption(context, KEY_CATEGORIES, DEFAULT_CATEGORIES, value);
    }

    public static String addSize(Context context, String value) {
        return addOption(context, KEY_SIZES, DEFAULT_SIZES, value);
    }

    public static void ensureCategory(Context context, String value) {
        addOption(context, KEY_CATEGORIES, DEFAULT_CATEGORIES, value);
    }

    public static void ensureSize(Context context, String value) {
        addOption(context, KEY_SIZES, DEFAULT_SIZES, value);
    }

    private static List<String> getOptions(Context context, String key, String[] defaults) {
        SharedPreferences preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> unique = new LinkedHashSet<>();
        for (String item : defaults) addUnique(unique, item);

        String saved = preferences.getString(key, "");
        if (saved != null && !saved.trim().isEmpty()) {
            String[] items = saved.split("\\n");
            for (String item : items) addUnique(unique, item);
        }

        List<String> result = new ArrayList<>(unique);
        // Pastikan default juga tersimpan supaya daftar tetap konsisten pada pemakaian berikutnya.
        saveOptions(preferences, key, result);
        return result;
    }

    private static String addOption(Context context, String key, String[] defaults, String rawValue) {
        String value = rawValue == null ? "" : rawValue.trim();
        if (value.isEmpty()) return "";

        List<String> options = getOptions(context, key, defaults);
        for (String option : options) {
            if (option.equalsIgnoreCase(value)) return option;
        }

        options.add(value);
        SharedPreferences preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        saveOptions(preferences, key, options);
        return value;
    }

    private static void addUnique(Set<String> values, String raw) {
        if (raw == null) return;
        String value = raw.trim();
        if (value.isEmpty()) return;
        for (String existing : values) {
            if (existing.equalsIgnoreCase(value)) return;
        }
        values.add(value);
    }

    private static void saveOptions(SharedPreferences preferences, String key, List<String> options) {
        StringBuilder value = new StringBuilder();
        for (String option : options) {
            if (option == null || option.trim().isEmpty()) continue;
            if (value.length() > 0) value.append('\n');
            value.append(option.trim().replace("\n", " "));
        }
        preferences.edit().putString(key, value.toString()).apply();
    }
}
