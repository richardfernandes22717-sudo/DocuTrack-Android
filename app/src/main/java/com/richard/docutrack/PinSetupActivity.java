
package com.richard.docutrack;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PinSetupActivity extends Activity {

    private EditText etPin, etConfirmPin;
    private TextView tvPinTitle, tvPinSubtitle, tvConfirmPinLabel;
    private Button btnCreatePin;

    private DocumentDatabaseHelper databaseHelper;

    private static final int ITERATIONS = 150000;
    private static final int KEY_LENGTH = 256;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_setup);

        etPin = findViewById(R.id.etPin);
        etConfirmPin = findViewById(R.id.etConfirmPin);

        tvPinTitle = findViewById(R.id.tvPinTitle);
        tvPinSubtitle = findViewById(R.id.tvPinSubtitle);
        tvConfirmPinLabel = findViewById(R.id.tvConfirmPinLabel);

        btnCreatePin = findViewById(R.id.btnCreatePin);

        databaseHelper = new DocumentDatabaseHelper(this);

        // This screen is now used for creating a new account PIN.
        tvPinTitle.setText("Create your PIN");
        tvPinSubtitle.setText(
                "Create a secure 6-digit PIN to protect your documents."
        );

        tvConfirmPinLabel.setVisibility(View.VISIBLE);
        etConfirmPin.setVisibility(View.VISIBLE);
        btnCreatePin.setText("Create Secure PIN");

        btnCreatePin.setOnClickListener(v -> createAccount());
    }

    private void createAccount() {

        String name = getIntent().getStringExtra("name");
        String email = getIntent().getStringExtra("email");

        if (!getIntent().getBooleanExtra("registration", false)
                || name == null || email == null
                || name.trim().isEmpty() || email.trim().isEmpty()) {

            Toast.makeText(this,
                    "Registration details are missing. Please try again.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        String pin = etPin.getText().toString().trim();
        String confirmPin = etConfirmPin.getText().toString().trim();

        if (!pin.matches("\\d{6}")) {
            etPin.setError("Enter a valid 6-digit PIN");
            etPin.requestFocus();
            return;
        }

        if (!pin.equals(confirmPin)) {
            etConfirmPin.setError("PINs do not match");
            etConfirmPin.requestFocus();
            return;
        }

        try {
            // Generate a unique random salt for this account.
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            byte[] hash = generateHash(pin, salt);

            String saltBase64 = Base64.encodeToString(
                    salt, Base64.NO_WRAP
            );

            String hashBase64 = Base64.encodeToString(
                    hash, Base64.NO_WRAP
            );

            // Save this account in SQLite.
            long userId = databaseHelper.insertUser(
                    name.trim(),
                    email.trim(),
                    hashBase64,
                    saltBase64
            );

            if (userId <= 0) {
                Toast.makeText(this,
                        "Account creation failed. This email may already be registered.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            // Set the newly created account as the active account.
            if (!databaseHelper.setActiveUserId(userId)) {
                Toast.makeText(this,
                        "Account created, but session could not be started. Please log in.",
                        Toast.LENGTH_LONG).show();

                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return;
            }

            Toast.makeText(this,
                    "Account created successfully!",
                    Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(
                    PinSetupActivity.this,
                    MainActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();

        } catch (Exception e) {
            Toast.makeText(this,
                    "PIN setup failed. Please try again.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private byte[] generateHash(String pin, byte[] salt)
            throws Exception {

        PBEKeySpec spec = new PBEKeySpec(
                pin.toCharArray(),
                salt,
                ITERATIONS,
                KEY_LENGTH
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");

            return factory.generateSecret(spec).getEncoded();

        } finally {
            spec.clearPassword();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}
