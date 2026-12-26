package com.stfashion.admin;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import org.json.JSONObject;

public class OmnichannelNotificationListenerService
        extends NotificationListenerService {

    private static final String TAG = "STFASHION_OMNI";

    private static final String PACKAGE_TOKOPEDIA =
            "com.tokopedia.sellerapp";

    private static final String PACKAGE_TIKTOK =
            "com.bytedance.tiktok.seller";

    private static final String PACKAGE_INSTAGRAM =
            "com.instagram.android";

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();

        Log.i(TAG, "Notification Listener terhubung.");

        // Muat notifikasi yang masih aktif agar action balas yang tersedia
        // dapat didaftarkan kembali setelah service tersambung.
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active != null) {
                for (StatusBarNotification sbn : active) {
                    captureNotification(sbn);
                }
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Tidak dapat membaca notifikasi aktif.", e);
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        captureNotification(sbn);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null) {
            // Hanya hapus action sementara dari memori.
            // Riwayat notifikasi lokal tetap dipertahankan.
            NotificationActionRegistry.remove(sbn.getKey());
        }
    }

    private void captureNotification(StatusBarNotification sbn) {
        if (sbn == null) return;

        String packageName = sbn.getPackageName();
        String sourceName = getSourceName(packageName);

        // Hanya tiga aplikasi yang diminta yang diproses.
        if (sourceName == null) return;

        Notification notification = sbn.getNotification();
        if (notification == null) return;

        Bundle extras = notification.extras;
        if (extras == null) extras = Bundle.EMPTY;

        String title = getText(extras, Notification.EXTRA_TITLE);
        if (title.isEmpty()) {
            title = getText(extras, Notification.EXTRA_TITLE_BIG);
        }

        String body = getText(extras, Notification.EXTRA_BIG_TEXT);
        if (body.isEmpty()) {
            body = getText(extras, Notification.EXTRA_TEXT);
        }

        if (body.isEmpty()) {
            CharSequence[] lines =
                    extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);

            if (lines != null && lines.length > 0) {
                StringBuilder builder = new StringBuilder();
                for (CharSequence line : lines) {
                    if (line == null) continue;
                    if (builder.length() > 0) builder.append('\n');
                    builder.append(line);
                }
                body = builder.toString();
            }
        }

        if (title.trim().isEmpty() && body.trim().isEmpty()) {
            Log.i(TAG, sourceName + ": notifikasi diterima, tetapi preview teks tidak tersedia.");
            return;
        }

        Notification.Action replyAction = findInlineReplyAction(notification);
        PendingIntent contentIntent = notification.contentIntent;

        // Simpan Notification.Action, RemoteInput, dan PendingIntent
        // hanya di memori. Jangan menyimpan objek ini ke SharedPreferences.
        NotificationActionRegistry.put(
                sbn.getKey(),
                contentIntent,
                replyAction
        );

        boolean hasInlineReply =
                NotificationActionRegistry.hasInlineReply(sbn.getKey());

        String replyTitle =
                NotificationActionRegistry.getReplyTitle(sbn.getKey());

        try {
            JSONObject record = new JSONObject();
            record.put("notificationKey", safe(sbn.getKey()));
            record.put("packageName", safe(packageName));
            record.put("sourceName", safe(sourceName));
            record.put("title", safe(title));
            record.put("body", safe(body));
            record.put("postedAt", sbn.getPostTime());
            record.put("notificationId", sbn.getId());
            record.put("hasInlineReply", hasInlineReply);
            record.put("replyActionTitle", safe(replyTitle));

            // Hanya metadata dan teks notifikasi disimpan secara lokal.
            // Tidak ada pengiriman isi notifikasi ke Supabase/Firebase.
            NotificationInboxStore.upsert(this, record);

            // Jangan menulis isi pesan pelanggan ke Logcat.
            Log.i(
                    TAG,
                    "Notifikasi " + sourceName
                            + " tersimpan. inlineReply=" + hasInlineReply
            );

        } catch (Exception e) {
            Log.e(TAG, "Gagal menyimpan metadata notifikasi.", e);
        }
    }

    private Notification.Action findInlineReplyAction(
            Notification notification
    ) {
        Notification.Action[] actions = notification.actions;

        if (actions == null || actions.length == 0) {
            return null;
        }

        for (Notification.Action action : actions) {
            if (action == null) continue;

            RemoteInput[] remoteInputs = action.getRemoteInputs();
            PendingIntent pendingIntent = action.actionIntent;

            if (remoteInputs != null
                    && remoteInputs.length > 0
                    && pendingIntent != null) {
                return action;
            }
        }

        return null;
    }

    private String getSourceName(String packageName) {
        if (PACKAGE_TOKOPEDIA.equals(packageName)) {
            return "Tokopedia";
        }

        if (PACKAGE_TIKTOK.equals(packageName)) {
            return "TikTok";
        }

        if (PACKAGE_INSTAGRAM.equals(packageName)) {
            return "Instagram";
        }

        return null;
    }

    private String getText(Bundle extras, String key) {
        CharSequence value = extras.getCharSequence(key);
        return value == null ? "" : value.toString().trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
