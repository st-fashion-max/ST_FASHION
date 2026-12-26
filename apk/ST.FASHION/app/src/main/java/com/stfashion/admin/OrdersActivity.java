package com.stfashion.admin;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class OrdersActivity extends AppCompatActivity {

    private LinearLayout list;
    private TextView count;
    private String filter = "orders";

    private final int ink = Color.rgb(63, 48, 40);
    private final int muted = Color.rgb(147, 132, 119);
    private final int brown = Color.rgb(91, 66, 51);
    private final int page = Color.rgb(247, 244, 239);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        renderNotifications();
    }

    private void buildScreen() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(page);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(18), dp(16), dp(18), dp(16));
        root.addView(column, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹", 34, ink, true);
        back.setGravity(Gravity.CENTER);
        header.addView(back, new LinearLayout.LayoutParams(dp(42), dp(44)));
        back.setOnClickListener(v -> finish());

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setPadding(dp(8), 0, 0, 0);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        heading.addView(text("Pesanan", 21, ink, true));
        heading.addView(text("Notifikasi dari aplikasi toko", 11, muted, false));

        TextView refresh = text("↻", 25, brown, true);
        refresh.setGravity(Gravity.CENTER);
        header.addView(refresh, new LinearLayout.LayoutParams(dp(42), dp(44)));
        refresh.setOnClickListener(v -> renderNotifications());
        column.addView(header);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(14), dp(13), dp(14), dp(13));
        info.setBackground(round("#FFFFFF", 15, "#EEE7DF"));
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(-1, -2);
        infoParams.topMargin = dp(14);
        column.addView(info, infoParams);
        info.addView(text("PUSAT NOTIFIKASI PESANAN", 10, brown, true));
        TextView note = text(
                "Riwayat diambil dari notifikasi yang tertangkap di HP. Detail produk, nomor pesanan, dan nominal hanya tersedia jika tercantum pada notifikasi asli.",
                11, muted, false
        );
        note.setPadding(0, dp(6), 0, 0);
        info.addView(note);

        count = text("Memuat notifikasi...", 12, brown, true);
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(-1, -2);
        countParams.topMargin = dp(15);
        column.addView(count, countParams);

        HorizontalScrollViewWithChips chips = new HorizontalScrollViewWithChips(this);
        chips.setPadding(0, dp(10), 0, dp(10));
        chips.addChip("Pesanan", "orders");
        chips.addChip("Semua", "all");
        chips.addChip("Tokopedia", "Tokopedia");
        chips.addChip("TikTok", "TikTok");
        chips.addChip("Instagram", "Instagram");
        column.addView(chips);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        column.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));

        setContentView(root);
    }

    private void renderNotifications() {
        if (list == null) return;
        list.removeAllViews();

        JSONArray records = NotificationInboxStore.getAll(this);
        int shown = 0;
        for (int i = 0; i < records.length(); i++) {
            JSONObject item = records.optJSONObject(i);
            if (item == null) continue;

            String source = item.optString("sourceName", "Marketplace");
            String title = item.optString("title", "Notifikasi baru");
            String body = item.optString("body", "");
            String combined = (title + " " + body).toLowerCase(Locale.ROOT);

            boolean orderLike = isLikelyOrder(combined);

            if ("orders".equals(filter) && !orderLike) continue;
            if ("all".equals(filter)) {
                // tampilkan seluruh notifikasi seller yang tertangkap
            } else if ("Tokopedia".equals(filter) || "TikTok".equals(filter)
                    || "Instagram".equals(filter)) {
                if (!filter.equalsIgnoreCase(source)) continue;
            }

            list.addView(createCard(item, orderLike));
            shown++;
        }

        count.setText(shown + (shown == 1 ? " notifikasi ditampilkan" : " notifikasi ditampilkan"));

        if (shown == 0) {
            TextView empty = text(
                    "Belum ada notifikasi pesanan yang terdeteksi.\n\nPastikan Notification Access untuk ST.FASHION Admin sudah aktif dan notifikasi pesanan muncul di HP.",
                    13, muted, false
            );
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(35), dp(20), dp(35));
            list.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            TextView showAll = text("Lihat semua notifikasi Seller", 12, brown, true);
            showAll.setGravity(Gravity.CENTER);
            showAll.setPadding(0, dp(10), 0, dp(10));
            list.addView(showAll);
            showAll.setOnClickListener(v -> {
                filter = "all";
                renderNotifications();
            });
        }
    }

    private boolean isLikelyOrder(String text) {
        String[] words = {
                "pesanan", "order", "dibayar", "pembayaran",
                "pengiriman", "dikirim", "siap dikirim",
                "to ship", "new order", "order baru",
                "pesanan baru", "checkout", "transaksi",
                "payment received", "paid"
        };
        for (String word : words) {
            if (text.contains(word)) return true;
        }
        return false;
    }

    private View createCard(JSONObject item, boolean orderLike) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setBackground(round("#FFFFFF", 17, "#EEE7DF"));
        card.setElevation(dp(2));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(top);

        String source = item.optString("sourceName", "Marketplace");
        TextView sourceTag = text(source.toUpperCase(Locale.ROOT), 9, brown, true);
        sourceTag.setPadding(dp(9), dp(6), dp(9), dp(6));
        sourceTag.setBackground(round("#F1E8DF", 20, "#F1E8DF"));
        top.addView(sourceTag);

        TextView typeTag = text(orderLike ? "PESANAN" : "NOTIFIKASI", 9,
                orderLike ? Color.rgb(32, 119, 75) : muted, true);
        typeTag.setPadding(dp(9), dp(6), dp(9), dp(6));
        typeTag.setBackground(round(orderLike ? "#E8F3EB" : "#F2F0ED", 20,
                orderLike ? "#E8F3EB" : "#F2F0ED"));
        LinearLayout.LayoutParams typeParams = new LinearLayout.LayoutParams(-2, -2);
        typeParams.leftMargin = dp(7);
        top.addView(typeTag, typeParams);

        String timestamp = formatTime(item.optLong("postedAt", 0));
        TextView time = text(timestamp, 10, muted, false);
        time.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        top.addView(time, new LinearLayout.LayoutParams(0, -2, 1));

        TextView title = text(item.optString("title", "Notifikasi baru"), 14, ink, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(11);
        card.addView(title, titleParams);

        String bodyValue = item.optString("body", "");
        if (!bodyValue.isEmpty()) {
            TextView body = text(bodyValue, 12, muted, false);
            body.setLineSpacing(dp(2), 1f);
            LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(-1, -2);
            bodyParams.topMargin = dp(5);
            card.addView(body, bodyParams);
        }

        TextView open = text("Buka Aplikasi Asli  ›", 11, brown, true);
        open.setGravity(Gravity.CENTER);
        open.setPadding(dp(12), dp(9), dp(12), dp(9));
        open.setBackground(round("#F1E8DF", 20, "#F1E8DF"));
        LinearLayout.LayoutParams openParams = new LinearLayout.LayoutParams(-2, -2);
        openParams.topMargin = dp(12);
        card.addView(open, openParams);
        open.setOnClickListener(v -> openOriginalApp(item));

        return card;
    }

    private void openOriginalApp(JSONObject item) {
        String key = item.optString("notificationKey", "");
        NotificationActionRegistry.CapturedActions actions =
                NotificationActionRegistry.get(key);

        if (actions != null && actions.contentIntent != null) {
            try {
                actions.contentIntent.send();
                return;
            } catch (PendingIntent.CanceledException ignored) {
                // Jika action notifikasi sudah kedaluwarsa, buka aplikasi seller.
            }
        }

        String packageName = item.optString("packageName", "");
        if (!packageName.isEmpty()) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launch != null) {
                startActivity(launch);
                return;
            }
        }

        Toast.makeText(this, "Aplikasi sumber tidak ditemukan di perangkat.", Toast.LENGTH_LONG).show();
    }

    private String formatTime(long timestamp) {
        if (timestamp <= 0) return "";
        return new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID"))
                .format(new Date(timestamp));
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private GradientDrawable round(String fill, int radius, String stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.parseColor(fill));
        drawable.setCornerRadius(dp(radius));
        if (stroke != null) drawable.setStroke(dp(1), Color.parseColor(stroke));
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private final class HorizontalScrollViewWithChips extends android.widget.HorizontalScrollView {
        private final LinearLayout row;
        HorizontalScrollViewWithChips(Context context) {
            super(context);
            setHorizontalScrollBarEnabled(false);
            row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            addView(row, new android.widget.HorizontalScrollView.LayoutParams(-2, -2));
        }
        void addChip(String label, String value) {
            TextView chip = text(label, 11, value.equals(filter) ? Color.WHITE : brown, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(9), dp(14), dp(9));
            chip.setBackground(round(value.equals(filter) ? "#705543" : "#FFFFFF",
                    20, value.equals(filter) ? "#705543" : "#E9E1D8"));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(36));
            params.rightMargin = dp(7);
            row.addView(chip, params);
            chip.setOnClickListener(v -> {
                filter = value;
                renderNotifications();
                // Update selected chip styling.
                for (int i = 0; i < row.getChildCount(); i++) {
                    TextView item = (TextView) row.getChildAt(i);
                    String labelText = item.getText().toString();
                    boolean selected =
                            ("Pesanan".equals(labelText) && "orders".equals(filter))
                            || ("Semua".equals(labelText) && "all".equals(filter))
                            || ("Tokopedia".equals(labelText) && "Tokopedia".equals(filter))
                            || ("TikTok".equals(labelText) && "TikTok".equals(filter))
                            || ("Instagram".equals(labelText) && "Instagram".equals(filter));
                    item.setTextColor(selected ? Color.WHITE : brown);
                    item.setBackground(round(selected ? "#705543" : "#FFFFFF",
                            20, selected ? "#705543" : "#E9E1D8"));
                }
            });
        }
    }
}
