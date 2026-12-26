package com.stfashion.admin;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared visual helpers for the ST.FASHION Admin screens. */
public final class AdminUi {
    private AdminUi() { }

    public static LinearLayout bottomNavigation(Activity activity, String selected) {
        LinearLayout nav = new LinearLayout(activity);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(dp(activity, 8), dp(activity, 5), dp(activity, 8), dp(activity, 5));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(activity, 18));
        bg.setStroke(dp(activity, 1), Color.rgb(235, 231, 225));
        nav.setBackground(bg);
        nav.setElevation(dp(activity, 5));

        addItem(activity, nav, "⌂", "Beranda", "home", selected);
        addItem(activity, nav, "◉", "Pesan", "chat", selected);
        addItem(activity, nav, "▣", "Produk", "products", selected);
        return nav;
    }

    private static void addItem(Activity activity, LinearLayout parent,
                                String icon, String label, String route, String selected) {
        boolean active = route.equals(selected);
        int color = active ? Color.rgb(49, 42, 37) : Color.rgb(151, 145, 137);

        LinearLayout item = new LinearLayout(activity);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(0, dp(activity, 3), 0, dp(activity, 3));
        parent.addView(item, new LinearLayout.LayoutParams(0, dp(activity, 54), 1));

        TextView iconView = new TextView(activity);
        iconView.setText(icon);
        iconView.setTextSize(21);
        iconView.setTextColor(color);
        iconView.setGravity(Gravity.CENTER);
        iconView.setTypeface(null, Typeface.BOLD);
        item.addView(iconView);

        TextView labelView = new TextView(activity);
        labelView.setText(label);
        labelView.setTextSize(10);
        labelView.setTextColor(color);
        labelView.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        labelView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
        labelParams.topMargin = dp(activity, 1);
        item.addView(labelView, labelParams);

        item.setClickable(true);
        item.setFocusable(true);
        item.setOnClickListener(v -> {
            if (route.equals(selected)) return;
            Intent intent;
            if ("home".equals(route)) {
                intent = new Intent(activity, MainActivity.class);
            } else if ("chat".equals(route)) {
                intent = new Intent(activity, ChatActivity.class);
            } else {
                intent = new Intent(activity, ProductActivity.class);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(intent);
        });
    }

    public static GradientDrawable rounded(int color, int radiusDp, int strokeColor, Activity activity) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(activity, radiusDp));
        if (strokeColor != Color.TRANSPARENT) {
            drawable.setStroke(dp(activity, 1), strokeColor);
        }
        return drawable;
    }

    public static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
