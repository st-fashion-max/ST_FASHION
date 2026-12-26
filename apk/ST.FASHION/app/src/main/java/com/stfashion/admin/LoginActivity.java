
package com.stfashion.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private TextView tvLoginStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvLoginStatus = findViewById(R.id.tvLoginStatus);

        // Periksa sesi admin
        String token = SupabaseClient.getAccessToken(this);

        if (token != null && !token.isEmpty()) {
            openDashboard();
            return;
        }

        btnLogin.setOnClickListener(v -> login());
    }

    private void login() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            tvLoginStatus.setText(
                    "Email dan password wajib diisi."
            );
            return;
        }

        btnLogin.setEnabled(false);
        tvLoginStatus.setText("Sedang memeriksa akun...");

        SupabaseClient.login(email, password, new Callback() {

            @Override
            public void onFailure(Call call, IOException e) {

                runOnUiThread(() -> {
                    btnLogin.setEnabled(true);
                    tvLoginStatus.setText(
                            "Koneksi gagal. Periksa internet."
                    );
                });
            }

            @Override
            public void onResponse(Call call, Response response)
                    throws IOException {

                String result = response.body() != null
                        ? response.body().string()
                        : "";

                boolean httpSuccess = response.isSuccessful();

                boolean loginSuccess = false;

                if (httpSuccess) {
                    loginSuccess = SupabaseClient.saveSession(
                            LoginActivity.this,
                            result
                    );
                }

                response.close();

                boolean finalSuccess = loginSuccess;

                runOnUiThread(() -> {

                    btnLogin.setEnabled(true);

                    if (finalSuccess) {

                        Toast.makeText(
                                LoginActivity.this,
                                "Login berhasil!",
                                Toast.LENGTH_SHORT
                        ).show();

                        openDashboard();

                    } else if (httpSuccess) {

                        tvLoginStatus.setText(
                                "Akun tidak memiliki akses admin."
                        );

                    } else {

                        tvLoginStatus.setText(
                                "Login gagal. Periksa email dan password."
                        );
                    }
                });
            }
        });
    }

    private void openDashboard() {

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        startActivity(intent);
        finish();
    }
}
