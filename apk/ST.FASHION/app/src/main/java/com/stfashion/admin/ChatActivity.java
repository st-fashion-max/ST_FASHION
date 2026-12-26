package com.stfashion.admin;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

public class ChatActivity extends AppCompatActivity {

    private LinearLayout conversationContainer;
    private LinearLayout messagesContainer;
    private LinearLayout filterChipsContainer;

    private EditText etSearch;
    private JSONArray cachedConversations = new JSONArray();
    private Map<String, Integer> cachedUnreadCounts = new HashMap<>();
    private String activePlatformFilter = "Semua";

    private ScrollView messagesScroll;

    private TextView tvInfo;
    private EditText etMessage;
    private Button btnSend;

    private String selectedConversationId;
    private String selectedConversationName;

    private boolean sending = false;

    private static final MediaType JSON =
            MediaType.get(
                    "application/json; charset=utf-8"
            );
    private static final int UNREAD_PAGE_SIZE = 1000;

    private final Handler listRefreshHandler =
            new Handler(Looper.getMainLooper());

    private boolean showingConversationList = false;

    private final Runnable listRefreshRunnable =
            new Runnable() {
                @Override
                public void run() {

                    if (showingConversationList && !isFinishing()) {

                        loadConversations(false);

                        listRefreshHandler.postDelayed(
                                this, 10000
                        );
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showConversationList();
    }

    // =====================================
    // HALAMAN DAFTAR PELANGGAN
    // =====================================

    private void showConversationList() {

        showingConversationList = true;
        listRefreshHandler.removeCallbacks(listRefreshRunnable);
        selectedConversationId = null;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(24), dp(20), dp(14));
        layout.setBackgroundColor(0xFFF6F2EA);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleBlock = new LinearLayout(this);
        titleBlock.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText("Pesan");
        title.setTextSize(27);
        title.setTextColor(0xFF49372D);
        title.setTypeface(null, Typeface.BOLD);
        titleBlock.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Omnichannel inbox ST.FASHION");
        subtitle.setTextSize(13);
        subtitle.setTextColor(0xFF897C70);
        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(-2, -2);
        subtitleParams.topMargin = dp(3);
        titleBlock.addView(subtitle, subtitleParams);

        header.addView(titleBlock, new LinearLayout.LayoutParams(0, -2, 1));

        TextView refresh = new TextView(this);
        refresh.setText("↻");
        refresh.setTextSize(23);
        refresh.setTextColor(0xFF49372D);
        refresh.setGravity(Gravity.CENTER);
        refresh.setBackground(roundDrawable(Color.WHITE, 14));
        refresh.setElevation(dp(2));
        refresh.setContentDescription("Muat ulang percakapan");
        refresh.setPadding(dp(12), dp(7), dp(12), dp(7));
        refresh.setOnClickListener(v -> loadConversations());
        header.addView(refresh);

        layout.addView(header);

        LinearLayout searchBox = new LinearLayout(this);
        searchBox.setOrientation(LinearLayout.HORIZONTAL);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setPadding(dp(14), 0, dp(14), 0);
        searchBox.setBackground(roundDrawable(Color.WHITE, 15));
        searchBox.setElevation(dp(1));

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(-1, dp(50));
        searchParams.topMargin = dp(20);

        TextView searchIcon = new TextView(this);
        searchIcon.setText("⌕");
        searchIcon.setTextSize(25);
        searchIcon.setTextColor(0xFF897C70);
        searchBox.addView(searchIcon);

        etSearch = new EditText(this);
        etSearch.setSingleLine(true);
        etSearch.setTextSize(14);
        etSearch.setTextColor(0xFF49372D);
        etSearch.setHintTextColor(0xFFAAA096);
        etSearch.setHint("Cari nama atau kontak pelanggan");
        etSearch.setBackgroundColor(Color.TRANSPARENT);
        etSearch.setPadding(dp(10), 0, 0, 0);
        searchBox.addView(
                etSearch,
                new LinearLayout.LayoutParams(0, -1, 1)
        );
        layout.addView(searchBox, searchParams);

        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        filterScroll.setFillViewport(false);

        filterChipsContainer = new LinearLayout(this);
        filterChipsContainer.setOrientation(LinearLayout.HORIZONTAL);
        filterChipsContainer.setGravity(Gravity.CENTER_VERTICAL);
        filterScroll.addView(filterChipsContainer);

        LinearLayout.LayoutParams filterParams =
                new LinearLayout.LayoutParams(-1, dp(48));
        filterParams.topMargin = dp(10);
        layout.addView(filterScroll, filterParams);
        renderFilterChips();

        tvInfo = new TextView(this);
        tvInfo.setText("Memuat percakapan...");
        tvInfo.setTextSize(12);
        tvInfo.setTextColor(0xFF897C70);
        tvInfo.setPadding(dp(2), dp(8), dp(2), dp(8));
        layout.addView(tvInfo);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);
        scrollView.setClipToPadding(false);

        conversationContainer = new LinearLayout(this);
        conversationContainer.setOrientation(LinearLayout.VERTICAL);
        conversationContainer.setPadding(0, dp(3), 0, dp(12));
        scrollView.addView(conversationContainer);

        layout.addView(
                scrollView,
                new LinearLayout.LayoutParams(-1, 0, 1)
        );

        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, -2);
        navParams.topMargin = dp(8);
        layout.addView(AdminUi.bottomNavigation(this, "chat"), navParams);

