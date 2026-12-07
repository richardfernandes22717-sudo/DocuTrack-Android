
package com.richard.docutrack;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class ProfileSetupActivity extends Activity {

    private EditText etName, etEmail;
    private Button btnContinue;

    private DocumentDatabaseHelper databaseHelper;
    private long activeUserId;
    private boolean isEditingProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_setup);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        btnContinue = findViewById(R.id.btnContinue);

        databaseHelper = new DocumentDatabaseHelper(this);

        activeUserId = databaseHelper.getActiveUserId();
        isEditingProfile = activeUserId > 0;

        if (isEditingProfile) {
            loadCurrentProfile();
            btnContinue.setText("Save Changes");
        } else {
            btnContinue.setText("Continue");
        }

        btnContinue.setOnClickListener(v -> saveProfile());
    }

    private void loadCurrentProfile() {
        Cursor cursor = databaseHelper.getUserById(activeUserId);

        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    etName.setText(cursor.getString(
                            cursor.getColumnIndexOrThrow("name")
                    ));

                    etEmail.setText(cursor.getString(
                            cursor.getColumnIndexOrThrow("email")
                    ));
                }
            } finally {
                cursor.close();
            }
        }
    }

    private void saveProfile() {

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Please enter your name");
            etName.requestFocus();
            return;
        }

        if (email.isEmpty() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        Cursor existingUser = databaseHelper.getUserByEmail(email);

        try {
            if (existingUser != null && existingUser.moveToFirst()) {

                long existingUserId = existingUser.getLong(
                        existingUser.getColumnIndexOrThrow("id")
                );

                if (!isEditingProfile || existingUserId != activeUserId) {
                    etEmail.setError("An account with this email already exists");
                    etEmail.requestFocus();
                    return;
                }
            }
        } finally {
            if (existingUser != null) {
                existingUser.close();
            }
        }

        if (isEditingProfile) {

            int rowsUpdated = databaseHelper.updateUserProfile(
                    activeUserId,
                    name,
                    email
            );

            if (rowsUpdated <= 0) {
                Toast.makeText(this,
                        "Could not update profile. Please try again.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            Toast.makeText(this,
                    "Profile updated successfully!",
                    Toast.LENGTH_SHORT).show();

            finish();

        } else {

            Intent intent = new Intent(
                    ProfileSetupActivity.this,
                    PinSetupActivity.class
            );

            intent.putExtra("name", name);
            intent.putExtra("email", email);
            intent.putExtra("registration", true);

            startActivity(intent);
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
