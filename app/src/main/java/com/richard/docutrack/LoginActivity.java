
package com.richard.docutrack;

import android.content.Intent;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import java.security.spec.KeySpec;
import java.security.MessageDigest;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPin;
    private DocumentDatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        databaseHelper = new DocumentDatabaseHelper(this);

        etEmail = findViewById(R.id.etLoginEmail);
        etPin = findViewById(R.id.etLoginPin);

        Button btnLogin = findViewById(R.id.btnLogin);
        TextView tvCreateAccount = findViewById(R.id.tvCreateAccount);

        btnLogin.setOnClickListener(v -> login());

        tvCreateAccount.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileSetupActivity.class));
        });
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String pin = etPin.getText().toString().trim();

        if (email.isEmpty() || pin.isEmpty()) {
            Toast.makeText(this, "Enter email and PIN", Toast.LENGTH_SHORT).show();
            return;
        }

        if (pin.length() != 6) {
            Toast.makeText(this, "Enter your 6-digit PIN", Toast.LENGTH_SHORT).show();
            return;
        }

        android.database.Cursor cursor = databaseHelper.getReadableDatabase()
                .rawQuery(
                        "SELECT id, pin_hash, pin_salt FROM users WHERE email = ? COLLATE NOCASE",
                        new String[]{email}
                );

        try {
            if (!cursor.moveToFirst()) {
                Toast.makeText(this, "Account not found", Toast.LENGTH_SHORT).show();
                return;
            }

            long userId = cursor.getLong(0);
            String savedHash = cursor.getString(1);
            String savedSalt = cursor.getString(2);

            if (savedHash == null || savedSalt == null ||
                    !verifyPin(pin, savedHash, savedSalt)) {
                Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show();
                return;
            }

            databaseHelper.setActiveUserId(userId);

            Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();

        } finally {
            cursor.close();
        }
    }

    private boolean verifyPin(String pin, String savedHash, String savedSalt) {
        try {
            byte[] salt = Base64.decode(savedSalt, Base64.NO_WRAP);

            KeySpec spec = new PBEKeySpec(
                    pin.toCharArray(),
                    salt,
                    150000,
                    256
            );

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");

            byte[] calculatedHash = factory.generateSecret(spec).getEncoded();
            byte[] originalHash = Base64.decode(savedHash, Base64.NO_WRAP);

            return MessageDigest.isEqual(calculatedHash, originalHash);

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }
}
