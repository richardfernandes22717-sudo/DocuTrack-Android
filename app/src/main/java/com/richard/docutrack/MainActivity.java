
package com.richard.docutrack;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private DocumentDatabaseHelper databaseHelper;

    private LinearLayout documentsContainer;
    private LinearLayout warrantiesContainer;
    private TextView tvDocumentCount;

    private static final int NOTIFICATION_PERMISSION_REQUEST = 1001;

    private static final int COLOR_BACKGROUND = Color.rgb(18, 27, 36);
    private static final int COLOR_SURFACE = Color.rgb(28, 41, 53);
    private static final int COLOR_TEXT = Color.rgb(241, 243, 244);
    private static final int COLOR_MUTED = Color.rgb(165, 177, 188);
    private static final int COLOR_GOLD = Color.rgb(198, 166, 107);
    private static final int COLOR_BORDER = Color.rgb(53, 68, 82);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        databaseHelper = new DocumentDatabaseHelper(this);

        documentsContainer = findViewById(R.id.documentsContainer);
        warrantiesContainer = findViewById(R.id.warrantiesContainer);
        tvDocumentCount = findViewById(R.id.tvDocumentCount);

        Button btnAddDocument = findViewById(R.id.btnAddDocument);
        Button btnAddWarranty = findViewById(R.id.btnAddWarranty);

        btnAddDocument.setOnClickListener(v ->
                startActivity(new Intent(
                        MainActivity.this,
                        AddDocumentActivity.class
                ))
        );

        btnAddWarranty.setOnClickListener(v ->
                startActivity(new Intent(
                        MainActivity.this,
                        AddWarrantyActivity.class
                ))
        );

        findViewById(R.id.navDocuments).setOnClickListener(v ->
                startActivity(new Intent(
                        MainActivity.this,
                        DocumentsActivity.class
                ))
        );

        findViewById(R.id.navWarranties).setOnClickListener(v ->
                startActivity(new Intent(
                        MainActivity.this,
                        WarrantiesActivity.class
                ))
        );

        findViewById(R.id.navProfile).setOnClickListener(v ->
                startActivity(new Intent(
                        MainActivity.this,
                        ProfileActivity.class
                ))
        );

        requestNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();

        loadDocuments();
        loadWarranties();
    }

    // ---------------- NOTIFICATIONS ----------------

    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.POST_NOTIFICATIONS
                    },
                    NOTIFICATION_PERMISSION_REQUEST
            );

        } else {
            scheduleExpiryReminders();
        }
    }

    private void scheduleExpiryReminders() {
        ExpiryReminderScheduler.scheduleAll(this);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {

            scheduleExpiryReminders();

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                showMessage("Expiry notifications enabled!");

            } else {
                showMessage(
                        "Notifications are disabled. You can enable them in Settings."
                );
            }
        }
    }

    private void showMessage(String message) {
        android.widget.Toast.makeText(
                this,
                message,
                android.widget.Toast.LENGTH_SHORT
        ).show();
    }

    // ---------------- DOCUMENTS ----------------

    private void loadDocuments() {

        documentsContainer.removeAllViews();

        Cursor cursor = databaseHelper.getAllDocuments();

        if (cursor == null) {
            tvDocumentCount.setText("0 Documents");
            showEmptyMessage(documentsContainer, "No documents yet",
                    "Add your first document to start building your personal locker.");
            return;
        }

        try {
            int count = cursor.getCount();

            tvDocumentCount.setText(count + " Documents");

            if (count == 0) {
                showEmptyMessage(
                        documentsContainer,
                        "No documents yet",
                        "Add your first document to start building your personal locker."
                );
                return;
            }

            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                String title = cursor.getString(
                        cursor.getColumnIndexOrThrow("title")
                );

                String category = cursor.getString(
                        cursor.getColumnIndexOrThrow("category")
                );

                String expiryDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date")
                );

                String number = cursor.getString(
                        cursor.getColumnIndexOrThrow("document_number")
                );

                addDocumentCard(
                        id,
                        title,
                        category,
                        number,
                        expiryDate
                );
            }

        } finally {
            cursor.close();
        }
    }

    private void addDocumentCard(
            int id,
            String title,
            String category,
            String number,
            String expiryDate) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(createCardBackground());

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(12);

        TextView nameView = new TextView(this);
        nameView.setText(title);
        nameView.setTextColor(COLOR_TEXT);
        nameView.setTextSize(16);
        nameView.setTypeface(null, Typeface.BOLD);

        TextView categoryView = new TextView(this);
        categoryView.setText("Category: " + category);
        categoryView.setTextColor(COLOR_MUTED);
        categoryView.setTextSize(13);
        categoryView.setPadding(0, dp(6), 0, 0);

        card.addView(nameView);
        card.addView(categoryView);

        if (number != null && !number.isEmpty()) {

            TextView numberView = new TextView(this);
            numberView.setText("Number: " + number);
            numberView.setTextColor(COLOR_MUTED);
            numberView.setTextSize(13);
            numberView.setPadding(0, dp(5), 0, 0);

            card.addView(numberView);
        }

        if (expiryDate != null && !expiryDate.isEmpty()) {

            TextView expiryView = new TextView(this);
            expiryView.setText("Expiry: " + expiryDate);
            expiryView.setTextColor(COLOR_GOLD);
            expiryView.setTextSize(13);
            expiryView.setTypeface(null, Typeface.BOLD);
            expiryView.setPadding(0, dp(7), 0, 0);

            card.addView(expiryView);
        }

        card.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    DocumentDetailsActivity.class
            );

            intent.putExtra("document_id", id);
            startActivity(intent);
        });

        documentsContainer.addView(card, cardParams);
    }

    // ---------------- WARRANTIES ----------------

    private void loadWarranties() {

        warrantiesContainer.removeAllViews();

        Cursor cursor = databaseHelper.getAllWarranties();

        if (cursor == null) {
            showEmptyMessage(
                    warrantiesContainer,
                    "No warranties yet",
                    "Add a product warranty to keep track of its expiry date."
            );
            return;
        }

        try {
            if (cursor.getCount() == 0) {

                showEmptyMessage(
                        warrantiesContainer,
                        "No warranties yet",
                        "Add a product warranty to keep track of its expiry date."
                );

                return;
            }

            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                String productName = cursor.getString(
                        cursor.getColumnIndexOrThrow("product_name")
                );

                String brand = cursor.getString(
                        cursor.getColumnIndexOrThrow("brand")
                );

                String expiryDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date")
                );

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(18), dp(16), dp(18), dp(16));
                card.setBackground(createCardBackground());

                LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                cardParams.bottomMargin = dp(12);

                TextView nameText = new TextView(this);
                nameText.setText(productName);
                nameText.setTextColor(COLOR_TEXT);
                nameText.setTextSize(16);
                nameText.setTypeface(null, Typeface.BOLD);

                TextView brandText = new TextView(this);
                brandText.setText(
                        "Brand: " +
                                (brand == null || brand.isEmpty()
                                        ? "Not specified" : brand)
                );
                brandText.setTextColor(COLOR_MUTED);
                brandText.setTextSize(13);
                brandText.setPadding(0, dp(6), 0, 0);

                TextView expiryText = new TextView(this);
                expiryText.setText("Expires on: " + expiryDate);
                expiryText.setTextColor(COLOR_GOLD);
                expiryText.setTextSize(13);
                expiryText.setTypeface(null, Typeface.BOLD);
                expiryText.setPadding(0, dp(7), 0, 0);

                card.addView(nameText);
                card.addView(brandText);
                card.addView(expiryText);

                card.setOnClickListener(v -> {

                    Intent intent = new Intent(
                            MainActivity.this,
                            WarrantyDetailsActivity.class
                    );

                    intent.putExtra("warranty_id", id);
                    startActivity(intent);
                });

                warrantiesContainer.addView(card, cardParams);
            }

        } finally {
            cursor.close();
        }
    }

    // ---------------- EMPTY STATES ----------------

    private void showEmptyMessage(
            LinearLayout container,
            String heading,
            String description) {

        TextView emptyMessage = new TextView(this);

        emptyMessage.setText(
                "▤\n" + heading + "\n" + description
        );

        emptyMessage.setTextColor(COLOR_MUTED);
        emptyMessage.setTextSize(14);
        emptyMessage.setGravity(Gravity.CENTER);
        emptyMessage.setLineSpacing(dp(5), 1f);
        emptyMessage.setPadding(
                dp(24),
                dp(30),
                dp(24),
                dp(30)
        );

        emptyMessage.setBackground(createCardBackground());

        container.addView(emptyMessage);
    }

    // ---------------- CARD DESIGN ----------------

    private GradientDrawable createCardBackground() {

        GradientDrawable background = new GradientDrawable();

        background.setColor(COLOR_SURFACE);
        background.setCornerRadius(dp(16));

        background.setStroke(
                dp(1),
                COLOR_BORDER
        );

        return background;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density);
    }

    // ---------------- CLEANUP ----------------

    @Override
    protected void onDestroy() {

        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}
