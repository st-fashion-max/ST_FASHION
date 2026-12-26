ST.FASHION ADMIN — UI REFERENCE PATCH

Isi patch:
1. MainActivity.java  — dashboard mengikuti referensi (Beranda)
2. ChatActivity.java  — tampilan Pesan, pencarian, filter kanal, avatar/platform badge,
   indikator belum dibaca, bubble chat dan Quick Reply.
3. ProductActivity.java — tampilan Produk, ringkasan Total Produk/Produk Aktif,
   kartu produk, edit/hapus, FAB + Produk, upload foto galeri, kategori dan ukuran.
4. AdminUi.java — komponen bottom navigation bersama.

CARA PASANG
1. Backup file MainActivity.java, ChatActivity.java, ProductActivity.java yang sekarang.
2. Salin ke app/src/main/java/com/stfashion/admin/ keempat file dari ZIP ini.
3. Jangan mengganti SupabaseClient.java, QuickReplyStore.java, ProductOptionStore.java,
   OrdersActivity.java, NotificationInboxStore.java, NotificationActionRegistry.java,
   OmnichannelNotificationListenerService.java, atau MyFirebaseMessagingService.java.
4. Tidak perlu mengubah AndroidManifest.xml untuk patch ini.
5. Build > Make Project, lalu Run ke HP.

YANG DIPERTAHANKAN
- Koneksi login dan Supabase.
- Pengambilan dan pengiriman chat website.
- Perhitungan badge pesan belum dibaca per percakapan.
- Quick Reply lokal.
- Upload foto produk dari galeri ke Supabase Storage.
- Master kategori dan ukuran lokal.
- CRUD produk yang sudah ada.
- Firebase token registration dan permission notifikasi.
- Halaman Pesanan terpisah melalui OrdersActivity.
- Logout Admin.

CATATAN DATA
- Ringkasan Pesanan per sumber membaca notifikasi lokal yang ditangkap di HP dan
  diklasifikasikan sebagai notifikasi pesanan. Angka tidak dibuat-buat.
- Omzet tidak ditampilkan karena belum ada sumber data omzet terverifikasi pada
  MainActivity saat ini.
- Menu filter marketplace di halaman Pesan memakai metadata kanal pada record
  chat_conversations. Record yang tidak memiliki metadata kanal dianggap Web.
- Fitur stok tidak ditambahkan; sebelumnya diputuskan untuk tidak menggunakan
  pengelolaan stok. Kartu produk menampilkan kategori dan ukuran sebagai gantinya.