        setContentView(layout);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderConversationList();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        listRefreshHandler.postDelayed(listRefreshRunnable, 10000);
        loadConversations();
    }

    private void renderFilterChips() {
        if (filterChipsContainer == null) return;

        filterChipsContainer.removeAllViews();
        String[] filters = {"Semua", "Web", "TikTok", "Tokopedia", "Instagram"};

        for (String filter : filters) {
            TextView chip = new TextView(this);
            chip.setText(filter);
            chip.setTextSize(12);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(15), dp(8), dp(15), dp(8));

            boolean selected = filter.equalsIgnoreCase(activePlatformFilter);
            int accent = getPlatformColor(filter);
            int fill = selected ? accent : Color.WHITE;
            int text = selected ? Color.WHITE : accent;

            GradientDrawable chipBackground = roundDrawable(fill, 22);
            if (!selected) chipBackground.setStroke(dp(1), accent);
            chip.setBackground(chipBackground);
            chip.setTextColor(text);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(-2, dp(34));
            params.rightMargin = dp(8);
            chip.setOnClickListener(v -> {
                activePlatformFilter = filter;
                renderFilterChips();
                renderConversationList();
            });
            filterChipsContainer.addView(chip, params);
        }
    }

    private int getPlatformColor(String platform) {
        if (platform == null) return 0xFF49372D;

        switch (platform.toLowerCase(Locale.ROOT)) {
            case "web":
                return 0xFF2878D0;
            case "tiktok":
                return 0xFF171717;
            case "tokopedia":
                return 0xFF159447;
            case "instagram":
                return 0xFF9146B8;
            default:
                return 0xFF49372D;
        }
    }

    private String getConversationPlatform(JSONObject item) {
        String[] keys = {
                "platform", "source", "channel",
                "source_name", "channel_name", "origin", "platform_name"
        };

        for (String key : keys) {
            String raw = item.optString(key, "").trim().toLowerCase(Locale.ROOT);
            if (raw.isEmpty() || "null".equals(raw)) continue;
            if (raw.contains("tiktok")) return "TikTok";
            if (raw.contains("tokopedia")) return "Tokopedia";
            if (raw.contains("instagram")) return "Instagram";
            if (raw.contains("web") || raw.contains("website")) return "Web";
        }

        // chat_conversations yang digunakan versi ini merupakan inbox chat website.
        // Metadata kanal yang tersedia akan selalu diprioritaskan di atas.
        return "Web";
    }

    private String getPlatformMark(String platform) {
        if ("TikTok".equals(platform)) return "♪";
        if ("Tokopedia".equals(platform)) return "T";
        if ("Instagram".equals(platform)) return "◎";
        return "W";
    }

    private String getInitial(String name) {
        if (name == null || name.trim().isEmpty()) return "P";
        return name.trim().substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private GradientDrawable roundDrawable(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    // =====================================
    // MENGAMBIL DAFTAR PERCAKAPAN
    // =====================================

    private void loadConversations() {
        loadConversations(true);
    }

    private void loadConversations(boolean showLoading) {

        String token = SupabaseClient.getAccessToken(this);

        if (token == null || token.isEmpty()) {
            if (tvInfo != null) {
                tvInfo.setText("Sesi Admin tidak ditemukan.");
            }
            return;
        }

        if (showLoading) {
            tvInfo.setText("Mengambil data pelanggan...");
            conversationContainer.removeAllViews();
        }

        String url = SupabaseClient.SUPABASE_URL
                + "/rest/v1/chat_conversations"
                + "?select=*"
                + "&order=last_message_at.desc";

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Accept", "application/json")
                .get()
                .build();

        SupabaseClient.client.newCall(request).enqueue(
                new Callback() {

                    @Override
                    public void onFailure(Call call, IOException e) {
                        runOnUiThread(() -> {
                            if (showingConversationList && tvInfo != null) {
                                tvInfo.setText("Koneksi gagal.");
                            }
                        });
                    }

                    @Override
                    public void onResponse(
                            Call call,
                            Response response
                    ) throws IOException {

                        String result = response.body() != null
                                ? response.body().string() : "";

                        int code = response.code();
                        response.close();

                        if (code < 200 || code >= 300) {
                            runOnUiThread(() -> {
                                if (showingConversationList && tvInfo != null) {
                                    tvInfo.setText(
                                            "Gagal mengambil pelanggan. HTTP " + code
                                    );
                                }
                            });
                            return;
                        }

                        try {
                            JSONArray data = new JSONArray(result);

                            runOnUiThread(() -> {
                                if (showingConversationList) {
                                    loadUnreadCounts(data);
                                }
                            });

                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (showingConversationList && tvInfo != null) {
                                    tvInfo.setText("Format data tidak sesuai.");
                                }
                            });
                        }
                    }
                }
        );
    }

    // Mengambil jumlah pesan belum dibaca untuk setiap percakapan.
    private void loadUnreadCounts(JSONArray conversations) {

        String token = SupabaseClient.getAccessToken(this);

        if (token == null || token.isEmpty()) {
            return;
        }

        Map<String, Integer> unreadCounts = new HashMap<>();

        loadUnreadPage(
                conversations,
                unreadCounts,
                token,
                0
        );
    }

    private void loadUnreadPage(
            JSONArray conversations,
            Map<String, Integer> unreadCounts,
            String token,
            int offset
    ) {

        String url = SupabaseClient.SUPABASE_URL
                + "/rest/v1/chat_messages"
                + "?select=conversation_id"
                + "&sender_role=neq.admin"
                + "&read_at=is.null";

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Prefer", "count=exact")
                .addHeader(
                        "Range",
                        offset + "-" + (offset + UNREAD_PAGE_SIZE - 1)
                )
                .addHeader("Range-Unit", "items")
                .get()
                .build();

        SupabaseClient.client.newCall(request).enqueue(
                new Callback() {

                    @Override
                    public void onFailure(Call call, IOException e) {
                        runOnUiThread(() -> {
                            if (showingConversationList && tvInfo != null) {
                                tvInfo.setText(
                                        "Gagal menghitung pesan baru."
                                );
                            }
                        });
                    }

                    @Override
                    public void onResponse(
                            Call call,
                            Response response
                    ) throws IOException {

                        String result = response.body() != null
                                ? response.body().string() : "";

                        String range = response.header("Content-Range");

                        int code = response.code();
                        response.close();

                        if (code < 200 || code >= 300) {
                            runOnUiThread(() -> {
                                if (showingConversationList && tvInfo != null) {
                                    tvInfo.setText(
                                            "Gagal menghitung pesan. HTTP " + code
                                    );
                                }
                            });
                            return;
                        }

                        try {
                            JSONArray messages = new JSONArray(result);

                            for (int i = 0; i < messages.length(); i++) {
                                JSONObject item = messages.getJSONObject(i);

                                String conversationId =
                                        item.optString("conversation_id", "");

                                if (!conversationId.isEmpty()) {
                                    Integer oldCount =
                                            unreadCounts.get(conversationId);

                                    unreadCounts.put(
                                            conversationId,
                                            oldCount == null ? 1 : oldCount + 1
                                    );
                                }
                            }

                            int total = parseContentRangeTotal(range);
                            int nextOffset = offset + messages.length();

                            boolean hasMore;

                            if (total >= 0) {
                                hasMore = nextOffset < total;
                            } else {
                                hasMore = messages.length() == UNREAD_PAGE_SIZE;
                            }

                            if (hasMore && messages.length() > 0) {
                                loadUnreadPage(
                                        conversations,
                                        unreadCounts,
                                        token,
                                        nextOffset
                                );
                            } else {
                                runOnUiThread(() -> {
                                    if (showingConversationList) {
                                        showConversations(
                                                conversations,
                                                unreadCounts
                                        );
                                    }
                                });
                            }

                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (showingConversationList && tvInfo != null) {
                                    tvInfo.setText(
                                            "Gagal membaca jumlah pesan baru."
                                    );
                                }
                            });
                        }
                    }
                }
        );
    }

    private int parseContentRangeTotal(String range) {

        if (range == null) {
            return -1;
        }

        int slash = range.lastIndexOf("/");

        if (slash < 0) {
            return -1;
        }

        String total = range.substring(slash + 1).trim();

        try {
            return Integer.parseInt(total);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // =====================================
    // MENAMPILKAN DAFTAR PELANGGAN
    // =====================================

    private void showConversations(
            JSONArray data,
            Map<String, Integer> unreadCounts
    ) {
        cachedConversations = data == null ? new JSONArray() : data;
        cachedUnreadCounts = unreadCounts == null
                ? new HashMap<>()
                : new HashMap<>(unreadCounts);
        renderConversationList();
    }

    private void renderConversationList() {
        if (conversationContainer == null || tvInfo == null) return;

        conversationContainer.removeAllViews();

        if (cachedConversations.length() == 0) {
            tvInfo.setText("Belum ada percakapan pelanggan.");
            return;
        }

        String query = etSearch == null
                ? ""
                : etSearch.getText().toString().trim().toLowerCase(Locale.ROOT);

        int visibleCount = 0;

        for (int i = 0; i < cachedConversations.length(); i++) {
            JSONObject item = cachedConversations.optJSONObject(i);
            if (item == null) continue;

            String id = getValue(item, "id", "");
            String name = getValue(item, "visitor_name", "Pelanggan");
            String contact = getValue(item, "visitor_contact", "Kontak belum tersedia");
            String platform = getConversationPlatform(item);

            boolean matchesPlatform = "Semua".equals(activePlatformFilter)
                    || activePlatformFilter.equalsIgnoreCase(platform);

            String searchable = (name + " " + contact).toLowerCase(Locale.ROOT);
            boolean matchesSearch = query.isEmpty() || searchable.contains(query);
            if (!matchesPlatform || !matchesSearch) continue;

            visibleCount++;

            Integer unreadValue = cachedUnreadCounts.get(id);
            int unread = unreadValue == null ? 0 : unreadValue;

            String preview = getValue(
                    item,
                    "last_message",
                    getValue(item, "last_message_text",
                            getValue(item, "last_message_preview",
                                    "Buka percakapan untuk melihat pesan"))
            );
            String lastMessage = getValue(item, "last_message_at", "");

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(13), dp(13), dp(13), dp(13));
            card.setBackground(roundDrawable(Color.WHITE, 17));
            card.setElevation(dp(2));
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = dp(10);

            FrameLayout avatarFrame = new FrameLayout(this);
            LinearLayout.LayoutParams avatarFrameParams =
                    new LinearLayout.LayoutParams(dp(54), dp(54));
            avatarFrameParams.rightMargin = dp(12);

            TextView avatar = new TextView(this);
            avatar.setText(getInitial(name));
            avatar.setTextSize(20);
            avatar.setTypeface(null, Typeface.BOLD);
            avatar.setTextColor(0xFF49372D);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(roundDrawable(0xFFEDE3D8, 30));
            avatarFrame.addView(avatar, new FrameLayout.LayoutParams(-1, -1));

            TextView platformBadge = new TextView(this);
            platformBadge.setText(getPlatformMark(platform));
            platformBadge.setTextSize(10);
            platformBadge.setTypeface(null, Typeface.BOLD);
            platformBadge.setTextColor(Color.WHITE);
            platformBadge.setGravity(Gravity.CENTER);
            GradientDrawable platformBadgeBg =
                    roundDrawable(getPlatformColor(platform), 20);
            platformBadgeBg.setStroke(dp(2), Color.WHITE);
            platformBadge.setBackground(platformBadgeBg);

            FrameLayout.LayoutParams platformBadgeParams =
                    new FrameLayout.LayoutParams(
                            dp(22), dp(22), Gravity.END | Gravity.BOTTOM
                    );
            avatarFrame.addView(platformBadge, platformBadgeParams);
            card.addView(avatarFrame, avatarFrameParams);

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);

            LinearLayout.LayoutParams detailsParams =
                    new LinearLayout.LayoutParams(0, -2, 1);

            LinearLayout nameRow = new LinearLayout(this);
            nameRow.setOrientation(LinearLayout.HORIZONTAL);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView customerName = new TextView(this);
            customerName.setText(name);
            customerName.setTextSize(15);
            customerName.setTextColor(0xFF49372D);
            customerName.setTypeface(null, unread > 0 ? Typeface.BOLD : Typeface.NORMAL);
            customerName.setMaxLines(1);
            customerName.setEllipsize(android.text.TextUtils.TruncateAt.END);
            nameRow.addView(customerName, new LinearLayout.LayoutParams(0, -2, 1));

            if (unread > 0) {
                TextView unreadBadge = new TextView(this);
                unreadBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
                unreadBadge.setTextSize(10);
                unreadBadge.setTypeface(null, Typeface.BOLD);
                unreadBadge.setTextColor(Color.WHITE);
                unreadBadge.setGravity(Gravity.CENTER);
                unreadBadge.setPadding(dp(7), dp(3), dp(7), dp(3));
                unreadBadge.setBackground(roundDrawable(0xFFD92D36, 15));

                LinearLayout.LayoutParams unreadParams =
                        new LinearLayout.LayoutParams(-2, dp(21));
                unreadParams.leftMargin = dp(6);
                nameRow.addView(unreadBadge, unreadParams);
            }

            details.addView(nameRow);

            TextView messagePreview = new TextView(this);
            messagePreview.setText(preview);
            messagePreview.setTextSize(12);
            messagePreview.setTextColor(unread > 0 ? 0xFF49372D : 0xFF897C70);
            messagePreview.setTypeface(null, unread > 0 ? Typeface.BOLD : Typeface.NORMAL);
            messagePreview.setMaxLines(1);
            messagePreview.setEllipsize(android.text.TextUtils.TruncateAt.END);

            LinearLayout.LayoutParams previewParams =
                    new LinearLayout.LayoutParams(-1, -2);
            previewParams.topMargin = dp(5);
            details.addView(messagePreview, previewParams);

            TextView contactText = new TextView(this);
            contactText.setText(contact);
            contactText.setTextSize(11);
            contactText.setTextColor(0xFFAAA096);
            contactText.setMaxLines(1);
            contactText.setEllipsize(android.text.TextUtils.TruncateAt.END);

            LinearLayout.LayoutParams contactParams =
                    new LinearLayout.LayoutParams(-1, -2);
            contactParams.topMargin = dp(3);
            details.addView(contactText, contactParams);

            card.addView(details, detailsParams);

            LinearLayout rightColumn = new LinearLayout(this);
            rightColumn.setOrientation(LinearLayout.VERTICAL);
            rightColumn.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

            TextView time = new TextView(this);
            time.setText(lastMessage.isEmpty() ? "" : formatTimestamp(lastMessage));
            time.setTextSize(10);
            time.setTextColor(0xFFAAA096);
            time.setGravity(Gravity.END);
            rightColumn.addView(time);

            if (unread > 0) {
                TextView unreadDot = new TextView(this);
                unreadDot.setText("●");
                unreadDot.setTextSize(11);
                unreadDot.setTextColor(0xFFD92D36);
                unreadDot.setGravity(Gravity.END);

                LinearLayout.LayoutParams dotParams =
                        new LinearLayout.LayoutParams(-2, -2);
                dotParams.topMargin = dp(7);
                rightColumn.addView(unreadDot, dotParams);
            }

            // Hapus seluruh percakapan dan semua pesan milik pelanggan ini.
            TextView deleteConversationButton = new TextView(this);
            deleteConversationButton.setText("🗑");
            deleteConversationButton.setTextSize(15);
            deleteConversationButton.setTextColor(0xFFB5473B);
            deleteConversationButton.setGravity(Gravity.CENTER);
            deleteConversationButton.setContentDescription("Hapus seluruh percakapan");
            deleteConversationButton.setBackground(roundDrawable(0xFFFFEFEC, 12));
            LinearLayout.LayoutParams deleteConversationParams =
                    new LinearLayout.LayoutParams(dp(34), dp(34));
            deleteConversationParams.topMargin = dp(8);
            rightColumn.addView(deleteConversationButton, deleteConversationParams);
            deleteConversationButton.setOnClickListener(v ->
                    confirmDeleteConversation(id, name)
            );

            LinearLayout.LayoutParams rightParams =
                    new LinearLayout.LayoutParams(-2, -2);
            rightParams.leftMargin = dp(8);
            card.addView(rightColumn, rightParams);

            card.setOnClickListener(v -> {
                if (!id.isEmpty()) openConversation(id, name, contact);
            });

            conversationContainer.addView(card, cardParams);
        }

        if (visibleCount == 0) {
            tvInfo.setText("Tidak ada percakapan yang cocok dengan pencarian atau filter.");
        } else {
            tvInfo.setText(visibleCount + " dari "
                    + cachedConversations.length() + " percakapan");
        }
    }

    // =====================================
    // MEMBUKA RUANG PERCAKAPAN
    // =====================================

    private void openConversation(
            String conversationId,
            String customerName,
            String contact
    ) {
        showingConversationList = false;
        listRefreshHandler.removeCallbacks(listRefreshRunnable);

        selectedConversationId = conversationId;
        selectedConversationName = customerName;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(18), dp(16), dp(12));
        layout.setBackgroundColor(0xFFF6F2EA);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(12));

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(35);
        back.setTextColor(0xFF49372D);
        back.setGravity(Gravity.CENTER);
        back.setBackground(roundDrawable(Color.WHITE, 14));
        back.setPadding(dp(9), 0, dp(9), dp(3));
        back.setOnClickListener(v -> showConversationList());
        header.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));

        TextView avatar = new TextView(this);
        avatar.setText(getInitial(customerName));
        avatar.setTextSize(17);
        avatar.setTypeface(null, Typeface.BOLD);
        avatar.setTextColor(0xFF49372D);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(roundDrawable(0xFFEDE3D8, 30));

        LinearLayout.LayoutParams avatarParams =
                new LinearLayout.LayoutParams(dp(42), dp(42));
        avatarParams.leftMargin = dp(11);
        header.addView(avatar, avatarParams);

        LinearLayout customerInfo = new LinearLayout(this);
        customerInfo.setOrientation(LinearLayout.VERTICAL);

        TextView name = new TextView(this);
        name.setText(customerName);
        name.setTextSize(16);
        name.setTextColor(0xFF49372D);
        name.setTypeface(null, Typeface.BOLD);
        customerInfo.addView(name);

        TextView phone = new TextView(this);
        phone.setText(contact);
        phone.setTextSize(11);
        phone.setTextColor(0xFF897C70);
        LinearLayout.LayoutParams phoneParams =
                new LinearLayout.LayoutParams(-2, -2);
        phoneParams.topMargin = dp(2);
        customerInfo.addView(phone, phoneParams);

        LinearLayout.LayoutParams customerInfoParams =
                new LinearLayout.LayoutParams(0, -2, 1);
        customerInfoParams.leftMargin = dp(10);
        header.addView(customerInfo, customerInfoParams);

        TextView channel = new TextView(this);
        channel.setText("WEB");
        channel.setTextSize(10);
        channel.setTypeface(null, Typeface.BOLD);
        channel.setTextColor(Color.WHITE);
        channel.setGravity(Gravity.CENTER);
        channel.setPadding(dp(10), dp(6), dp(10), dp(6));
        channel.setBackground(roundDrawable(getPlatformColor("Web"), 18));
        header.addView(channel);

        layout.addView(header);

        tvInfo = new TextView(this);
        tvInfo.setText("Memuat pesan...");
        tvInfo.setTextSize(11);
        tvInfo.setTextColor(0xFF897C70);
        tvInfo.setPadding(dp(2), dp(4), dp(2), dp(8));
        layout.addView(tvInfo);

        messagesScroll = new ScrollView(this);
        messagesScroll.setFillViewport(true);
        messagesScroll.setClipToPadding(false);

        messagesContainer = new LinearLayout(this);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        messagesContainer.setPadding(0, dp(8), 0, dp(10));
        messagesScroll.addView(messagesContainer);

        layout.addView(
                messagesScroll,
                new LinearLayout.LayoutParams(-1, 0, 1)
        );

        LinearLayout inputArea = new LinearLayout(this);
        inputArea.setOrientation(LinearLayout.HORIZONTAL);
        inputArea.setGravity(Gravity.CENTER_VERTICAL);
        inputArea.setPadding(dp(7), dp(7), dp(7), dp(7));
        inputArea.setBackground(roundDrawable(Color.WHITE, 17));
        inputArea.setElevation(dp(2));

        LinearLayout.LayoutParams inputAreaParams =
                new LinearLayout.LayoutParams(-1, -2);
        inputAreaParams.topMargin = dp(8);

        Button btnQuickReply = new Button(this);
        btnQuickReply.setText("⚡ Template");
        btnQuickReply.setTextSize(10);
        btnQuickReply.setAllCaps(false);
        btnQuickReply.setTextColor(0xFF49372D);
        btnQuickReply.setMinWidth(0);
        btnQuickReply.setPadding(dp(7), 0, dp(7), 0);
        btnQuickReply.setBackground(roundDrawable(0xFFF0E8DE, 12));
        btnQuickReply.setOnClickListener(v -> showQuickReplyPicker());

        LinearLayout.LayoutParams quickParams =
                new LinearLayout.LayoutParams(-2, dp(43));
        quickParams.rightMargin = dp(7);
        inputArea.addView(btnQuickReply, quickParams);

        etMessage = new EditText(this);
        etMessage.setHint("Tulis balasan...");
        etMessage.setTextSize(13);
        etMessage.setTextColor(0xFF49372D);
        etMessage.setHintTextColor(0xFFAAA096);
        etMessage.setMinHeight(dp(43));
        etMessage.setMaxLines(4);
        etMessage.setPadding(dp(11), dp(8), dp(11), dp(8));
        etMessage.setBackground(roundDrawable(0xFFF7F5F1, 12));

        inputArea.addView(
                etMessage,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        btnSend = new Button(this);
        btnSend.setText("➤");
        btnSend.setTextSize(17);
        btnSend.setAllCaps(false);
        btnSend.setTextColor(Color.WHITE);
        btnSend.setMinWidth(0);
        btnSend.setPadding(0, 0, 0, dp(2));
        btnSend.setBackground(roundDrawable(0xFF49372D, 13));

        LinearLayout.LayoutParams sendParams =
                new LinearLayout.LayoutParams(dp(45), dp(43));
        sendParams.leftMargin = dp(7);
        inputArea.addView(btnSend, sendParams);

        layout.addView(inputArea, inputAreaParams);

        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, -2);
        navParams.topMargin = dp(7);
        layout.addView(AdminUi.bottomNavigation(this, "chat"), navParams);

        setContentView(layout);
        btnSend.setOnClickListener(v -> sendMessage());
        loadMessages();
    }

    // =====================================
    // MENGAMBIL RIWAYAT PESAN
    // =====================================

    private void loadMessages() {

        final String conversationId =
                selectedConversationId;

        String token =
                SupabaseClient.getAccessToken(this);

        if (token == null || token.isEmpty()) {

            tvInfo.setText("Sesi Admin tidak ditemukan.");

            return;
        }

        tvInfo.setText("Mengambil riwayat pesan...");

        messagesContainer.removeAllViews();

        String url = SupabaseClient.SUPABASE_URL
                + "/rest/v1/chat_messages"
                + "?select=id,conversation_id,sender_role,message,created_at,read_at"
                + "&conversation_id=eq." + conversationId
                + "&order=created_at.asc";

        Request request = new Request.Builder()
                .url(url)
                .addHeader(
                        "apikey",
                        SupabaseClient.SUPABASE_KEY
                )
                .addHeader(
                        "Authorization",
                        "Bearer " + token
                )
                .addHeader("Accept", "application/json")
                .get()
                .build();

        SupabaseClient.client.newCall(request).enqueue(
                new Callback() {

                    @Override
                    public void onFailure(
                            Call call,
                            IOException e
                    ) {

                        runOnUiThread(() -> {

                            if (!conversationId.equals(
                                    selectedConversationId
                            )) return;

                            tvInfo.setText(
                                    "Koneksi gagal mengambil pesan."
                            );
                        });
                    }

                    @Override
                    public void onResponse(
                            Call call,
                            Response response
                    ) throws IOException {

                        String result = response.body() != null
                                ? response.body().string()
                                : "";

                        int code = response.code();

                        response.close();

                        if (code < 200 || code >= 300) {

                            runOnUiThread(() -> {

                                if (!conversationId.equals(
                                        selectedConversationId
                                )) return;

                                tvInfo.setText(
                                        "Gagal mengambil pesan. HTTP "
                                                + code
                                );
                            });

                            return;
                        }

                        try {

                            JSONArray messages =
                                    new JSONArray(result);

                            runOnUiThread(() -> {

                                if (!conversationId.equals(
                                        selectedConversationId
                                )) return;

                                showMessages(messages);

                            });

                            markMessagesRead(conversationId);

                        } catch (Exception e) {

                            runOnUiThread(() ->
                                    tvInfo.setText(
                                            "Data pesan tidak sesuai."
                                    )
                            );
                        }
                    }
                }
        );
    }

    // =====================================
    // MENAMPILKAN BUBBLE CHAT
    // =====================================

    private void showMessages(JSONArray messages) {
        messagesContainer.removeAllViews();

        if (messages.length() == 0) {
            tvInfo.setText("Belum ada pesan dalam percakapan ini.");
            return;
        }

        tvInfo.setText(messages.length() + " pesan");

        for (int i = 0; i < messages.length(); i++) {
            JSONObject item = messages.optJSONObject(i);
            if (item == null) continue;

            String sender = getValue(item, "sender_role", "customer");
            String message = getValue(item, "message", "");
            String createdAt = getValue(item, "created_at", "");
            boolean isAdmin = sender.equalsIgnoreCase("admin");

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(isAdmin ? Gravity.END : Gravity.START);

            LinearLayout bubble = new LinearLayout(this);
            bubble.setOrientation(LinearLayout.VERTICAL);
            bubble.setPadding(dp(13), dp(10), dp(13), dp(9));

            int bubbleColor = isAdmin ? 0xFF49372D : 0xFFEAE7E2;
            int primaryText = isAdmin ? Color.WHITE : 0xFF403A34;
            int secondaryText = isAdmin ? 0xFFD8CEC4 : 0xFF8A8178;

            bubble.setBackground(roundDrawable(bubbleColor, 17));
            bubble.setElevation(dp(1));

            TextView senderName = new TextView(this);
            senderName.setText(isAdmin ? "Admin ST.FASHION" : selectedConversationName);
            senderName.setTextSize(10);
            senderName.setTypeface(null, Typeface.BOLD);
            senderName.setTextColor(secondaryText);
            bubble.addView(senderName);

            TextView messageText = new TextView(this);
            messageText.setText(message);
            messageText.setTextSize(14);
            messageText.setTextColor(primaryText);
            messageText.setLineSpacing(dp(2), 1.0f);
            messageText.setMaxWidth(dp(275));

            LinearLayout.LayoutParams messageParams =
                    new LinearLayout.LayoutParams(-2, -2);
            messageParams.topMargin = dp(4);
            bubble.addView(messageText, messageParams);

            TextView time = new TextView(this);
            time.setText(formatTimestamp(createdAt));
            time.setTextSize(9);
            time.setTextColor(secondaryText);
            time.setGravity(Gravity.END);

            LinearLayout.LayoutParams timeParams =
                    new LinearLayout.LayoutParams(-1, -2);
            timeParams.topMargin = dp(6);
            bubble.addView(time, timeParams);

            LinearLayout.LayoutParams bubbleParams =
                    new LinearLayout.LayoutParams(-2, -2);
            bubbleParams.bottomMargin = dp(10);
            bubbleParams.leftMargin = isAdmin ? dp(42) : 0;
            bubbleParams.rightMargin = isAdmin ? 0 : dp(42);

            row.addView(bubble, bubbleParams);

            // Tekan dan tahan bubble untuk menghapus satu pesan saja.
            final String messageId = getValue(item, "id", "");
            bubble.setOnLongClickListener(v -> {
                confirmDeleteMessage(messageId, message, sender);
                return true;
            });
            bubble.setClickable(true);
            bubble.setLongClickable(true);

            messagesContainer.addView(row);
        }

        messagesScroll.post(() ->
                messagesScroll.fullScroll(View.FOCUS_DOWN)
        );
    }

    // =====================================
    // HAPUS SATU PESAN
    // =====================================

    private void confirmDeleteMessage(String messageId, String message, String senderRole) {
        if (messageId == null || messageId.trim().isEmpty()) {
            Toast.makeText(this, "ID pesan tidak ditemukan.", Toast.LENGTH_SHORT).show();
            return;
        }

        String senderLabel = senderRole != null && senderRole.equalsIgnoreCase("admin")
                ? "balasan Admin" : "pesan pelanggan";
        String preview = message == null ? "" : message.trim();
        if (preview.length() > 120) preview = preview.substring(0, 120) + "…";

        new AlertDialog.Builder(this)
                .setTitle("Hapus satu pesan?")
                .setMessage("Hapus " + senderLabel + " ini?\n\n“" + preview
                        + "”\n\nPesan akan dihapus dari riwayat chat website.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus Pesan", (dialog, which) ->
                        deleteSingleMessage(messageId)
                )
                .show();
    }

    private void deleteSingleMessage(String messageId) {
        String token = SupabaseClient.getAccessToken(this);
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Sesi Admin tidak ditemukan.", Toast.LENGTH_SHORT).show();
            return;
        }

        final String conversationId = selectedConversationId;
        String url = SupabaseClient.SUPABASE_URL
                + "/rest/v1/chat_messages"
                + "?id=eq." + messageId
                + "&conversation_id=eq." + conversationId;

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Prefer", "return=minimal")
                .delete()
                .build();

        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(
                        ChatActivity.this,
                        "Gagal menghapus pesan. Periksa koneksi internet.",
                        Toast.LENGTH_LONG
                ).show());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String body = response.body() != null ? response.body().string() : "";
                response.close();

                runOnUiThread(() -> {
                    if (code >= 200 && code < 300) {
                        Toast.makeText(ChatActivity.this,
                                "Pesan berhasil dihapus.", Toast.LENGTH_SHORT).show();
                        if (conversationId != null
                                && conversationId.equals(selectedConversationId)) {
                            loadMessages();
                        }
                    } else {
                        Toast.makeText(ChatActivity.this,
                                "Gagal menghapus pesan. HTTP " + code + ": " + body,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    // =====================================
    // HAPUS SELURUH PERCAKAPAN
    // =====================================

    private void confirmDeleteConversation(String conversationId, String customerName) {
        if (conversationId == null || conversationId.trim().isEmpty()) {
            Toast.makeText(this, "ID percakapan tidak ditemukan.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Hapus seluruh percakapan?")
                .setMessage("Percakapan dengan " + customerName
                        + " beserta SELURUH pesan di dalamnya akan dihapus permanen dari chat website.\n\n"
                        + "Tindakan ini tidak dapat dibatalkan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus Semua", (dialog, which) ->
                        deleteWholeConversation(conversationId)
                )
                .show();
    }

    private void deleteWholeConversation(String conversationId) {
        String token = SupabaseClient.getAccessToken(this);
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Sesi Admin tidak ditemukan.", Toast.LENGTH_SHORT).show();
            return;
        }

        JSONObject payload = new JSONObject();
        try {
            payload.put("p_conversation_id", conversationId);
        } catch (Exception e) {
            Toast.makeText(this, "Data percakapan tidak valid.", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestBody body = RequestBody.create(payload.toString(), JSON);
        String url = SupabaseClient.SUPABASE_URL
                + "/rest/v1/rpc/stf_admin_delete_conversation";

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(
                        ChatActivity.this,
                        "Gagal menghapus percakapan. Periksa koneksi internet.",
                        Toast.LENGTH_LONG
                ).show());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String result = response.body() != null ? response.body().string() : "";
                response.close();

                runOnUiThread(() -> {
                    if (code >= 200 && code < 300) {
                        Toast.makeText(ChatActivity.this,
                                "Seluruh percakapan berhasil dihapus.", Toast.LENGTH_SHORT).show();
                        if (showingConversationList) {
                            loadConversations();
                        }
                    } else {
                        Toast.makeText(ChatActivity.this,
                                "Gagal menghapus percakapan. HTTP " + code + ": " + result,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    // =====================================
    // MENGIRIM PESAN ADMIN KE SUPABASE
    // =====================================

    private void sendMessage() {

        if (sending) return;

        String message = etMessage.getText()
                .toString()
                .trim();

        if (message.isEmpty()) {

            etMessage.setError(
                    "Pesan tidak boleh kosong."
            );

            return;
        }

        String token =
                SupabaseClient.getAccessToken(this);

        if (token == null || token.isEmpty()) {

            Toast.makeText(
                    this,
                    "Sesi Admin tidak ditemukan.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        final String conversationId =
                selectedConversationId;

        sending = true;

        btnSend.setEnabled(false);

        try {

            JSONObject json = new JSONObject();

            json.put(
                    "conversation_id",
                    conversationId
            );

            json.put(
                    "sender_role",
                    "admin"
            );

            json.put(
                    "message",
                    message
            );

            RequestBody body =
                    RequestBody.create(
                            json.toString(),
                            JSON
                    );

            String url =
                    SupabaseClient.SUPABASE_URL
                            + "/rest/v1/chat_messages";

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader(
                            "apikey",
                            SupabaseClient.SUPABASE_KEY
                    )
                    .addHeader(
                            "Authorization",
                            "Bearer " + token
                    )
                    .addHeader(
                            "Content-Type",
                            "application/json"
                    )
                    .addHeader(
                            "Prefer",
                            "return=minimal"
                    )
                    .post(body)
                    .build();

            SupabaseClient.client.newCall(request).enqueue(
                    new Callback() {

                        @Override
                        public void onFailure(
                                Call call,
                                IOException e
                        ) {

                            runOnUiThread(() -> {

                                sending = false;

                                btnSend.setEnabled(true);

                                Toast.makeText(
                                        ChatActivity.this,
                                        "Gagal mengirim. Periksa internet.",
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                        }

                        @Override
                        public void onResponse(
                                Call call,
                                Response response
                        ) throws IOException {

                            String result =
                                    response.body() != null
                                            ? response.body().string()
                                            : "";

                            int code = response.code();

                            response.close();

                            boolean success =
                                    code >= 200 && code < 300;

                            runOnUiThread(() -> {

                                sending = false;

                                btnSend.setEnabled(true);

                                if (success) {

                                    etMessage.setText("");

                                    Toast.makeText(
                                            ChatActivity.this,
                                            "Pesan berhasil dikirim.",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    updateConversationTimestamp(
                                            conversationId
                                    );

                                    loadMessages();

                                } else {

                                    Toast.makeText(
                                            ChatActivity.this,
                                            "Gagal mengirim pesan. HTTP "
                                                    + code
                                                    + ": "
                                                    + result,
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });
                        }
                    }
            );

        } catch (Exception e) {

            sending = false;

            btnSend.setEnabled(true);

            Toast.makeText(
                    this,
                    "Terjadi kesalahan saat membuat pesan.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // =====================================
    // TEMPLATE BALASAN CEPAT (LOKAL)
    // =====================================

    private void showQuickReplyPicker() {
        List<String> templates = QuickReplyStore.getTemplates(this);
        String[] labels = templates.toArray(new String[0]);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Pilih Balasan Cepat")
                .setItems(labels, (dialog, which) -> {
                    if (which >= 0 && which < labels.length && etMessage != null) {
                        etMessage.setText(labels[which]);
                        etMessage.setSelection(etMessage.getText().length());
                    }
                })
                .setPositiveButton("Tambah", (dialog, which) ->
                        showQuickReplyEditor(-1, "")
                )
                .setNeutralButton("Kelola", (dialog, which) ->
                        showQuickReplyManager()
                )
                .setNegativeButton("Tutup", null);

        if (templates.isEmpty()) {
            builder.setMessage("Belum ada template. Tekan Tambah untuk membuat template pertama.");
        }

        builder.show();
    }

    private void showQuickReplyManager() {
        List<String> templates = QuickReplyStore.getTemplates(this);
        String[] labels = templates.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("Kelola Template Balasan")
                .setItems(labels, (dialog, which) ->
                        showQuickReplyItemActions(which)
                )
                .setPositiveButton("Tambah Template", (dialog, which) ->
                        showQuickReplyEditor(-1, "")
                )
                .setNegativeButton("Selesai", null)
                .show();
    }

    private void showQuickReplyItemActions(int index) {
        List<String> templates = QuickReplyStore.getTemplates(this);
        if (index < 0 || index >= templates.size()) {
            return;
        }

        String selectedTemplate = templates.get(index);

        new AlertDialog.Builder(this)
                .setTitle("Template Balasan")
                .setItems(new String[]{"Gunakan", "Edit", "Hapus"}, (dialog, which) -> {
                    if (which == 0) {
                        if (etMessage != null) {
                            etMessage.setText(selectedTemplate);
                            etMessage.setSelection(etMessage.getText().length());
                        }
                    } else if (which == 1) {
                        showQuickReplyEditor(index, selectedTemplate);
                    } else if (which == 2) {
                        confirmDeleteQuickReply(index);
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showQuickReplyEditor(int index, String currentText) {
        EditText input = new EditText(this);
        input.setText(currentText);
        input.setHint("Tulis isi template...");
        input.setMinLines(2);
        input.setMaxLines(5);
        input.setPadding(dp(14), dp(10), dp(14), dp(10));

        new AlertDialog.Builder(this)
                .setTitle(index < 0 ? "Tambah Template" : "Edit Template")
                .setView(input)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String value = input.getText().toString().trim();

                    if (value.isEmpty()) {
                        Toast.makeText(
                                this,
                                "Isi template tidak boleh kosong.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    boolean saved;
                    if (index < 0) {
                        saved = QuickReplyStore.addTemplate(this, value);
                    } else {
                        saved = QuickReplyStore.updateTemplate(this, index, value);
                    }

                    Toast.makeText(
                            this,
                            saved ? "Template berhasil disimpan." : "Gagal menyimpan template.",
                            Toast.LENGTH_SHORT
                    ).show();

                    if (saved) {
                        showQuickReplyManager();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void confirmDeleteQuickReply(int index) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Template?")
                .setMessage("Template ini akan dihapus dari penyimpanan HP.")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    boolean deleted = QuickReplyStore.deleteTemplate(this, index);
                    Toast.makeText(
                            this,
                            deleted ? "Template berhasil dihapus." : "Gagal menghapus template.",
                            Toast.LENGTH_SHORT
                    ).show();

                    if (deleted) {
                        showQuickReplyManager();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // =====================================
    // MEMPERBARUI WAKTU PERCAKAPAN
    // =====================================

    private void updateConversationTimestamp(
            String conversationId
    ) {

        String token =
                SupabaseClient.getAccessToken(this);

        if (token == null) return;

        try {

            String timestamp = currentTimestamp();

            JSONObject json = new JSONObject();

            json.put("last_message_at", timestamp);
            json.put("updated_at", timestamp);

            RequestBody body =
                    RequestBody.create(
                            json.toString(),
                            JSON
                    );

            String url =
                    SupabaseClient.SUPABASE_URL
                            + "/rest/v1/chat_conversations"
                            + "?id=eq." + conversationId;

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader(
                            "apikey",
                            SupabaseClient.SUPABASE_KEY
                    )
                    .addHeader(
                            "Authorization",
                            "Bearer " + token
                    )
                    .addHeader(
                            "Content-Type",
                            "application/json"
                    )
                    .addHeader(
                            "Prefer",
                            "return=minimal"
                    )
                    .patch(body)
                    .build();

            SupabaseClient.client.newCall(request).enqueue(
                    new Callback() {

                        @Override
                        public void onFailure(
                                Call call,
                                IOException e
                        ) {
                        }

                        @Override
                        public void onResponse(
                                Call call,
                                Response response
                        ) {

                            response.close();
                        }
                    }
            );

        } catch (Exception e) {
            // Pesan sudah dikirim.
        }
    }

    // =====================================
    // MENANDAI PESAN PELANGGAN SUDAH DIBACA
    // =====================================

    private void markMessagesRead(
            String conversationId
    ) {

        String token =
                SupabaseClient.getAccessToken(this);

        if (token == null) return;

        try {

            JSONObject json = new JSONObject();

            json.put(
                    "read_at",
                    currentTimestamp()
            );

            RequestBody body =
                    RequestBody.create(
                            json.toString(),
                            JSON
                    );

            String url =
                    SupabaseClient.SUPABASE_URL
                            + "/rest/v1/chat_messages"
                            + "?conversation_id=eq." + conversationId
                            + "&sender_role=neq.admin"
                            + "&read_at=is.null";

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader(
                            "apikey",
                            SupabaseClient.SUPABASE_KEY
                    )
                    .addHeader(
                            "Authorization",
                            "Bearer " + token
                    )
                    .addHeader(
                            "Content-Type",
                            "application/json"
                    )
                    .addHeader(
                            "Prefer",
                            "return=minimal"
                    )
                    .patch(body)
                    .build();

            SupabaseClient.client.newCall(request).enqueue(
                    new Callback() {

                        @Override
                        public void onFailure(
                                Call call,
                                IOException e
                        ) {
                        }

                        @Override
                        public void onResponse(
                                Call call,
                                Response response
                        ) {

                            response.close();
                        }
                    }
            );

        } catch (Exception e) {
            // Tidak mengganggu proses membaca pesan.
        }
    }

    // =====================================
    // FORMAT WAKTU
    // =====================================

    private String currentTimestamp() {

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                        Locale.US
                );

        format.setTimeZone(
                TimeZone.getTimeZone("UTC")
        );

        return format.format(new Date());
    }

    private String formatTimestamp(String value) {

        if (value == null || value.isEmpty()) {
            return "";
        }

        String formatted = value.replace("T", " ")
                .replace("Z", "");

        if (formatted.length() > 16) {

            return formatted.substring(0, 16);
        }

        return formatted;
    }

    // =====================================
    // MENGAMBIL NILAI JSON
    // =====================================

    private String getValue(
            JSONObject item,
            String key,
            String fallback
    ) {

        String value = item.optString(
                key,
                fallback
        );

        if (value == null
                || value.trim().isEmpty()
                || value.equalsIgnoreCase("null")) {

            return fallback;
        }

        return value;
    }

    // =====================================
    // DP
    // =====================================

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // =====================================
    // TOMBOL BACK HP
    // =====================================

    @Override
    protected void onDestroy() {

        listRefreshHandler.removeCallbacks(
                listRefreshRunnable
        );

        super.onDestroy();
    }

    @Override
    public void onBackPressed() {

        if (selectedConversationId != null) {

            showConversationList();

        } else {

            super.onBackPressed();
        }
    }
}
