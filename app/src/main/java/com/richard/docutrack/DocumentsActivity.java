
package com.richard.docutrack;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class DocumentsActivity extends AppCompatActivity {

    private DocumentDatabaseHelper databaseHelper;
    private LinearLayout allDocumentsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_documents);

        databaseHelper = new DocumentDatabaseHelper(this);

        allDocumentsContainer =
                findViewById(R.id.allDocumentsContainer);

        setupNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAllDocuments();
    }

    private void loadAllDocuments() {

        allDocumentsContainer.removeAllViews();

        Cursor cursor = databaseHelper.getAllDocuments();

        if (cursor == null) {
            showEmptyMessage("Unable to load documents.");
            return;
        }

        if (cursor.getCount() == 0) {
            showEmptyMessage("No documents added yet.");
            cursor.close();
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

            String number = cursor.getString(
                    cursor.getColumnIndexOrThrow("document_number")
            );

            String expiryDate = cursor.getString(
                    cursor.getColumnIndexOrThrow("expiry_date")
            );

            addDocumentCard(
                    id, title, category, number, expiryDate
            );
        }

        cursor.close();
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

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(12);
        card.setLayoutParams(params);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextColor(Color.parseColor("#193B68"));
        titleView.setTextSize(17);
        titleView.setTypeface(null, Typeface.BOLD);

        TextView categoryView = new TextView(this);
        categoryView.setText("Category: " + category);
        categoryView.setTextColor(Color.parseColor("#7C8799"));
        categoryView.setTextSize(14);

        card.addView(titleView);
        card.addView(categoryView);

        if (number != null && !number.isEmpty()) {

            TextView numberView = new TextView(this);
            numberView.setText("Number: " + number);
            numberView.setTextColor(Color.parseColor("#7C8799"));
            numberView.setTextSize(13);

            card.addView(numberView);
        }

        if (expiryDate != null && !expiryDate.isEmpty()) {

            TextView expiryView = new TextView(this);
            expiryView.setText("Expiry: " + expiryDate);
            expiryView.setTextColor(Color.parseColor("#477DE0"));
            expiryView.setTextSize(13);

            card.addView(expiryView);
        }

        card.setOnClickListener(v -> {

            Intent intent = new Intent(
                    DocumentsActivity.this,
                    DocumentDetailsActivity.class
            );

            intent.putExtra("document_id", id);
            startActivity(intent);
        });

        allDocumentsContainer.addView(card);
    }

    private void showEmptyMessage(String message) {

        TextView emptyText = new TextView(this);

        emptyText.setText(message);
        emptyText.setTextColor(Color.parseColor("#7C8799"));
        emptyText.setTextSize(15);
        emptyText.setGravity(Gravity.CENTER);
        emptyText.setPadding(dp(20), dp(40), dp(20), dp(40));

        allDocumentsContainer.addView(emptyText);
    }

    private GradientDrawable createCardBackground() {

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(14));

        return background;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    private void setupNavigation() {

        findViewById(R.id.navHome).setOnClickListener(v -> {
            Intent intent = new Intent(
                    DocumentsActivity.this,
                    MainActivity.class
            );
            startActivity(intent);
            finish();
        });

        findViewById(R.id.navDocuments).setOnClickListener(v -> {
            // Already on Documents screen
        });

        findViewById(R.id.navWarranties).setOnClickListener(v -> {
            Intent intent = new Intent(
                    DocumentsActivity.this,
                    WarrantiesActivity.class
            );
            startActivity(intent);
            finish();
        });

        findViewById(R.id.navProfile).setOnClickListener(v -> {
            Intent intent = new Intent(
                    DocumentsActivity.this,
                    ProfileActivity.class
            );
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }
}
