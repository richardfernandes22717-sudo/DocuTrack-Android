
package com.richard.docutrack;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class WarrantiesActivity extends AppCompatActivity {

    private DocumentDatabaseHelper databaseHelper;
    private LinearLayout allWarrantiesContainer;
    private TextView tvWarrantyCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_warranties);

        databaseHelper = new DocumentDatabaseHelper(this);

        allWarrantiesContainer =
                findViewById(R.id.allWarrantiesContainer);

        tvWarrantyCount =
                findViewById(R.id.tvWarrantyCount);

        Button btnAddWarrantyPage =
                findViewById(R.id.btnAddWarrantyPage);

        btnAddWarrantyPage.setOnClickListener(v -> {
            Intent intent = new Intent(
                    WarrantiesActivity.this,
                    AddWarrantyActivity.class
            );
            startActivity(intent);
        });

        setupNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAllWarranties();
    }

    private void loadAllWarranties() {

        allWarrantiesContainer.removeAllViews();

        Cursor cursor = databaseHelper.getAllWarranties();

        if (cursor == null) {
            tvWarrantyCount.setText("0 Warranties");
            showEmptyMessage("Unable to load warranties.");
            return;
        }

        int count = cursor.getCount();
        tvWarrantyCount.setText(count + " Warranties");

        if (count == 0) {
            showEmptyMessage("No warranties added yet.");
            cursor.close();
            return;
        }

        try {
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

                String purchaseDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("purchase_date")
                );

                double price = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("purchase_price")
                );

                int duration = cursor.getInt(
                        cursor.getColumnIndexOrThrow("duration_months")
                );

                String expiryDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date")
                );

                addWarrantyCard(
                        id,
                        productName,
                        brand,
                        purchaseDate,
                        price,
                        duration,
                        expiryDate
                );
            }
        } finally {
            cursor.close();
        }
    }

    private void addWarrantyCard(
            int id,
            String productName,
            String brand,
            String purchaseDate,
            double price,
            int duration,
            String expiryDate) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(createCardBackground());

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(14);
        card.setLayoutParams(params);

        TextView nameView = new TextView(this);
        nameView.setText(productName);
        nameView.setTextSize(18);
        nameView.setTextColor(Color.parseColor("#193B68"));
        nameView.setTypeface(null, Typeface.BOLD);

        TextView brandView = new TextView(this);
        brandView.setText("Brand: " +
                (brand == null || brand.isEmpty()
                        ? "Not specified" : brand));
        brandView.setTextSize(14);
        brandView.setTextColor(Color.parseColor("#7C8799"));

        TextView priceView = new TextView(this);
        priceView.setText(String.format(
                Locale.getDefault(),
                "Purchase Price: ₹%.2f",
                price
        ));
        priceView.setTextSize(14);
        priceView.setTextColor(Color.parseColor("#193B68"));

        TextView purchaseView = new TextView(this);
        purchaseView.setText("Purchased: " + purchaseDate);
        purchaseView.setTextSize(13);
        purchaseView.setTextColor(Color.parseColor("#7C8799"));

        TextView durationView = new TextView(this);
        durationView.setText("Warranty: " + formatDuration(duration));
        durationView.setTextSize(13);
        durationView.setTextColor(Color.parseColor("#7C8799"));

        TextView expiryView = new TextView(this);
        expiryView.setText("Expires: " + expiryDate);
        expiryView.setTextSize(14);
        expiryView.setTextColor(Color.parseColor("#193B68"));
        expiryView.setTypeface(null, Typeface.BOLD);

        TextView remainingView = new TextView(this);
        remainingView.setText(getRemainingDays(expiryDate));
        remainingView.setTextSize(13);
        remainingView.setTypeface(null, Typeface.BOLD);
        remainingView.setTextColor(Color.parseColor("#477DE0"));
        remainingView.setPadding(0, dp(8), 0, 0);

        card.addView(nameView);
        card.addView(brandView);
        card.addView(priceView);
        card.addView(purchaseView);
        card.addView(durationView);
        card.addView(expiryView);
        card.addView(remainingView);

        allWarrantiesContainer.addView(card);

        card.setOnClickListener(v -> {
            Intent intent = new Intent(
                    WarrantiesActivity.this,
                    WarrantyDetailsActivity.class
            );

            intent.putExtra("warranty_id", id);
            startActivity(intent);
        });
    }

    private String formatDuration(int months) {

        if (months < 12) {
            return months + " Months";
        }

        if (months % 12 == 0) {
            return (months / 12) + " Years";
        }

        return (months / 12) + " Years " +
                (months % 12) + " Months";
    }

    private String getRemainingDays(String expiryDate) {

        try {
            SimpleDateFormat format =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.getDefault()
                    );

            format.setLenient(false);

            Date expiry = format.parse(expiryDate);

            if (expiry == null) {
                return "Expiry date unavailable";
            }

            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            Calendar expiryCalendar = Calendar.getInstance();
            expiryCalendar.setTime(expiry);
            expiryCalendar.set(Calendar.HOUR_OF_DAY, 0);
            expiryCalendar.set(Calendar.MINUTE, 0);
            expiryCalendar.set(Calendar.SECOND, 0);
            expiryCalendar.set(Calendar.MILLISECOND, 0);

            long difference = expiryCalendar.getTimeInMillis()
                    - today.getTimeInMillis();

            long days = TimeUnit.MILLISECONDS.toDays(difference);

            if (days < 0) {
                return "Expired " + Math.abs(days) + " days ago";
            } else if (days == 0) {
                return "Expires today!";
            } else {
                return days + " days remaining";
            }

        } catch (Exception e) {
            return "Expiry date unavailable";
        }
    }

    private void showEmptyMessage(String message) {

        TextView emptyText = new TextView(this);
        emptyText.setText(message);
        emptyText.setTextSize(15);
        emptyText.setTextColor(Color.parseColor("#7C8799"));
        emptyText.setGravity(Gravity.CENTER);
        emptyText.setPadding(dp(20), dp(40), dp(20), dp(40));

        allWarrantiesContainer.addView(emptyText);
    }

    private GradientDrawable createCardBackground() {

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(16));

        return background;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    private void setupNavigation() {

        findViewById(R.id.navHome).setOnClickListener(v -> {
            startActivity(new Intent(
                    WarrantiesActivity.this,
                    MainActivity.class
            ));
            finish();
        });

        findViewById(R.id.navDocuments).setOnClickListener(v -> {
            startActivity(new Intent(
                    WarrantiesActivity.this,
                    DocumentsActivity.class
            ));
            finish();
        });

        findViewById(R.id.navWarranties).setOnClickListener(v -> {
            // Already on warranties screen
        });

        findViewById(R.id.navProfile).setOnClickListener(v -> {
            startActivity(new Intent(
                    WarrantiesActivity.this,
                    ProfileActivity.class
            ));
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
