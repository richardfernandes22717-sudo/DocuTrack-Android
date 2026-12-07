
package com.richard.docutrack;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.database.Cursor;
import android.view.View;
import android.widget.AdapterView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddWarrantyActivity extends AppCompatActivity {

    private EditText etProductName, etBrand, etPurchasePrice;
    private Button btnSelectPurchaseDate, btnSaveWarranty;
    private Spinner spinnerWarrantyDuration;
    private TextView tvPurchaseDate, tvExpiryDate;

    private Calendar purchaseCalendar;
    private Calendar expiryCalendar;

    private String purchaseDate = "";
    private String expiryDate = "";

    private int durationMonths = 0;
    private int warrantyId = -1;
    private boolean isEditMode = false;

    private DocumentDatabaseHelper databaseHelper;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    private final String[] durationLabels = {
            "Select Duration",
            "6 Months",
            "1 Year",
            "2 Years",
            "3 Years",
            "5 Years"
    };

    private final int[] durationValues = {
            0, 6, 12, 24, 36, 60
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_warranty);

        etProductName = findViewById(R.id.etProductName);
        etBrand = findViewById(R.id.etBrand);
        etPurchasePrice = findViewById(R.id.etPurchasePrice);

        btnSelectPurchaseDate = findViewById(R.id.btnSelectPurchaseDate);
        btnSaveWarranty = findViewById(R.id.btnSaveWarranty);

        spinnerWarrantyDuration =
                findViewById(R.id.spinnerWarrantyDuration);

        tvPurchaseDate = findViewById(R.id.tvPurchaseDate);
        tvExpiryDate = findViewById(R.id.tvExpiryDate);

        databaseHelper = new DocumentDatabaseHelper(this);

        purchaseCalendar = Calendar.getInstance();
        expiryCalendar = Calendar.getInstance();

        dateFormat.setLenient(false);

        // Warranty duration spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                durationLabels
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerWarrantyDuration.setAdapter(adapter);

        // Check edit mode
        warrantyId = getIntent().getIntExtra("warranty_id", -1);
        isEditMode = warrantyId != -1;

        if (isEditMode) {
            btnSaveWarranty.setText("Update Warranty");
            loadWarrantyForEditing();
        }

        // Purchase date picker
        btnSelectPurchaseDate.setOnClickListener(
                v -> openDatePicker()
        );

        // Duration selection
        spinnerWarrantyDuration.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        durationMonths = durationValues[position];
                        calculateExpiryDate();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        // Save or update
        btnSaveWarranty.setOnClickListener(
                v -> saveWarranty()
        );
    }

    // ================= LOAD WARRANTY FOR EDITING =================

    private void loadWarrantyForEditing() {

        Cursor cursor = databaseHelper.getWarrantyById(warrantyId);

        if (cursor == null) {
            Toast.makeText(this,
                    "Unable to load warranty",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        try {

            if (cursor.moveToFirst()) {

                String productName = cursor.getString(
                        cursor.getColumnIndexOrThrow("product_name")
                );

                String brand = cursor.getString(
                        cursor.getColumnIndexOrThrow("brand")
                );

                purchaseDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("purchase_date")
                );

                double price = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("purchase_price")
                );

                durationMonths = cursor.getInt(
                        cursor.getColumnIndexOrThrow("duration_months")
                );

                expiryDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date")
                );

                etProductName.setText(productName);
                etBrand.setText(brand);
                etPurchasePrice.setText(String.valueOf(price));

                tvPurchaseDate.setText(purchaseDate);
                tvExpiryDate.setText(expiryDate);

                try {

                    if (purchaseDate != null && !purchaseDate.isEmpty()) {
                        purchaseCalendar.setTime(
                                dateFormat.parse(purchaseDate)
                        );
                    }

                } catch (Exception e) {
                    Toast.makeText(this,
                            "Unable to read purchase date",
                            Toast.LENGTH_SHORT).show();
                }

                for (int i = 0; i < durationValues.length; i++) {

                    if (durationValues[i] == durationMonths) {
                        spinnerWarrantyDuration.setSelection(i);
                        break;
                    }
                }

            } else {

                Toast.makeText(this,
                        "Warranty record not found",
                        Toast.LENGTH_SHORT).show();

                finish();
            }

        } finally {
            cursor.close();
        }
    }

    // ================= PURCHASE DATE PICKER =================

    private void openDatePicker() {

        Calendar today = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {

                    purchaseCalendar.set(
                            year, month, dayOfMonth,
                            0, 0, 0
                    );

                    purchaseCalendar.set(
                            Calendar.MILLISECOND, 0
                    );

                    purchaseDate = dateFormat.format(
                            purchaseCalendar.getTime()
                    );

                    tvPurchaseDate.setText(purchaseDate);

                    calculateExpiryDate();
                },
                purchaseCalendar.get(Calendar.YEAR),
                purchaseCalendar.get(Calendar.MONTH),
                purchaseCalendar.get(Calendar.DAY_OF_MONTH)
        );

        datePickerDialog.getDatePicker().setMaxDate(
                today.getTimeInMillis()
        );

        datePickerDialog.show();
    }

    // ================= CALCULATE EXPIRY DATE =================

    private void calculateExpiryDate() {

        if (purchaseDate.isEmpty() || durationMonths == 0) {

            expiryDate = "";

            tvExpiryDate.setText(
                    "Select purchase date and duration"
            );

            return;
        }

        expiryCalendar.setTime(purchaseCalendar.getTime());

        expiryCalendar.add(
                Calendar.MONTH,
                durationMonths
        );

        expiryDate = dateFormat.format(
                expiryCalendar.getTime()
        );

        tvExpiryDate.setText(expiryDate);
    }

    // ================= SAVE / UPDATE WARRANTY =================

    private void saveWarranty() {

        String productName =
                etProductName.getText().toString().trim();

        String brand =
                etBrand.getText().toString().trim();

        String priceText =
                etPurchasePrice.getText().toString().trim();

        if (productName.isEmpty()) {
            etProductName.setError("Enter product name");
            etProductName.requestFocus();
            return;
        }

        if (purchaseDate.isEmpty()) {

            Toast.makeText(this,
                    "Please select purchase date",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        if (priceText.isEmpty()) {
            etPurchasePrice.setError("Enter purchase price");
            etPurchasePrice.requestFocus();
            return;
        }

        if (durationMonths == 0) {

            Toast.makeText(this,
                    "Please select warranty duration",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        double purchasePrice;

        try {

            purchasePrice = Double.parseDouble(priceText);

            if (!Double.isFinite(purchasePrice) || purchasePrice < 0) {
                etPurchasePrice.setError("Enter a valid positive price");
                return;
            }

        } catch (NumberFormatException e) {

            etPurchasePrice.setError("Enter a valid price");
            return;
        }

        calculateExpiryDate();

        if (expiryDate.isEmpty()) {

            Toast.makeText(this,
                    "Unable to calculate expiry date",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        long result;

        if (isEditMode) {

            result = databaseHelper.updateWarranty(
                    warrantyId,
                    productName,
                    brand,
                    purchaseDate,
                    purchasePrice,
                    durationMonths,
                    expiryDate
            );

        } else {

            result = databaseHelper.insertWarranty(
                    productName,
                    brand,
                    purchaseDate,
                    purchasePrice,
                    durationMonths,
                    expiryDate
            );
        }

        if (result != -1) {

            Toast.makeText(this,
                    isEditMode
                            ? "Warranty updated successfully!"
                            : "Warranty saved successfully!",
                    Toast.LENGTH_SHORT).show();

            finish();

        } else {

            Toast.makeText(this,
                    isEditMode
                            ? "Failed to update warranty"
                            : "Failed to save warranty",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ================= CLOSE DATABASE =================

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}
