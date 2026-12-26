
package com.stfashion.admin;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class MyFirebaseMessagingService
        extends FirebaseMessagingService {

    private static final String CHANNEL_ID =
            "stfashion_chat_notifications";

    // =====================================
    // MENERIMA PESAN FIREBASE
    // =====================================

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {

        Map<String, String> data =
                remoteMessage.getData();

        String title = data.get("title");
        String body = data.get("body");

        String conversationId =
                data.get("conversation_id");

        String customerName =
                data.get("customer_name");

        if ((title == null || title.isEmpty())
                && remoteMessage.getNotification() != null) {

            title = remoteMessage.getNotification().getTitle();
        }

        if ((body == null || body.isEmpty())
                && remoteMessage.getNotification() != null) {

            body = remoteMessage.getNotification().getBody();
        }

        if (title == null || title.isEmpty()) {
            title = "Pesan Baru ST.FASHION";
        }

        if (body == null || body.isEmpty()) {
            body = "Ada pesan baru dari pelanggan.";
        }

        showNotification(
                title,
                body,
                conversationId,
                customerName
        );
    }

    // =====================================
    // TOKEN FIREBASE DIPERBARUI
    // =====================================

    @Override
    public void onNewToken(String token) {

        super.onNewToken(token);

        SupabaseClient.registerFcmToken(
                this,
                token
        );

        Log.d(
                "STFASHION_FCM",
                "Token FCM terbaru diterima."
        );
    }

    // =====================================
    // MENAMPILKAN NOTIFIKASI
    // =====================================

    private void showNotification(
            String title,
            String body,
            String conversationId,
            String customerName
    ) {

        createNotificationChannel();

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {

            Log.w(
                    "STFASHION_FCM",
                    "Izin notifikasi belum diberikan."
            );

            return;
        }

        Intent intent = new Intent(
                this,
                ChatActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        if (conversationId != null) {

            intent.putExtra(
                    "conversation_id",
                    conversationId
            );
        }

        if (customerName != null) {

            intent.putExtra(
                    "customer_name",
                    customerName
            );
        }

        int requestCode = conversationId != null
                ? conversationId.hashCode()
                : (int) System.currentTimeMillis();

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        this,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE
                );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        this,
                        CHANNEL_ID
                )
                        .setSmallIcon(
                                android.R.drawable.ic_dialog_email
                        )
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(body)
                        )
                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH
                        )
                        .setAutoCancel(true)
                        .setContentIntent(pendingIntent);

        try {

            NotificationManagerCompat
                    .from(this)
                    .notify(
                            requestCode,
                            builder.build()
                    );

        } catch (SecurityException e) {

            Log.e(
                    "STFASHION_FCM",
                    "Gagal menampilkan notifikasi.",
                    e
            );
        }
    }

    // =====================================
    // MEMBUAT NOTIFICATION CHANNEL
    // =====================================

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Chat Pelanggan",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription(
                    "Notifikasi pesan baru pelanggan ST.FASHION"
            );

            NotificationManager manager =
                    getSystemService(
                            NotificationManager.class
                    );

            if (manager != null) {

                manager.createNotificationChannel(channel);
            }
        }
    }

}
