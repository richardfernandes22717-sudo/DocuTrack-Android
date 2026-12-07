
package com.richard.docutrack;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ProfileActivity extends AppCompatActivity {

    private static final int REQUEST_PROFILE_IMAGE = 101;

    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private ImageView ivProfilePhoto;

    private DocumentDatabaseHelper databaseHelper;
    private SharedPreferences photoPreferences;

    private long activeUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);

        databaseHelper = new DocumentDatabaseHelper(this);

        photoPreferences = getSharedPreferences(
                "DocuTrackProfilePhotos",
                MODE_PRIVATE
        );

        activeUserId = databaseHelper.getActiveUserId();

        if (activeUserId <= 0) {
            openLogin();
            return;
        }

        ivProfilePhoto.setOnClickListener(v -> chooseProfilePhoto());

        findViewById(R.id.btnEditProfile).setOnClickListener(v -> {
            startActivity(new Intent(
                    this,
                    ProfileSetupActivity.class
            ));
        });

        findViewById(R.id.btnSecurity).setOnClickListener(v ->
                showSecurityPrivacy()
        );

        findViewById(R.id.btnAbout).setOnClickListener(v ->
                showAboutDocuTrack()
        );

        findViewById(R.id.btnLogout).setOnClickListener(v ->
                confirmLogout()
        );

        setupNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null && activeUserId > 0) {
            loadProfile();
            loadProfilePhoto();
        }
    }

    private void loadProfile() {

        Cursor cursor = databaseHelper.getUserById(activeUserId);

        if (cursor == null) {
            return;
        }

        try {
            if (cursor.moveToFirst()) {

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("name")
                );

                String email = cursor.getString(
                        cursor.getColumnIndexOrThrow("email")
                );

                tvProfileName.setText(name);
                tvProfileEmail.setText(email);

            } else {
                openLogin();
            }

        } finally {
            cursor.close();
        }
    }

    // Choose a profile photo from the phone.
    private void chooseProfilePhoto() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        startActivityForResult(intent, REQUEST_PROFILE_IMAGE);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_PROFILE_IMAGE
                && resultCode == RESULT_OK
                && data != null
                && data.getData() != null) {

            Uri imageUri = data.getData();

            try {
                int flags = data.getFlags()
                        & Intent.FLAG_GRANT_READ_URI_PERMISSION;

                getContentResolver().takePersistableUriPermission(
                        imageUri,
                        flags
                );

                String key = "profile_photo_user_" + activeUserId;

                photoPreferences.edit()
                        .putString(key, imageUri.toString())
                        .apply();

                ivProfilePhoto.setImageURI(imageUri);

                Toast.makeText(
                        this,
                        "Profile photo updated!",
                        Toast.LENGTH_SHORT
                ).show();

            } catch (Exception e) {
                Toast.makeText(
                        this,
                        "Unable to save this photo. Please choose another.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private void loadProfilePhoto() {

        String key = "profile_photo_user_" + activeUserId;

        String savedUri = photoPreferences.getString(key, null);

        if (savedUri != null) {
            try {
                ivProfilePhoto.setImageURI(Uri.parse(savedUri));
            } catch (Exception e) {
                ivProfilePhoto.setImageResource(
                        android.R.drawable.ic_menu_camera
                );
            }
        } else {
            ivProfilePhoto.setImageResource(
                    android.R.drawable.ic_menu_camera
            );
        }
    }

    private void showSecurityPrivacy() {

        String message =
                "ACCOUNT SECURITY\n\n" +
                        "• Your account requires your 6-digit PIN to sign in.\n" +
                        "• Your PIN is stored as a salted password hash, not as plain text.\n" +
                        "• Each account has its own documents and warranties.\n\n" +
                        "DATA PRIVACY\n\n" +
                        "• Your account data is stored locally in the app database on this device.\n" +
                        "• Logging out does not delete your saved documents or warranties.\n" +
                        "• Keep your phone protected and do not share your PIN.";

        new AlertDialog.Builder(this)
                .setTitle("Security & Privacy")
                .setMessage(message)
                .setPositiveButton("Got it", null)
                .show();
    }

    private void showAboutDocuTrack() {

        String message =
                "DocuTrack\n" +
                        "Version 1.0.0\n\n" +
                        "Your Personal Document & Warranty Manager.\n\n" +
                        "DocuTrack helps you organize important personal documents, " +
                        "keep warranty information in one place and stay aware of " +
                        "upcoming expiry dates through reminders.\n\n" +
                        "Designed to make document management simple and convenient.";

        new AlertDialog.Builder(this)
                .setTitle("About DocuTrack")
                .setMessage(message)
                .setPositiveButton("Close", null)
                .show();
    }

    private void confirmLogout() {

        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage(
                        "Are you sure you want to logout from this account?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Logout", (dialog, which) -> logout())
                .show();
    }

    private void logout() {

        databaseHelper.clearActiveUser();

        Intent intent = new Intent(
                ProfileActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void openLogin() {

        Intent intent = new Intent(
                ProfileActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void setupNavigation() {

        findViewById(R.id.navHome).setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        findViewById(R.id.navDocuments).setOnClickListener(v -> {
            startActivity(new Intent(this, DocumentsActivity.class));
            finish();
        });

        findViewById(R.id.navWarranties).setOnClickListener(v -> {
            startActivity(new Intent(this, WarrantiesActivity.class));
            finish();
        });

        findViewById(R.id.navProfile).setOnClickListener(v -> {
            // Already on Profile.
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}
