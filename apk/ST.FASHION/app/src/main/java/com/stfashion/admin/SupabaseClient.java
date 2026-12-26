
package com.stfashion.admin;

import android.content.Context;
import android.content.SharedPreferences;

import okhttp3.*;
import org.json.JSONObject;

import java.io.IOException;

public class SupabaseClient {

    public static final String SUPABASE_URL =
            "https://dgjrryotkfdxntgrygsv.supabase.co";

    public static final String SUPABASE_KEY =
            "sb_publishable_gkvQBLzrFlqBlfCIriqgpQ_LIU02A-0";

    private static final String ADMIN_EMAIL =
            "elangaryautama@gmail.com";

    private static final String PREF_NAME =
            "STFASHION_SESSION";

    private static final String ACCESS_TOKEN =
            "access_token";

    private static final String REFRESH_TOKEN =
            "refresh_token";

    public static final OkHttpClient client =
            new OkHttpClient();

    public static void login(
            String email,
            String password,
            Callback callback
    ) {

        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("password", password);

            MediaType JSON = MediaType.get(
                    "application/json; charset=utf-8"
            );

            RequestBody body =
                    RequestBody.create(json.toString(), JSON);

            Request request = new Request.Builder()
                    .url(SUPABASE_URL +
                            "/auth/v1/token?grant_type=password")
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(callback);

        } catch (Exception e) {
            callback.onFailure(null, new IOException(e));
        }
    }

    public static boolean saveSession(
            Context context,
            String response
    ) {

        try {
            JSONObject json = new JSONObject(response);

            JSONObject user = json.getJSONObject("user");

            String email = user.getString("email");

            if (!ADMIN_EMAIL.equalsIgnoreCase(email)) {
                return false;
            }

            String access = json.getString("access_token");
            String refresh = json.getString("refresh_token");

            SharedPreferences prefs =
                    context.getSharedPreferences(
                            PREF_NAME,
                            Context.MODE_PRIVATE
                    );

            return prefs.edit()
                    .putString(ACCESS_TOKEN, access)
                    .putString(REFRESH_TOKEN, refresh)
                    .putString("admin_email", email)
                    .commit();

        } catch (Exception e) {
            return false;
        }
    }

    public static String getAccessToken(Context context) {

        return context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        ).getString(ACCESS_TOKEN, null);
    }

    public static void registerFcmToken(
            Context context,
            String fcmToken
    ) {

        if (context == null ||
                fcmToken == null ||
                fcmToken.trim().isEmpty()) {
            return;
        }

        SharedPreferences prefs =
                context.getSharedPreferences(
                        PREF_NAME,
                        Context.MODE_PRIVATE
                );

        // Simpan token terbaru di perangkat
        prefs.edit()
                .putString("fcm_token", fcmToken)
                .apply();

        // Ambil sesi Admin Supabase
        String accessToken =
                prefs.getString(ACCESS_TOKEN, null);

        String adminEmail =
                prefs.getString("admin_email", null);

        if (accessToken == null ||
                accessToken.isEmpty() ||
                adminEmail == null ||
                adminEmail.isEmpty()) {

            android.util.Log.w(
                    "STFASHION_FCM",
                    "Sesi Admin belum tersedia. Pendaftaran ditunda."
            );

            return;
        }

        try {

            JSONObject json = new JSONObject();

            json.put("admin_email", adminEmail);
            json.put("fcm_token", fcmToken);
            json.put("platform", "android");

            MediaType JSON = MediaType.get(
                    "application/json; charset=utf-8"
            );

            RequestBody body =
                    RequestBody.create(
                            json.toString(),
                            JSON
                    );

            String url = SUPABASE_URL
                    + "/rest/v1/admin_fcm_tokens"
                    + "?on_conflict=fcm_token";

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("apikey", SUPABASE_KEY)
                    .addHeader(
                            "Authorization",
                            "Bearer " + accessToken
                    )
                    .addHeader(
                            "Content-Type",
                            "application/json"
                    )
                    .addHeader(
                            "Prefer",
                            "resolution=merge-duplicates,return=minimal"
                    )
                    .post(body)
                    .build();

            client.newCall(request).enqueue(
                    new Callback() {

                        @Override
                        public void onFailure(
                                Call call,
                                IOException e
                        ) {

                            android.util.Log.e(
                                    "STFASHION_FCM",
                                    "Gagal mengirim token ke Supabase.",
                                    e
                            );
                        }

                        @Override
                        public void onResponse(
                                Call call,
                                Response response
                        ) throws IOException {

                            int code = response.code();

                            String result = response.body() != null
                                    ? response.body().string()
                                    : "";

                            response.close();

                            if (code >= 200 && code < 300) {

                                android.util.Log.i(
                                        "STFASHION_FCM",
                                        "TOKEN FCM BERHASIL TERDAFTAR DI SUPABASE."
                                );

                            } else {

                                android.util.Log.e(
                                        "STFASHION_FCM",
                                        "Gagal mendaftarkan token. HTTP "
                                                + code + ": " + result
                                );
                            }
                        }
                    });

        } catch (Exception e) {

            android.util.Log.e(
                    "STFASHION_FCM",
                    "Kesalahan pendaftaran token.",
                    e
            );
        }
    }


    public static void logout(Context context) {

        context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        ).edit().clear().apply();
    }
}
