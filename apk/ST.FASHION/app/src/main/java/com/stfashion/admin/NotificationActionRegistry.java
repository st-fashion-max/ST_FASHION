package com.stfashion.admin;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Menyimpan action notifikasi yang masih aktif hanya di memori proses.
 * PendingIntent dan RemoteInput tidak ditulis ke SharedPreferences.
 */
public final class NotificationActionRegistry {

    private static final ConcurrentHashMap<String, CapturedActions> ACTIONS =
            new ConcurrentHashMap<>();

    private NotificationActionRegistry() {
    }

    public static void put(
            String notificationKey,
            PendingIntent contentIntent,
            Notification.Action replyAction
    ) {
        if (notificationKey == null || notificationKey.isEmpty()) return;

        ACTIONS.put(
                notificationKey,
                new CapturedActions(contentIntent, replyAction)
        );
    }

    public static CapturedActions get(String notificationKey) {
        if (notificationKey == null) return null;
        return ACTIONS.get(notificationKey);
    }

    public static boolean hasInlineReply(String notificationKey) {
        CapturedActions captured = get(notificationKey);
        return captured != null
                && captured.replyAction != null
                && captured.remoteInputs != null
                && captured.remoteInputs.length > 0
                && captured.replyPendingIntent != null;
    }

    public static String getReplyTitle(String notificationKey) {
        CapturedActions captured = get(notificationKey);
        if (captured == null || captured.replyAction == null) return "";

        CharSequence title = captured.replyAction.title;
        return title == null ? "" : title.toString();
    }

    public static void remove(String notificationKey) {
        if (notificationKey != null) {
            ACTIONS.remove(notificationKey);
        }
    }

    public static final class CapturedActions {
        public final PendingIntent contentIntent;
        public final Notification.Action replyAction;
        public final PendingIntent replyPendingIntent;
        public final RemoteInput[] remoteInputs;

        private CapturedActions(
                PendingIntent contentIntent,
                Notification.Action replyAction
        ) {
            this.contentIntent = contentIntent;
            this.replyAction = replyAction;

            if (replyAction != null) {
                this.replyPendingIntent = replyAction.actionIntent;
                this.remoteInputs = replyAction.getRemoteInputs();
            } else {
                this.replyPendingIntent = null;
                this.remoteInputs = null;
            }
        }
    }
}
