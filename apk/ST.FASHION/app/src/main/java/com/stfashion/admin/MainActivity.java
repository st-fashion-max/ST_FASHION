package com.stfashion.admin;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.messaging.FirebaseMessaging;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Callback;
import okhttp3.Request;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.Response;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int NOTIFICATION_PERMISSION_CODE = 1001;
    private static final long UNREAD_REFRESH_INTERVAL = 10000;

    private TextView unreadCountText;
    private TextView orderCountText;
    private LinearLayout sourceCards;
    private LinearLayout latestOrders;
    private boolean unreadRequestRunning = false;
    private int unreadCount = 0;

    // Status koneksi Meta dibaca dari public.meta_connections.
    private TextView metaStatusText;
    private TextView metaConnectButton;
    private boolean metaStatusRequestRunning = false;
    private boolean metaConnected = false;

    private final Handler unreadHandler = new Handler(Looper.getMainLooper());
    private final Runnable unreadRefreshRunnable = new Runnable() {
        @Override public void run() {
            refreshUnreadCount();
            unreadHandler.postDelayed(this, UNREAD_REFRESH_INTERVAL);
        }
    };

    private final int ink = Color.rgb(48, 43, 39);
    private final int muted = Color.rgb(139, 132, 123);
    private final int page = Color.rgb(248, 247, 244);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(page);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        buildDashboard();
        requestNotificationPermission();
        getFirebaseToken();
    }

    private void buildDashboard() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(page);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(16), dp(18), dp(18));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout greeting = new LinearLayout(this);
        greeting.setOrientation(LinearLayout.VERTICAL);
        content.addView(header);
        header.addView(greeting, new LinearLayout.LayoutParams(0, -2, 1));
        TextView hello = text("Halo, Admin 👋", 21, ink, true);
        greeting.addView(hello);
        SharedPreferences prefs = getSharedPreferences("STFASHION_SESSION", MODE_PRIVATE);
        String email = prefs.getString("admin_email", "Admin ST.FASHION");
        TextView emailText = text(email, 11, muted, false);
        LinearLayout.LayoutParams emailParams = new LinearLayout.LayoutParams(-2, -2);
        emailParams.topMargin = dp(3);
        greeting.addView(emailText, emailParams);

        TextView settings = iconButton("⚙");
        header.addView(settings, new LinearLayout.LayoutParams(dp(40), dp(40)));
        settings.setOnClickListener(v -> showSettings());
        TextView logout = iconButton("⇥");
        LinearLayout.LayoutParams logoutParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        logoutParams.leftMargin = dp(6);
        header.addView(logout, logoutParams);
        logout.setOnClickListener(v -> confirmLogout());

        // Dark hero summary: actual unread chats and captured order notifications only.
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(17), dp(16), dp(17), dp(16));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(38, 51, 64), Color.rgb(68, 84, 98)}
        );
        heroBg.setCornerRadius(dp(19));
        hero.setBackground(heroBg);
        hero.setElevation(dp(3));
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, -2);
        heroParams.topMargin = dp(17);
        content.addView(hero, heroParams);

        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(heroTop);
        TextView heroLabel = text("CHAT BELUM DIBACA", 10, 0xFFD5DCE1, true);
        heroTop.addView(heroLabel, new LinearLayout.LayoutParams(0, -2, 1));
        TextView chatIcon = text("▢", 20, Color.WHITE, true);
        heroTop.addView(chatIcon);

        unreadCountText = text("0", 30, Color.WHITE, true);
        LinearLayout.LayoutParams unreadParams = new LinearLayout.LayoutParams(-1, -2);
        unreadParams.topMargin = dp(5);
        hero.addView(unreadCountText, unreadParams);

        View separator = new View(this);
        separator.setBackgroundColor(0x55FFFFFF);
        LinearLayout.LayoutParams separatorParams = new LinearLayout.LayoutParams(-1, dp(1));
        separatorParams.topMargin = dp(11);
        separatorParams.bottomMargin = dp(10);
        hero.addView(separator, separatorParams);

        LinearLayout orderSummaryRow = new LinearLayout(this);
        orderSummaryRow.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(orderSummaryRow);
        LinearLayout orderTextBlock = new LinearLayout(this);
        orderTextBlock.setOrientation(LinearLayout.VERTICAL);
        orderSummaryRow.addView(orderTextBlock, new LinearLayout.LayoutParams(0, -2, 1));
        orderTextBlock.addView(text("NOTIFIKASI PESANAN", 9, 0xFFD5DCE1, true));
        orderCountText = text("0", 17, Color.WHITE, true);
        LinearLayout.LayoutParams orderValueParams = new LinearLayout.LayoutParams(-2, -2);
        orderValueParams.topMargin = dp(2);
        orderTextBlock.addView(orderCountText, orderValueParams);
        TextView viewOrders = text("Lihat Pesanan  ›", 11, 0xFFFFFFFF, true);
        orderSummaryRow.addView(viewOrders);
        viewOrders.setOnClickListener(v -> openOrders());

        // Quick actions.
        LinearLayout quickTitleRow = new LinearLayout(this);
        quickTitleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams quickTitleParams = new LinearLayout.LayoutParams(-1, -2);
        quickTitleParams.topMargin = dp(18);
        content.addView(quickTitleRow, quickTitleParams);
        quickTitleRow.addView(text("Akses Cepat", 15, ink, true));

        LinearLayout quickActions = new LinearLayout(this);
        quickActions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams quickParams = new LinearLayout.LayoutParams(-1, -2);
        quickParams.topMargin = dp(9);
        content.addView(quickActions, quickParams);
        addQuickAction(quickActions, "+", "Tambah\nProduk", "#FFFFFF", () -> {
            Intent intent = new Intent(this, ProductActivity.class);
            intent.putExtra("open_add_product", true);
            startActivity(intent);
        });
        addQuickAction(quickActions, "✎", "Edit\nHarga", "#FFFFFF", () ->
                startActivity(new Intent(this, ProductActivity.class)));
        addQuickAction(quickActions, "⚡", "Template\nChat", "#FFFFFF", () ->
                startActivity(new Intent(this, ChatActivity.class)));

        // Meta Business connection
        addMetaConnectButton(content);

        // Source counts from locally captured marketplace notifications.
        LinearLayout sourceHeading = new LinearLayout(this);
        sourceHeading.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams sourceHeadingParams = new LinearLayout.LayoutParams(-1, -2);
        sourceHeadingParams.topMargin = dp(20);
        content.addView(sourceHeading, sourceHeadingParams);
        sourceHeading.addView(text("Pesanan per sumber", 15, ink, true));

        sourceCards = new LinearLayout(this);
        sourceCards.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sourceCardsParams = new LinearLayout.LayoutParams(-1, -2);
        sourceCardsParams.topMargin = dp(9);
        content.addView(sourceCards, sourceCardsParams);
        renderSourceCards();

        LinearLayout latestHeader = new LinearLayout(this);
        latestHeader.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams latestHeaderParams = new LinearLayout.LayoutParams(-1, -2);
        latestHeaderParams.topMargin = dp(20);
        content.addView(latestHeader, latestHeaderParams);
        latestHeader.addView(text("Pesanan terbaru", 15, ink, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView allOrders = text("Lihat semua  ›", 11, muted, true);
        latestHeader.addView(allOrders);
        allOrders.setOnClickListener(v -> openOrders());

        latestOrders = new LinearLayout(this);
        latestOrders.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams latestParams = new LinearLayout.LayoutParams(-1, -2);
        latestParams.topMargin = dp(9);
        content.addView(latestOrders, latestParams);
        renderLatestOrders();

        root.addView(AdminUi.bottomNavigation(this, "home"),
                new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    private void addQuickAction(LinearLayout row, String icon, String label,
                                String background, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(6), dp(10), dp(6), dp(10));
        card.setBackground(round(Color.parseColor(background), 15, Color.parseColor("#EAE5DE")));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(78), 1);
        params.rightMargin = dp(7);
        row.addView(card, params);
        TextView iconView = text(icon, 19, ink, true);
        iconView.setGravity(Gravity.CENTER);
        card.addView(iconView);
        TextView labelView = text(label, 10, ink, true);
        labelView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, -2);
        labelParams.topMargin = dp(4);
        card.addView(labelView, labelParams);
        card.setClickable(true);
        card.setOnClickListener(v -> action.run());
    }

    private void renderSourceCards() {
        if (sourceCards == null) return;
        sourceCards.removeAllViews();
        int web = 0, tiktok = 0, tokopedia = 0, instagram = 0;
        JSONArray records = NotificationInboxStore.getAll(this);
        for (int i = 0; i < records.length(); i++) {
            JSONObject item = records.optJSONObject(i);
            if (item == null || !isLikelyOrder(item)) continue;
            String source = item.optString("sourceName", "");
            if (source.equalsIgnoreCase("TikTok")) tiktok++;
            else if (source.equalsIgnoreCase("Tokopedia")) tokopedia++;
            else if (source.equalsIgnoreCase("Instagram")) instagram++;
            else if (source.equalsIgnoreCase("Web")) web++;
        }
        addSourceCard(sourceCards, "Web", web, 0xFFE3EEFA, 0xFF2C6DB3);
        addSourceCard(sourceCards, "TikTok", tiktok, 0xFFF9E5EA, 0xFF222222);
        addSourceCard(sourceCards, "Tokopedia", tokopedia, 0xFFE0F3E7, 0xFF16834A);
        addSourceCard(sourceCards, "Instagram", instagram, 0xFFF0E5F8, 0xFF8D43AA);
        int total = web + tiktok + tokopedia + instagram;
        if (orderCountText != null) orderCountText.setText(String.valueOf(total));
    }

    private void addSourceCard(LinearLayout row, String label, int count, int bg, int accent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(9), dp(8), dp(9));
        card.setBackground(round(bg, 14, Color.TRANSPARENT));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(77), 1);
        params.rightMargin = dp(6);
        row.addView(card, params);
        card.addView(text(String.valueOf(count), 18, ink, true));
        TextView tag = text(label, 9, accent, true);
        tag.setPadding(dp(6), dp(4), dp(6), dp(4));
        tag.setBackground(round(Color.WHITE, 10, Color.TRANSPARENT));
        LinearLayout.LayoutParams tagParams = new LinearLayout.LayoutParams(-2, -2);
        tagParams.topMargin = dp(5);
        card.addView(tag, tagParams);
    }

    private void renderLatestOrders() {
        if (latestOrders == null) return;
        latestOrders.removeAllViews();
        JSONArray records = NotificationInboxStore.getAll(this);
        int shown = 0;
        for (int i = 0; i < records.length() && shown < 3; i++) {
            JSONObject item = records.optJSONObject(i);
            if (item == null || !isLikelyOrder(item)) continue;
            String source = item.optString("sourceName", "Marketplace");
            String title = item.optString("title", "Pesanan baru");
            String body = item.optString("body", "");
            long postedAt = item.optLong("postedAt", 0);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(13), dp(11), dp(13), dp(11));
            card.setBackground(round(Color.WHITE, 15, 0xFFEAE5DE));
            card.setElevation(dp(1));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = dp(8);
            latestOrders.addView(card, cardParams);
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            card.addView(top);
            TextView sourceTag = text(source, 9, Color.WHITE, true);
            sourceTag.setPadding(dp(8), dp(4), dp(8), dp(4));
            sourceTag.setBackground(round(platformColor(source), 12, Color.TRANSPARENT));
            top.addView(sourceTag, new LinearLayout.LayoutParams(-2, -2));
            TextView time = text(formatTime(postedAt), 9, muted, false);
            LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(0, -2, 1);
            timeParams.leftMargin = dp(7);
            top.addView(time, timeParams);
            TextView titleText = text(title, 12, ink, true);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
            titleParams.topMargin = dp(6);
            card.addView(titleText, titleParams);
            if (!body.trim().isEmpty()) {
                TextView bodyText = text(body, 10, muted, false);
                bodyText.setMaxLines(2);
                LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(-1, -2);
                bodyParams.topMargin = dp(3);
                card.addView(bodyText, bodyParams);
            }
            card.setOnClickListener(v -> openOrders());
            shown++;
        }
        if (shown == 0) {
            TextView empty = text("Belum ada notifikasi pesanan yang tertangkap di HP.", 12, muted, false);
            empty.setPadding(dp(14), dp(18), dp(14), dp(18));
            empty.setGravity(Gravity.CENTER);
            empty.setBackground(round(Color.WHITE, 15, 0xFFEAE5DE));
            latestOrders.addView(empty);
        }
    }

    private boolean isLikelyOrder(JSONObject item) {
        String text = (item.optString("title", "") + " " + item.optString("body", "")).toLowerCase(Locale.ROOT);
        String[] words = {"pesanan", "order", "dibayar", "pembayaran", "pengiriman", "dikirim", "siap dikirim", "to ship", "new order", "order baru", "pesanan baru", "checkout", "transaksi", "payment received", "paid"};
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }

    private int platformColor(String source) {
        if (source.equalsIgnoreCase("TikTok")) return 0xFF171717;
        if (source.equalsIgnoreCase("Tokopedia")) return 0xFF16834A;
        if (source.equalsIgnoreCase("Instagram")) return 0xFF8D43AA;
        return 0xFF2C6DB3;
    }

    private String formatTime(long millis) {
        if (millis <= 0) return "Baru saja";
        return new SimpleDateFormat("dd MMM · HH:mm", new Locale("id", "ID")).format(new Date(millis));
    }

    private void openOrders() {
        startActivity(new Intent(this, OrdersActivity.class));
    }

    private void showSettings() {
        new AlertDialog.Builder(this)
                .setTitle("Pengaturan Admin")
                .setItems(new String[]{"Akses notifikasi Android", "Tutup"}, (dialog, which) -> {
                    if (which == 0) {
                        try {
                            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                        } catch (Exception e) {
                            startActivity(new Intent(Settings.ACTION_SETTINGS));
                        }
                    }
                })
                .show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Keluar dari ST.FASHION Admin?")
                .setMessage("Sesi Admin pada perangkat ini akan dihapus. Anda perlu login kembali untuk masuk.")
                .setNegativeButton("Batal", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Keluar", (dialog, which) -> {
                    SupabaseClient.logout(MainActivity.this);
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }).show();
    }

    private void refreshUnreadCount() {
        if (unreadRequestRunning) return;
        String token = SupabaseClient.getAccessToken(this);
        if (token == null || token.isEmpty()) return;
        unreadRequestRunning = true;
        String url = SupabaseClient.SUPABASE_URL + "/rest/v1/chat_messages?select=id&sender_role=neq.admin&read_at=is.null";
        Request request = new Request.Builder().url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Prefer", "count=exact")
                .addHeader("Range", "0-0")
                .addHeader("Range-Unit", "items")
                .get().build();
        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e("STFASHION_CHAT", "Gagal mengambil jumlah chat.", e);
                runOnUiThread(() -> unreadRequestRunning = false);
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String range = response.header("Content-Range");
                String body = response.body() != null ? response.body().string() : "";
                response.close();
                if (code < 200 || code >= 300) {
                    Log.e("STFASHION_CHAT", "Gagal menghitung chat. HTTP " + code + ": " + body);
                    runOnUiThread(() -> unreadRequestRunning = false);
                    return;
                }
                int count = parseUnreadCount(range);
                runOnUiThread(() -> {
                    unreadRequestRunning = false;
                    if (count >= 0) {
                        unreadCount = count;
                        if (unreadCountText != null) unreadCountText.setText(String.valueOf(count));
                    }
                });
            }
        });
    }

    private int parseUnreadCount(String range) {
        if (range == null) return -1;
        int slash = range.lastIndexOf('/');
        if (slash < 0) return -1;
        try { return Integer.parseInt(range.substring(slash + 1).trim()); }
        catch (NumberFormatException e) { return -1; }
    }

    @Override protected void onResume() {
        super.onResume();
        unreadHandler.removeCallbacks(unreadRefreshRunnable);
        refreshUnreadCount();
        refreshMetaConnectionStatus();
        renderSourceCards();
        renderLatestOrders();
        unreadHandler.postDelayed(unreadRefreshRunnable, UNREAD_REFRESH_INTERVAL);
    }

    @Override protected void onPause() {
        unreadHandler.removeCallbacks(unreadRefreshRunnable);
        super.onPause();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_CODE);
        }
    }

    private void getFirebaseToken() {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.e("STFASHION_FCM", "Gagal mengambil token FCM", task.getException());
                return;
            }
            String token = task.getResult();
            SupabaseClient.registerFcmToken(MainActivity.this, token);
            Log.d("STFASHION_FCM", "Token FCM berhasil diperoleh dan didaftarkan.");
        });
    }

    private TextView iconButton(String symbol) {
        TextView button = text(symbol, 19, ink, true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(round(Color.WHITE, 13, 0xFFEAE5DE));
        return button;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != Color.TRANSPARENT) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void addMetaConnectButton(LinearLayout content) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(round(Color.WHITE, 16, 0xFFEAE5DE));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(17);
        content.addView(card, cardParams);

        card.addView(text("INTEGRASI META BUSINESS", 13, ink, true));

        TextView description = text(
                "Hubungkan Facebook Business ST.FASHION untuk melanjutkan integrasi Meta.",
                11, muted, false);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(6);
        card.addView(description, descriptionParams);

        metaConnectButton = text("f   HUBUNGKAN FACEBOOK", 13, Color.WHITE, true);
        metaConnectButton.setGravity(Gravity.CENTER);
        metaConnectButton.setPadding(dp(12), dp(14), dp(12), dp(14));
        metaConnectButton.setBackground(round(Color.rgb(24, 119, 242), 12, Color.TRANSPARENT));

        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, -2);
        buttonParams.topMargin = dp(13);
        card.addView(metaConnectButton, buttonParams);

        metaStatusText = text("Status: Memeriksa koneksi Meta...", 10, muted, false);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(9);
        card.addView(metaStatusText, statusParams);

        metaConnectButton.setOnClickListener(v -> startMetaOAuth());
    }

    /** Membaca metadata koneksi saja; access_token tidak pernah diambil ke aplikasi Android. */
    private void refreshMetaConnectionStatus() {
        if (metaStatusRequestRunning) return;

        String userToken = SupabaseClient.getAccessToken(this);
        if (userToken == null || userToken.trim().isEmpty()) {
            setMetaDisconnected("Status: Sesi admin tidak tersedia. Login kembali.");
            return;
        }

        metaStatusRequestRunning = true;
        String endpoint = SupabaseClient.SUPABASE_URL
                + "/rest/v1/meta_connections?id=eq.st-fashion"
                + "&select=id,meta_user_id,meta_user_name,connected_at,expires_at&limit=1";

        Request request = new Request.Builder()
                .url(endpoint)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + userToken)
                .addHeader("Accept", "application/json")
                .addHeader("Cache-Control", "no-cache")
                .get()
                .build();

        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e("STFASHION_META", "Gagal membaca status koneksi Meta", e);
                runOnUiThread(() -> {
                    metaStatusRequestRunning = false;
                    if (metaStatusText != null) {
                        metaStatusText.setText("Status: Gagal memeriksa koneksi. Periksa internet.");
                    }
                });
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String body = response.body() != null ? response.body().string() : "";
                response.close();

                runOnUiThread(() -> {
                    metaStatusRequestRunning = false;
                    if (code < 200 || code >= 300) {
                        Log.e("STFASHION_META", "Status query HTTP " + code + ": " + body);
                        if (metaStatusText != null) {
                            if (code == 401 || code == 403) {
                                metaStatusText.setText("Status: Akses status Meta belum diizinkan. Jalankan SQL pengaturan akses.");
                            } else {
                                metaStatusText.setText("Status: Gagal membaca koneksi (HTTP " + code + ").");
                            }
                        }
                        return;
                    }

                    try {
                        JSONArray rows = new JSONArray(body);
                        JSONObject row = rows.length() > 0 ? rows.optJSONObject(0) : null;
                        String metaUserId = row == null ? "" : row.optString("meta_user_id", "").trim();
                        String connectedAt = row == null ? "" : row.optString("connected_at", "").trim();
                        String metaUserName = row == null ? "" : row.optString("meta_user_name", "Akun Meta").trim();

                        // expires_at boleh null: koneksi system-user memang dapat tidak memiliki expiry.
                        if (row != null && !metaUserId.isEmpty() && !connectedAt.isEmpty()
                                && !"null".equalsIgnoreCase(connectedAt)) {
                            metaConnected = true;
                            if (metaStatusText != null) {
                                metaStatusText.setText("Status: META TERHUBUNG • " + metaUserName);
                                metaStatusText.setTextColor(0xFF16834A);
                            }
                            if (metaConnectButton != null) {
                                metaConnectButton.setText("f   META TERHUBUNG · HUBUNGKAN ULANG");
                                metaConnectButton.setEnabled(true);
                            }
                            Log.i("STFASHION_META", "Koneksi Meta aktif untuk " + metaUserName
                                    + " (Meta user ID tersedia).");
                        } else {
                            setMetaDisconnected("Status: Menunggu koneksi Meta");
                        }
                    } catch (Exception e) {
                        Log.e("STFASHION_META", "Respons status Meta tidak valid: " + body, e);
                        if (metaStatusText != null) {
                            metaStatusText.setText("Status: Format data koneksi Meta tidak valid.");
                        }
                    }
                });
            }
        });
    }

    private void setMetaDisconnected(String message) {
        metaConnected = false;
        if (metaStatusText != null) {
            metaStatusText.setText(message);
            metaStatusText.setTextColor(muted);
        }
        if (metaConnectButton != null) {
            metaConnectButton.setText("f   HUBUNGKAN FACEBOOK");
            metaConnectButton.setEnabled(true);
        }
    }

    private void startMetaOAuth() {
        String accessToken = SupabaseClient.getAccessToken(this);
        if (accessToken == null || accessToken.trim().isEmpty()) {
            android.widget.Toast.makeText(this,
                    "Sesi admin tidak tersedia. Silakan login kembali.",
                    android.widget.Toast.LENGTH_LONG).show();
            return;
        }

        if (metaConnectButton != null) {
            metaConnectButton.setEnabled(false);
            metaConnectButton.setText("MENYIAPKAN LOGIN...");
        }
        if (metaStatusText != null) metaStatusText.setText("Menghubungi server ST.FASHION...");

        String endpoint = SupabaseClient.SUPABASE_URL
                + "/functions/v1/meta-oauth-callback?action=start";
        MediaType jsonType = MediaType.parse("application/json; charset=utf-8");
        RequestBody requestBody = RequestBody.create(jsonType, "{}");
        Request request = new Request.Builder()
                .url(endpoint)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + accessToken)
                .addHeader("Content-Type", "application/json")
                .post(requestBody)
                .build();

        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e("STFASHION_META", "OAuth request failed", e);
                runOnUiThread(() -> {
                    if (metaConnectButton != null) {
                        metaConnectButton.setEnabled(true);
                        metaConnectButton.setText(metaConnected
                                ? "f   META TERHUBUNG · HUBUNGKAN ULANG"
                                : "f   HUBUNGKAN FACEBOOK");
                    }
                    if (metaStatusText != null) metaStatusText.setText("Status: Koneksi server gagal");
                    android.widget.Toast.makeText(MainActivity.this,
                            "Gagal menghubungi server Supabase. Periksa koneksi internet.",
                            android.widget.Toast.LENGTH_LONG).show();
                });
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String responseBody = response.body() != null ? response.body().string() : "";
                response.close();

                runOnUiThread(() -> {
                    if (metaConnectButton != null) {
                        metaConnectButton.setEnabled(true);
                        metaConnectButton.setText(metaConnected
                                ? "f   META TERHUBUNG · HUBUNGKAN ULANG"
                                : "f   HUBUNGKAN FACEBOOK");
                    }
                    if (code < 200 || code >= 300) {
                        Log.e("STFASHION_META", "OAuth HTTP " + code + ": " + responseBody);
                        if (metaStatusText != null) metaStatusText.setText("Status: Server menolak permintaan (HTTP " + code + ")");
                        android.widget.Toast.makeText(MainActivity.this,
                                "Server OAuth mengembalikan HTTP " + code + ". Periksa Supabase Edge Function Logs.",
                                android.widget.Toast.LENGTH_LONG).show();
                        return;
                    }

                    try {
                        JSONObject result = new JSONObject(responseBody);
                        JSONObject data = result.optJSONObject("data");
                        String loginUrl = result.optString("login_url", "");
                        if (loginUrl.trim().isEmpty()) loginUrl = result.optString("auth_url", "");
                        if (loginUrl.trim().isEmpty()) loginUrl = result.optString("authorization_url", "");
                        if (loginUrl.trim().isEmpty()) loginUrl = result.optString("url", "");
                        if (loginUrl.trim().isEmpty() && data != null) {
                            loginUrl = data.optString("login_url", "");
                            if (loginUrl.trim().isEmpty()) loginUrl = data.optString("auth_url", "");
                            if (loginUrl.trim().isEmpty()) loginUrl = data.optString("authorization_url", "");
                            if (loginUrl.trim().isEmpty()) loginUrl = data.optString("url", "");
                        }

                        boolean success = result.optBoolean("success", !loginUrl.trim().isEmpty());
                        if (!success || loginUrl.trim().isEmpty()) {
                            throw new IllegalArgumentException("URL login tidak ditemukan pada respons Edge Function.");
                        }

                        Uri parsed = Uri.parse(loginUrl);
                        String host = parsed.getHost();
                        if (!"https".equalsIgnoreCase(parsed.getScheme()) || host == null
                                || !(host.equalsIgnoreCase("facebook.com")
                                || host.toLowerCase(Locale.ROOT).endsWith(".facebook.com"))) {
                            throw new IllegalArgumentException("URL otorisasi Facebook tidak valid.");
                        }

                        if (metaStatusText != null) metaStatusText.setText("Status: Membuka persetujuan Facebook...");
                        startActivity(new Intent(Intent.ACTION_VIEW, parsed));
                    } catch (Exception e) {
                        Log.e("STFASHION_META", "Invalid OAuth response: " + responseBody, e);
                        if (metaStatusText != null) metaStatusText.setText("Status: Gagal menyiapkan login");
                        android.widget.Toast.makeText(MainActivity.this,
                                "Respons server tidak valid: " + e.getMessage(),
                                android.widget.Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }


}
