package com.stfashion.admin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;

public class ProductActivity extends AppCompatActivity {

    private final List<JSONObject> products = new ArrayList<>();
    private LinearLayout productList;
    private EditText searchInput;
    private TextView countText;
    private TextView activeCountText;
    private String activeFilter = "all";
    private boolean loading = false;

    private final int ink = Color.rgb(63, 48, 40);
    private final int muted = Color.rgb(147, 132, 119);
    private final int brown = Color.rgb(91, 66, 51);
    private final int page = Color.rgb(247, 244, 239);

    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private EditorState editorState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                this::handleImagePickerResult
        );

        buildScreen();
        loadProducts();
        if (getIntent().getBooleanExtra("open_add_product", false)) {
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed(() -> showEditor(null), 350);
        }
    }

    private void buildScreen() {
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(page);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(18), dp(16), dp(18), dp(18));
        FrameLayout.LayoutParams columnParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        frame.addView(column, columnParams);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
        header.addView(titles, titleParams);
        titles.addView(text("Produk", 22, ink, true));
        titles.addView(text("Katalog ST.FASHION", 11, muted, false));

        TextView refresh = text("↻", 25, brown, true);
        refresh.setGravity(Gravity.CENTER);
        refresh.setBackground(round("#FFFFFF", 13, "#E9E1D8"));
        header.addView(refresh, new LinearLayout.LayoutParams(dp(42), dp(42)));
        refresh.setOnClickListener(v -> loadProducts());
        column.addView(header);

        LinearLayout summaryRow = new LinearLayout(this);
        summaryRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(-1, -2);
        summaryParams.topMargin = dp(16);
        column.addView(summaryRow, summaryParams);

        LinearLayout totalCard = summaryCard("TOTAL PRODUK", "Memuat...", "▣", 0xFFE8EEF5);
        countText = (TextView) totalCard.getTag();
        LinearLayout.LayoutParams totalParams = new LinearLayout.LayoutParams(0, dp(76), 1);
        totalParams.rightMargin = dp(7);
        summaryRow.addView(totalCard, totalParams);

        LinearLayout activeCard = summaryCard("PRODUK AKTIF", "—", "✓", 0xFFE5F1E8);
        activeCountText = (TextView) activeCard.getTag();
        LinearLayout.LayoutParams activeParams = new LinearLayout.LayoutParams(0, dp(76), 1);
        activeParams.leftMargin = dp(7);
        summaryRow.addView(activeCard, activeParams);

        LinearLayout searchBox = new LinearLayout(this);
        searchBox.setOrientation(LinearLayout.HORIZONTAL);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setPadding(dp(13), 0, dp(13), 0);
        searchBox.setBackground(round("#FFFFFF", 14, "#E9E1D8"));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(46));
        searchParams.topMargin = dp(12);
        column.addView(searchBox, searchParams);

        TextView searchIcon = text("⌕", 22, muted, true);
        searchBox.addView(searchIcon);

        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(14);
        searchInput.setTextColor(ink);
        searchInput.setHintTextColor(muted);
        searchInput.setHint("Cari nama, kategori, atau ukuran produk...");
        searchInput.setPadding(dp(8), 0, dp(4), 0);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchBox.addView(searchInput, new LinearLayout.LayoutParams(0, -1, 1));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderProducts(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        HorizontalScrollView filtersScroll = new HorizontalScrollView(this);
        filtersScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setPadding(0, dp(12), 0, dp(10));
        addFilter(filters, "Semua", "all");
        addFilter(filters, "Aktif", "active");
        addFilter(filters, "Disembunyikan", "hidden");
        filtersScroll.addView(filters);
        column.addView(filtersScroll);

        FrameLayout listFrame = new FrameLayout(this);
        LinearLayout.LayoutParams listFrameParams = new LinearLayout.LayoutParams(-1, 0, 1);
        column.addView(listFrame, listFrameParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        listFrame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        productList = new LinearLayout(this);
        productList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(productList, new ScrollView.LayoutParams(-1, -2));

        TextView addButton = text("+ Produk", 14, Color.WHITE, true);
        addButton.setGravity(Gravity.CENTER);
        addButton.setPadding(dp(20), dp(13), dp(20), dp(13));
        addButton.setBackground(round("#705543", 28, "#705543"));
        addButton.setElevation(dp(7));
        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END
        );
        fabParams.setMargins(0, 0, dp(8), dp(8));
        listFrame.addView(addButton, fabParams);
        addButton.setOnClickListener(v -> showEditor(null));

        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, -2);
        navParams.topMargin = dp(8);
        column.addView(AdminUi.bottomNavigation(this, "products"), navParams);

        setContentView(frame);
    }

    private LinearLayout summaryCard(String label, String value, String icon, int tint) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        card.setBackground(round("#FFFFFF", 15, "#EAE5DE"));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(top);
        TextView labelView = text(label, 9, muted, true);
        top.addView(labelView, new LinearLayout.LayoutParams(0, -2, 1));
        TextView iconView = text(icon, 14, ink, true);
        iconView.setGravity(Gravity.CENTER);
        String tintHex = String.format(Locale.US, "#%06X", 0xFFFFFF & tint);
        iconView.setBackground(round(tintHex, 9, tintHex));
        top.addView(iconView, new LinearLayout.LayoutParams(dp(25), dp(25)));

        TextView valueView = text(value, 20, ink, true);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(-1, -2);
        valueParams.topMargin = dp(3);
        card.addView(valueView, valueParams);
        card.setTag(valueView);
        return card;
    }

    private void addFilter(LinearLayout parent, String label, String value) {
        TextView chip = text(label, 11, value.equals(activeFilter) ? Color.WHITE : brown, true);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(15), dp(9), dp(15), dp(9));
        chip.setBackground(round(value.equals(activeFilter) ? "#705543" : "#FFFFFF",
                22, value.equals(activeFilter) ? "#705543" : "#E9E1D8"));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(36));
        params.rightMargin = dp(8);
        parent.addView(chip, params);
        chip.setOnClickListener(v -> {
            activeFilter = value;
            buildScreenPreservingProducts();
        });
    }

    private void buildScreenPreservingProducts() {
        List<JSONObject> current = new ArrayList<>(products);
        String query = searchInput == null ? "" : searchInput.getText().toString();
        buildScreen();
        products.clear();
        products.addAll(current);
        searchInput.setText(query);
        renderProducts();
    }

    private void loadProducts() {
        if (loading) return;
        String token = SupabaseClient.getAccessToken(this);
        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(this, "Sesi Admin tidak ditemukan. Silakan login kembali.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loading = true;
        productList.removeAllViews();
        TextView loadingText = text("Memuat produk dari Supabase...", 13, muted, false);
        loadingText.setGravity(Gravity.CENTER);
        productList.addView(loadingText, new LinearLayout.LayoutParams(-1, dp(100)));

        String url = SupabaseClient.SUPABASE_URL
                + "/rest/v1/products?select=*&order=created_at.desc";

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Accept", "application/json")
                .get()
                .build();

        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    loading = false;
                    showLoadError("Tidak dapat terhubung ke Supabase: " + e.getMessage());
                });
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String body = response.body() != null ? response.body().string() : "";
                response.close();

                if (code < 200 || code >= 300) {
                    runOnUiThread(() -> {
                        loading = false;
                        showLoadError("Supabase menolak permintaan. HTTP " + code + "\n" + body);
                    });
                    return;
                }

                try {
                    JSONArray array = new JSONArray(body);
                    List<JSONObject> result = new ArrayList<>();
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject item = array.optJSONObject(i);
                        if (item != null) result.add(item);
                    }
                    runOnUiThread(() -> {
                        loading = false;
                        products.clear();
                        products.addAll(result);
                        rememberProductOptions(result);
                        countText.setText(String.valueOf(products.size()) + " produk");
                        renderProducts();
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        loading = false;
                        showLoadError("Format data produk tidak dapat dibaca.");
                    });
                }
            }
        });
    }

    private void showLoadError(String message) {
        productList.removeAllViews();
        TextView error = text(message, 13, Color.rgb(160, 55, 45), false);
        error.setGravity(Gravity.CENTER);
        error.setPadding(dp(14), dp(20), dp(14), dp(20));
        productList.addView(error, new LinearLayout.LayoutParams(-1, -2));
        TextView retry = text("Coba Muat Ulang", 13, brown, true);
        retry.setGravity(Gravity.CENTER);
        retry.setPadding(0, dp(12), 0, dp(12));
        productList.addView(retry);
        retry.setOnClickListener(v -> loadProducts());
    }

    private void renderProducts() {
        productList.removeAllViews();
        int activeTotal = 0;
        for (JSONObject item : products) {
            if (item.optBoolean("is_active", true)) activeTotal++;
        }
        if (countText != null) countText.setText(String.valueOf(products.size()));
        if (activeCountText != null) activeCountText.setText(String.valueOf(activeTotal));
        String query = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        int shown = 0;

        for (JSONObject product : products) {
            boolean active = product.optBoolean("is_active", true);
            if ("active".equals(activeFilter) && !active) continue;
            if ("hidden".equals(activeFilter) && active) continue;

            String name = product.optString("name", "Produk tanpa nama");
            String category = product.optString("category", "");
            String description = product.optString("description", "");
            String sizes = joinArray(product.optJSONArray("sizes"));
            String haystack = (name + " " + category + " " + description + " " + sizes).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !haystack.contains(query)) continue;

            productList.addView(createProductCard(product));
            shown++;
        }

        if (shown == 0) {
            TextView empty = text("Tidak ada produk yang cocok.", 13, muted, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(30), dp(12), dp(30));
            productList.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private View createProductCard(JSONObject product) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(10), dp(10), dp(9), dp(10));
        card.setBackground(round("#FFFFFF", 16, "#ECE7E1"));
        card.setElevation(dp(2));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(9);
        card.setLayoutParams(cardParams);

        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(round("#F1ECE6", 12, "#F1ECE6"));
        image.setImageResource(android.R.drawable.ic_menu_gallery);
        card.addView(image, new LinearLayout.LayoutParams(dp(66), dp(66)));
        String imageUrl = firstImage(product.optJSONArray("images"));
        if (!imageUrl.isEmpty()) loadImage(image, imageUrl);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(11), 0, dp(5), 0);
        card.addView(info, new LinearLayout.LayoutParams(0, -2, 1));

        TextView name = text(product.optString("name", "Produk"), 12, ink, true);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        info.addView(name);

        TextView price = text(rupiah(product.optDouble("price", 0)), 13, ink, true);
        LinearLayout.LayoutParams priceParams = new LinearLayout.LayoutParams(-1, -2);
        priceParams.topMargin = dp(3);
        info.addView(price, priceParams);

        String sizes = joinArray(product.optJSONArray("sizes"));
        String category = product.optString("category", "Tanpa kategori");
        TextView meta = text(category + (sizes.isEmpty() ? "" : "  ·  " + sizes), 9, Color.rgb(53, 116, 77), true);
        meta.setMaxLines(1);
        meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        meta.setPadding(dp(7), dp(4), dp(7), dp(4));
        meta.setBackground(round("#E8F3EA", 10, "#E8F3EA"));
        LinearLayout.LayoutParams metaParams = new LinearLayout.LayoutParams(-1, -2);
        metaParams.topMargin = dp(5);
        info.addView(meta, metaParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setGravity(Gravity.CENTER);
        card.addView(actions, new LinearLayout.LayoutParams(dp(35), -2));

        TextView edit = text("✎", 17, brown, true);
        edit.setGravity(Gravity.CENTER);
        edit.setBackground(round("#F6F3EF", 11, "#E8E1D9"));
        actions.addView(edit, new LinearLayout.LayoutParams(dp(32), dp(32)));
        edit.setOnClickListener(v -> showEditor(product));

        TextView more = text("⋮", 19, muted, true);
        more.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams moreParams = new LinearLayout.LayoutParams(dp(32), dp(28));
        moreParams.topMargin = dp(4);
        actions.addView(more, moreParams);
        more.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(product.optString("name", "Produk"))
                .setItems(new String[]{"Edit produk", "Hapus produk"}, (dialog, which) -> {
                    if (which == 0) showEditor(product);
                    else confirmDelete(product);
                })
                .setNegativeButton("Batal", null)
                .show());

        card.setOnClickListener(v -> showEditor(product));
        return card;
    }

    private void showEditor(JSONObject existing) {
        editorState = new EditorState();
        editorState.editingProduct = existing;
        editorState.existingImageUrls = new ArrayList<>();
        editorState.newImageUris = new ArrayList<>();

        if (existing != null) {
            JSONArray oldImages = existing.optJSONArray("images");
            if (oldImages != null) {
                for (int i = 0; i < oldImages.length(); i++) {
                    String url = oldImages.optString(i, "").trim();
                    if (!url.isEmpty()) editorState.existingImageUrls.add(url);
                }
            }
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(8), dp(16), dp(8));

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(16), dp(16), dp(16), dp(16));
        hero.setBackground(round("#F6EFE7", 20, "#E8DED2"));
        root.addView(hero, new LinearLayout.LayoutParams(-1, -2));

        hero.addView(text(existing == null ? "Tambah Produk Baru" : "Edit Produk", 19, ink, true));
        TextView sub = text(
                "Form dibuat lebih rapi. Foto produk sekarang dipilih langsung dari galeri HP.",
                12,
                muted,
                false
        );
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
        subParams.topMargin = dp(6);
        hero.addView(sub, subParams);

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, -2);
        scrollParams.topMargin = dp(14);
        root.addView(scroll, scrollParams);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(form, new ScrollView.LayoutParams(-1, -2));

        addSectionTitle(form, "Informasi Utama", "Data dasar produk yang tampil di katalog.");
        editorState.nameInput = createInput("Nama produk", existing == null ? "" : existing.optString("name", ""), InputType.TYPE_CLASS_TEXT, 1);
        editorState.priceInput = createInput("Harga (angka)", existing == null ? "" : normalizeNumber(existing.optDouble("price", 0)), InputType.TYPE_CLASS_NUMBER, 1);
        String existingCategory = existing == null ? "" : existing.optString("category", "").trim();
        editorState.selectedCategory = existingCategory.isEmpty()
                ? "" : ProductOptionStore.addCategory(this, existingCategory);
        editorState.selectedSizes = new ArrayList<>();
        if (existing != null) {
            JSONArray currentSizes = existing.optJSONArray("sizes");
            if (currentSizes != null) {
                for (int i = 0; i < currentSizes.length(); i++) {
                    String size = currentSizes.optString(i, "").trim();
                    if (!size.isEmpty()) {
                        String savedSize = ProductOptionStore.addSize(this, size);
                        if (!editorState.selectedSizes.contains(savedSize)) {
                            editorState.selectedSizes.add(savedSize);
                        }
                    }
                }
            }
        }

        addFieldCard(form, editorState.nameInput);
        addFieldCard(form, editorState.priceInput);
        addOptionPicker(form, "Kategori", "Pilih satu kategori. Kategori baru akan tersimpan untuk pemakaian berikutnya.", true);
        editorState.descriptionInput = createInput("Deskripsi", existing == null ? "" : existing.optString("description", ""), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, 4);
        addFieldCard(form, editorState.descriptionInput);
        addOptionPicker(form, "Ukuran", "Pilih satu atau beberapa ukuran yang tersedia untuk produk ini.", false);

        addSectionTitle(form, "Foto Produk", "Pilih satu atau beberapa foto langsung dari galeri HP.");

        TextView galleryButton = text("+ Pilih Foto dari Galeri", 13, Color.WHITE, true);
        galleryButton.setGravity(Gravity.CENTER);
        galleryButton.setPadding(dp(16), dp(12), dp(16), dp(12));
        galleryButton.setBackground(round("#705543", 16, "#705543"));
        LinearLayout.LayoutParams galleryParams = new LinearLayout.LayoutParams(-1, -2);
        form.addView(galleryButton, galleryParams);
        galleryButton.setOnClickListener(v -> openGalleryPicker());

        editorState.imagesHint = text("Belum ada foto dipilih.", 11, muted, false);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(8);
        form.addView(editorState.imagesHint, hintParams);

        HorizontalScrollView imageScroller = new HorizontalScrollView(this);
        imageScroller.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams imageScrollParams = new LinearLayout.LayoutParams(-1, -2);
        imageScrollParams.topMargin = dp(8);
        form.addView(imageScroller, imageScrollParams);

        editorState.imagePreviewRow = new LinearLayout(this);
        editorState.imagePreviewRow.setOrientation(LinearLayout.HORIZONTAL);
        imageScroller.addView(editorState.imagePreviewRow, new HorizontalScrollView.LayoutParams(-2, -2));

        addSectionTitle(form, "Tautan Tambahan", "Opsional untuk tautan marketplace dan media sosial.");
        editorState.whatsappInput = createInput("Link WhatsApp", existing == null ? "" : existing.optString("whatsapp_url", ""), InputType.TYPE_CLASS_TEXT, 1);
        editorState.instagramInput = createInput("Link Instagram", existing == null ? "" : existing.optString("instagram_url", ""), InputType.TYPE_CLASS_TEXT, 1);
        editorState.tiktokInput = createInput("Link TikTok", existing == null ? "" : existing.optString("tiktok_url", ""), InputType.TYPE_CLASS_TEXT, 1);
        editorState.tokopediaInput = createInput("Link Tokopedia", existing == null ? "" : existing.optString("tokopedia_url", ""), InputType.TYPE_CLASS_TEXT, 1);
        addFieldCard(form, editorState.whatsappInput);
        addFieldCard(form, editorState.instagramInput);
        addFieldCard(form, editorState.tiktokInput);
        addFieldCard(form, editorState.tokopediaInput);

        editorState.activeSwitch = new Switch(this);
        editorState.activeSwitch.setText("Tampilkan produk di website");
        editorState.activeSwitch.setTextColor(ink);
        editorState.activeSwitch.setTextSize(13);
        editorState.activeSwitch.setChecked(existing == null || existing.optBoolean("is_active", true));
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(-1, -2);
        switchParams.topMargin = dp(14);
        form.addView(editorState.activeSwitch, switchParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(root)
                .setNegativeButton("Batal", null)
                .setPositiveButton(existing == null ? "Simpan Produk" : "Simpan Perubahan", null)
                .create();

        dialog.setOnShowListener(ignored -> {
            editorState.dialog = dialog;
            editorState.saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (editorState.saveButton != null) {
                editorState.saveButton.setOnClickListener(v -> validateAndSaveEditor());
            }
            refreshSelectedImagesUI();
        });

        dialog.setOnDismissListener(d -> editorState = null);
        dialog.show();
    }

    private void rememberProductOptions(List<JSONObject> items) {
        for (JSONObject item : items) {
            String category = item.optString("category", "").trim();
            if (!category.isEmpty()) ProductOptionStore.ensureCategory(this, category);
            JSONArray sizes = item.optJSONArray("sizes");
            if (sizes != null) {
                for (int i = 0; i < sizes.length(); i++) {
                    String size = sizes.optString(i, "").trim();
                    if (!size.isEmpty()) ProductOptionStore.ensureSize(this, size);
                }
            }
        }
    }

    private void addOptionPicker(LinearLayout parent, String title, String subtitle, boolean singleChoice) {
        addSectionTitle(parent, title, subtitle);

        LinearLayout selectorRow = new LinearLayout(this);
        selectorRow.setOrientation(LinearLayout.HORIZONTAL);
        selectorRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams selectorParams = new LinearLayout.LayoutParams(-1, -2);
        selectorParams.topMargin = dp(9);
        parent.addView(selectorRow, selectorParams);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        selectorRow.addView(scroll, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, dp(2), dp(4), dp(2));
        scroll.addView(chips, new HorizontalScrollView.LayoutParams(-2, -2));

        TextView addButton = text(singleChoice ? "+ Kategori" : "+ Ukuran", 11, brown, true);
        addButton.setGravity(Gravity.CENTER);
        addButton.setPadding(dp(11), dp(9), dp(11), dp(9));
        addButton.setBackground(round("#F1E8DF", 18, "#E6D9CC"));
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(-2, dp(36));
        addParams.leftMargin = dp(5);
        selectorRow.addView(addButton, addParams);

        if (singleChoice) {
            editorState.categoryChipRow = chips;
            addButton.setOnClickListener(v -> promptNewOption(true));
            renderCategoryChips();
        } else {
            editorState.sizeChipRow = chips;
            addButton.setOnClickListener(v -> promptNewOption(false));
            renderSizeChips();
        }
    }

    private void renderCategoryChips() {
        if (editorState == null || editorState.categoryChipRow == null) return;
        editorState.categoryChipRow.removeAllViews();
        List<String> categories = ProductOptionStore.getCategories(this);
        for (String category : categories) {
            boolean selected = category.equalsIgnoreCase(editorState.selectedCategory);
            TextView chip = optionChip(category, selected);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(36));
            params.rightMargin = dp(7);
            editorState.categoryChipRow.addView(chip, params);
            chip.setOnClickListener(v -> {
                editorState.selectedCategory = category;
                renderCategoryChips();
            });
        }
        if (editorState.selectedCategory == null || editorState.selectedCategory.isEmpty()) {
            // Tampilkan petunjuk pemilihan sebagai chip nonaktif di depan daftar.
            TextView hint = optionChip("Pilih kategori", false);
            hint.setTextColor(muted);
            editorState.categoryChipRow.addView(hint, 0);
        }
    }

    private void renderSizeChips() {
        if (editorState == null || editorState.sizeChipRow == null) return;
        editorState.sizeChipRow.removeAllViews();
        for (String size : ProductOptionStore.getSizes(this)) {
            boolean selected = editorState.selectedSizes.contains(size);
            TextView chip = optionChip(size, selected);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(36));
            params.rightMargin = dp(7);
            editorState.sizeChipRow.addView(chip, params);
            chip.setOnClickListener(v -> {
                if (editorState.selectedSizes.contains(size)) {
                    editorState.selectedSizes.remove(size);
                } else {
                    editorState.selectedSizes.add(size);
                }
                renderSizeChips();
            });
        }
        if (editorState.selectedSizes.isEmpty()) {
            TextView hint = optionChip("Belum dipilih", false);
            hint.setTextColor(muted);
            editorState.sizeChipRow.addView(hint, 0);
        }
    }

    private TextView optionChip(String label, boolean selected) {
        TextView chip = text(label, 11, selected ? Color.WHITE : brown, true);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(13), dp(8), dp(13), dp(8));
        chip.setBackground(round(selected ? "#705543" : "#FFFFFF", 18,
                selected ? "#705543" : "#E9E1D8"));
        return chip;
    }

    private void promptNewOption(boolean category) {
        EditText input = createInput(category ? "Contoh: Outerwear" : "Contoh: 3XL atau 28", "",
                InputType.TYPE_CLASS_TEXT, 1);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(dp(20), dp(8), dp(20), 0);
        wrap.addView(input, new LinearLayout.LayoutParams(-1, -2));

        new AlertDialog.Builder(this)
                .setTitle(category ? "Tambah Kategori" : "Tambah Ukuran")
                .setMessage(category
                        ? "Kategori akan disimpan di HP dan bisa dipilih untuk produk berikutnya."
                        : "Ukuran akan disimpan di HP dan bisa dipilih untuk produk berikutnya.")
                .setView(wrap)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (value.isEmpty()) {
                        Toast.makeText(this, category ? "Nama kategori belum diisi." : "Nama ukuran belum diisi.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (category) {
                        editorState.selectedCategory = ProductOptionStore.addCategory(this, value);
                        renderCategoryChips();
                    } else {
                        String saved = ProductOptionStore.addSize(this, value);
                        if (!editorState.selectedSizes.contains(saved)) editorState.selectedSizes.add(saved);
                        renderSizeChips();
                    }
                    Toast.makeText(this, category ? "Kategori tersimpan." : "Ukuran tersimpan.", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void addSectionTitle(LinearLayout parent, String title, String subtitle) {
        TextView titleView = text(title, 14, ink, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(14);
        parent.addView(titleView, titleParams);

        TextView subView = text(subtitle, 11, muted, false);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
        subParams.topMargin = dp(4);
        parent.addView(subView, subParams);
    }

    private EditText createInput(String hint, String value, int inputType, int minLines) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setText(value);
        edit.setTextColor(ink);
        edit.setHintTextColor(muted);
        edit.setTextSize(13);
        edit.setInputType(inputType);
        edit.setMinLines(minLines);
        edit.setPadding(dp(12), dp(12), dp(12), dp(12));
        edit.setBackground(round("#FFFFFF", 14, "#E9E1D8"));
        return edit;
    }

    private void addFieldCard(LinearLayout parent, EditText field) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(9);
        parent.addView(field, params);
    }

    private void openGalleryPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        imagePickerLauncher.launch(intent);
    }

    private void handleImagePickerResult(ActivityResult result) {
        if (result == null || result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
            return;
        }
        if (editorState == null) return;

        Intent data = result.getData();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                Uri uri = data.getClipData().getItemAt(i).getUri();
                if (uri != null) editorState.newImageUris.add(uri);
            }
        } else if (data.getData() != null) {
            editorState.newImageUris.add(data.getData());
        }
        refreshSelectedImagesUI();
    }

    private void refreshSelectedImagesUI() {
        if (editorState == null || editorState.imagePreviewRow == null) return;
        editorState.imagePreviewRow.removeAllViews();

        int total = editorState.existingImageUrls.size() + editorState.newImageUris.size();
        if (editorState.imagesHint != null) {
            editorState.imagesHint.setText(total == 0
                    ? "Belum ada foto dipilih."
                    : total + " foto siap digunakan.");
        }

        for (int i = 0; i < editorState.existingImageUrls.size(); i++) {
            String url = editorState.existingImageUrls.get(i);
            editorState.imagePreviewRow.addView(createImagePreviewCard(url, null, i, true));
        }
        for (int i = 0; i < editorState.newImageUris.size(); i++) {
            Uri uri = editorState.newImageUris.get(i);
            editorState.imagePreviewRow.addView(createImagePreviewCard(null, uri, i, false));
        }
    }

    private View createImagePreviewCard(String imageUrl, Uri imageUri, int index, boolean existing) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(6), dp(6), dp(6), dp(6));
        card.setBackground(round("#FFFFFF", 16, "#E9E1D8"));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(108), -2);
        params.rightMargin = dp(8);
        card.setLayoutParams(params);

        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setImageResource(android.R.drawable.ic_menu_gallery);
        preview.setBackground(round("#F4EFE9", 12, "#F4EFE9"));
        card.addView(preview, new LinearLayout.LayoutParams(-1, dp(92)));
        if (existing) {
            loadImage(preview, imageUrl);
        } else {
            preview.setImageURI(imageUri);
        }

        TextView label = text(existing ? "Tersimpan" : "Baru dipilih", 10, muted, true);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, -2);
        labelParams.topMargin = dp(6);
        card.addView(label, labelParams);

        TextView remove = text("Hapus", 11, Color.rgb(167, 55, 48), true);
        remove.setGravity(Gravity.CENTER);
        remove.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(-1, -2);
        removeParams.topMargin = dp(5);
        card.addView(remove, removeParams);
        remove.setOnClickListener(v -> {
            if (editorState == null) return;
            if (existing) {
                if (index >= 0 && index < editorState.existingImageUrls.size()) {
                    editorState.existingImageUrls.remove(index);
                }
            } else {
                if (index >= 0 && index < editorState.newImageUris.size()) {
                    editorState.newImageUris.remove(index);
                }
            }
            refreshSelectedImagesUI();
        });
        return card;
    }

    private void validateAndSaveEditor() {
        if (editorState == null || editorState.saveButton == null) return;

        String productName = editorState.nameInput.getText().toString().trim();
        String priceValue = editorState.priceInput.getText().toString().trim();

        if (productName.isEmpty()) {
            editorState.nameInput.setError("Nama produk wajib diisi");
            return;
        }
        if (priceValue.isEmpty()) {
            editorState.priceInput.setError("Harga wajib diisi");
            return;
        }
        double price;
        try {
            price = Double.parseDouble(priceValue);
        } catch (NumberFormatException e) {
            editorState.priceInput.setError("Harga harus berupa angka");
            return;
        }

        editorState.saveButton.setEnabled(false);
        editorState.saveButton.setText("Menyimpan...");

        uploadSelectedImages(new UploadCallback() {
            @Override
            public void onSuccess(List<String> uploadedUrls) {
                JSONObject payload = new JSONObject();
                try {
                    payload.put("name", productName);
                    payload.put("price", price);
                    payload.put("category", nullableString(editorState.selectedCategory));
                    payload.put("description", editorState.descriptionInput.getText().toString().trim());
                    JSONArray selectedSizes = new JSONArray();
                    for (String size : editorState.selectedSizes) selectedSizes.put(size);
                    payload.put("sizes", selectedSizes);

                    JSONArray images = new JSONArray();
                    for (String url : editorState.existingImageUrls) images.put(url);
                    for (String url : uploadedUrls) images.put(url);
                    payload.put("images", images);

                    payload.put("whatsapp_url", nullableString(editorState.whatsappInput.getText().toString()));
                    payload.put("instagram_url", nullableString(editorState.instagramInput.getText().toString()));
                    payload.put("tiktok_url", nullableString(editorState.tiktokInput.getText().toString()));
                    payload.put("tokopedia_url", nullableString(editorState.tokopediaInput.getText().toString()));
                    payload.put("is_active", editorState.activeSwitch.isChecked());
                    payload.put("updated_at", nowIsoUtc());
                } catch (Exception e) {
                    restoreSaveButton();
                    Toast.makeText(ProductActivity.this, "Data produk tidak valid.", Toast.LENGTH_SHORT).show();
                    return;
                }
                saveProduct(editorState.editingProduct, payload);
            }

            @Override
            public void onError(String message) {
                restoreSaveButton();
                Toast.makeText(ProductActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void restoreSaveButton() {
        if (editorState != null && editorState.saveButton != null) {
            editorState.saveButton.setEnabled(true);
            editorState.saveButton.setText(editorState.editingProduct == null ? "Simpan Produk" : "Simpan Perubahan");
        }
    }

    private void uploadSelectedImages(UploadCallback callback) {
        if (editorState == null) {
            callback.onError("Form tidak tersedia.");
            return;
        }
        if (editorState.newImageUris.isEmpty()) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        uploadImageRecursive(0, new ArrayList<>(), callback);
    }

    private void uploadImageRecursive(int index, List<String> uploadedUrls, UploadCallback callback) {
        if (editorState == null) {
            callback.onError("Form sudah ditutup.");
            return;
        }
        if (index >= editorState.newImageUris.size()) {
            callback.onSuccess(uploadedUrls);
            return;
        }

        Uri uri = editorState.newImageUris.get(index);
        uploadSingleImage(uri, new SingleUploadCallback() {
            @Override
            public void onSuccess(String publicUrl) {
                uploadedUrls.add(publicUrl);
                runOnUiThread(() -> {
                    if (editorState != null && editorState.saveButton != null) {
                        int total = editorState.newImageUris.size();
                        editorState.saveButton.setText("Upload foto " + (index + 1) + "/" + total + "...");
                    }
                });
                uploadImageRecursive(index + 1, uploadedUrls, callback);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    private void uploadSingleImage(Uri uri, SingleUploadCallback callback) {
        String token = SupabaseClient.getAccessToken(this);
        if (token == null || token.isEmpty()) {
            callback.onError("Sesi Admin berakhir. Silakan login kembali.");
            return;
        }

        byte[] bytes;
        try {
            bytes = readBytes(uri);
        } catch (Exception e) {
            callback.onError("Gagal membaca foto dari galeri.");
            return;
        }

        String mime = getContentResolver().getType(uri);
        if (mime == null || mime.trim().isEmpty()) mime = "image/jpeg";
        String ext = extensionFromMime(mime);
        String fileName = "admin-products/" + System.currentTimeMillis() + "_" + new Random().nextInt(100000) + "." + ext;
        String encodedPath = Uri.encode(fileName, "/");

        RequestBody body = RequestBody.create(bytes, MediaType.get(mime));
        String url = SupabaseClient.SUPABASE_URL + "/storage/v1/object/product-images/" + encodedPath;

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("x-upsert", "true")
                .post(body)
                .build();

        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> callback.onError("Upload foto gagal: " + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String resp = response.body() != null ? response.body().string() : "";
                response.close();
                if (code >= 200 && code < 300) {
                    String publicUrl = SupabaseClient.SUPABASE_URL
                            + "/storage/v1/object/public/product-images/" + fileName;
                    runOnUiThread(() -> callback.onSuccess(publicUrl));
                } else {
                    runOnUiThread(() -> callback.onError("Supabase Storage menolak upload. HTTP " + code + ": " + resp));
                }
            }
        });
    }

    private byte[] readBytes(Uri uri) throws IOException {
        InputStream inputStream = getContentResolver().openInputStream(uri);
        if (inputStream == null) throw new IOException("InputStream null");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[8192];
        int nRead;
        try {
            while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
        } finally {
            inputStream.close();
        }
        return buffer.toByteArray();
    }

    private void saveProduct(JSONObject existing, JSONObject payload) {
        String token = SupabaseClient.getAccessToken(this);
        if (token == null || token.isEmpty()) {
            restoreSaveButton();
            Toast.makeText(this, "Sesi Admin berakhir. Login kembali.", Toast.LENGTH_LONG).show();
            return;
        }

        boolean editing = existing != null;
        String url = SupabaseClient.SUPABASE_URL + "/rest/v1/products";
        if (editing) {
            url += "?id=eq." + Uri.encode(existing.optString("id", ""));
        }

        MediaType jsonType = MediaType.get("application/json; charset=utf-8");
        RequestBody body = RequestBody.create(payload.toString(), jsonType);
        Request.Builder builder = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=representation");

        Request request = editing ? builder.patch(body).build() : builder.post(body).build();
        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    restoreSaveButton();
                    Toast.makeText(ProductActivity.this, "Gagal menyimpan: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String result = response.body() != null ? response.body().string() : "";
                response.close();
                runOnUiThread(() -> {
                    if (code >= 200 && code < 300) {
                        if (editorState != null && editorState.dialog != null) {
                            editorState.dialog.dismiss();
                        }
                        Toast.makeText(ProductActivity.this,
                                editing ? "Produk berhasil diperbarui." : "Produk berhasil ditambahkan.",
                                Toast.LENGTH_SHORT).show();
                        loadProducts();
                    } else {
                        restoreSaveButton();
                        Toast.makeText(ProductActivity.this,
                                "Supabase HTTP " + code + ": " + result,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void confirmDelete(JSONObject product) {
        String id = product.optString("id", "");
        new AlertDialog.Builder(this)
                .setTitle("Hapus produk?")
                .setMessage("Produk \"" + product.optString("name", "") + "\" akan dihapus dari katalog. Tindakan ini tidak dapat dibatalkan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (dialog, which) -> deleteProduct(id))
                .show();
    }

    private void deleteProduct(String id) {
        String token = SupabaseClient.getAccessToken(this);
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Sesi Admin berakhir. Login kembali.", Toast.LENGTH_LONG).show();
            return;
        }
        String url = SupabaseClient.SUPABASE_URL + "/rest/v1/products?id=eq." + Uri.encode(id);
        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SupabaseClient.SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Prefer", "return=minimal")
                .delete()
                .build();
        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(ProductActivity.this,
                        "Gagal menghapus: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String body = response.body() != null ? response.body().string() : "";
                response.close();
                runOnUiThread(() -> {
                    if (code >= 200 && code < 300) {
                        Toast.makeText(ProductActivity.this, "Produk berhasil dihapus.", Toast.LENGTH_SHORT).show();
                        loadProducts();
                    } else {
                        Toast.makeText(ProductActivity.this, "Gagal menghapus. HTTP " + code + ": " + body, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void loadImage(ImageView target, String url) {
        target.setTag(url);
        Request request;
        try {
            request = new Request.Builder().url(url).get().build();
        } catch (Exception e) {
            return;
        }
        SupabaseClient.client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {}
            @Override public void onResponse(Call call, Response response) throws IOException {
                Bitmap bitmap = null;
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        bitmap = BitmapFactory.decodeStream(response.body().byteStream());
                    }
                } finally {
                    response.close();
                }
                final Bitmap result = bitmap;
                runOnUiThread(() -> {
                    if (result != null && url.equals(target.getTag())) target.setImageBitmap(result);
                });
            }
        });
    }

    private TextView actionButton(String label, String background, int color) {
        TextView button = text(label, 11, color, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(15), 0, dp(15), 0);
        button.setBackground(round(background, 18, background));
        button.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(36)));
        return button;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private GradientDrawable round(String fill, int radiusDp, String stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.parseColor(fill));
        drawable.setCornerRadius(dp(radiusDp));
        if (stroke != null) drawable.setStroke(dp(1), Color.parseColor(stroke));
        return drawable;
    }

    private String firstImage(JSONArray images) {
        if (images == null || images.length() == 0) return "";
        String value = images.optString(0, "");
        return "null".equals(value) ? "" : value;
    }

    private String joinArray(JSONArray array) {
        if (array == null) return "";
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < array.length(); i++) {
            String part = array.optString(i, "").trim();
            if (part.isEmpty()) continue;
            if (result.length() > 0) result.append(", ");
            result.append(part);
        }
        return result.toString();
    }

    private JSONArray parseCommaArray(String input) {
        JSONArray array = new JSONArray();
        if (input == null) return array;
        String[] parts = input.split(",");
        for (String part : parts) {
            String value = part.trim();
            if (!value.isEmpty()) array.put(value);
        }
        return array;
    }

    private Object nullableString(String value) {
        String clean = value == null ? "" : value.trim();
        return clean.isEmpty() ? JSONObject.NULL : clean;
    }

    private String normalizeNumber(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    private String rupiah(double value) {
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        format.setMaximumFractionDigits(0);
        return format.format(value);
    }

    private String extensionFromMime(String mime) {
        if (mime == null) return "jpg";
        if (mime.contains("png")) return "png";
        if (mime.contains("webp")) return "webp";
        return "jpg";
    }

    private String nowIsoUtc() {
        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.US
        );
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private interface SingleUploadCallback {
        void onSuccess(String publicUrl);
        void onError(String message);
    }

    private interface UploadCallback {
        void onSuccess(List<String> uploadedUrls);
        void onError(String message);
    }

    private static class EditorState {
        JSONObject editingProduct;
        List<String> existingImageUrls;
        List<Uri> newImageUris;
        AlertDialog dialog;
        TextView saveButton;
        TextView imagesHint;
        LinearLayout imagePreviewRow;
        EditText nameInput;
        EditText priceInput;
        String selectedCategory = "";
        List<String> selectedSizes;
        LinearLayout categoryChipRow;
        LinearLayout sizeChipRow;
        EditText descriptionInput;
        EditText whatsappInput;
        EditText instagramInput;
        EditText tiktokInput;
        EditText tokopediaInput;
        Switch activeSwitch;
    }
}
