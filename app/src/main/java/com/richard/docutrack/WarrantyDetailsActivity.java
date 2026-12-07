
package com.richard.docutrack;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class WarrantyDetailsActivity extends AppCompatActivity {

    private DocumentDatabaseHelper databaseHelper;

    private int warrantyId;

    private TextView tvProductName, tvBrand, tvPurchaseDate;
    private TextView tvPrice, tvDuration, tvExpiryDate;
    private TextView tvInvoiceStatus;

    private Button btnAttachInvoice, btnOpenInvoice;

    private String invoiceUri = "";

    private ActivityResultLauncher<String[]> invoicePicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_warranty_details);

        warrantyId = getIntent().getIntExtra("warranty_id", -1);

        if (warrantyId == -1) {
            Toast.makeText(this,
                    "Invalid warranty",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseHelper = new DocumentDatabaseHelper(this);

        // Warranty details
        tvProductName = findViewById(R.id.tvDetailProductName);
        tvBrand = findViewById(R.id.tvDetailBrand);
        tvPurchaseDate = findViewById(R.id.tvDetailPurchaseDate);
        tvPrice = findViewById(R.id.tvDetailPrice);
        tvDuration = findViewById(R.id.tvDetailDuration);
        tvExpiryDate = findViewById(R.id.tvDetailExpiryDate);

        // Invoice views
        tvInvoiceStatus = findViewById(R.id.tvInvoiceStatus);
        btnAttachInvoice = findViewById(R.id.btnAttachInvoice);
        btnOpenInvoice = findViewById(R.id.btnOpenInvoice);

        // Action buttons
        Button btnEdit = findViewById(R.id.btnEditWarranty);
        Button btnDelete = findViewById(R.id.btnDeleteWarranty);

        // Register invoice picker
        invoicePicker = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        saveInvoiceAttachment(uri);
                    }
                }
        );

        // Attach invoice
        btnAttachInvoice.setOnClickListener(v ->
                invoicePicker.launch(new String[]{
                        "application/pdf",
                        "image/*"
                })
        );

        // Open invoice
        btnOpenInvoice.setOnClickListener(v -> openInvoice());

        // Edit warranty
        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(
                    WarrantyDetailsActivity.this,
                    AddWarrantyActivity.class
            );

            intent.putExtra("warranty_id", warrantyId);
            startActivity(intent);
        });

        // Delete warranty
        btnDelete.setOnClickListener(v -> confirmDelete());

        loadWarrantyDetails();
    }

    // ================= LOAD WARRANTY DETAILS =================

    private void loadWarrantyDetails() {

        Cursor cursor = databaseHelper.getWarrantyById(warrantyId);

        if (cursor != null) {

            try {

                if (cursor.moveToFirst()) {

                    tvProductName.setText(
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow("product_name")
                            )
                    );

                    tvBrand.setText(
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow("brand")
                            )
                    );

                    tvPurchaseDate.setText(
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow("purchase_date")
                            )
                    );

                    tvPrice.setText("₹ " +
                            cursor.getDouble(
                                    cursor.getColumnIndexOrThrow("purchase_price")
                            )
                    );

                    int months = cursor.getInt(
                            cursor.getColumnIndexOrThrow("duration_months")
                    );

                    tvDuration.setText(formatDuration(months));

                    tvExpiryDate.setText(
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow("expiry_date")
                            )
                    );

                    // Load saved invoice URI
                    int fileColumn = cursor.getColumnIndex("file_uri");

                    if (fileColumn >= 0) {
                        invoiceUri = cursor.getString(fileColumn);
                    } else {
                        invoiceUri = "";
                    }

                    updateInvoiceStatus();

                } else {

                    Toast.makeText(this,
                            "Warranty not found",
                            Toast.LENGTH_SHORT).show();

                    finish();
                }

            } finally {
                cursor.close();
            }
        }
    }

    // ================= WARRANTY DURATION =================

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

    // ================= ATTACH INVOICE =================

    private void saveInvoiceAttachment(Uri uri) {

        try {

            getContentResolver().takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            int result = databaseHelper.updateWarrantyAttachment(
                    warrantyId,
                    uri.toString()
            );

            if (result > 0) {

                invoiceUri = uri.toString();
                updateInvoiceStatus();

                Toast.makeText(this,
                        "Invoice attached successfully",
                        Toast.LENGTH_SHORT).show();

            } else {

                Toast.makeText(this,
                        "Unable to save invoice",
                        Toast.LENGTH_SHORT).show();
            }

        } catch (SecurityException e) {

            Toast.makeText(this,
                    "File permission unavailable. Please select again.",
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {

            Toast.makeText(this,
                    "Invoice attachment failed",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ================= INVOICE STATUS =================

    private void updateInvoiceStatus() {

        if (invoiceUri != null && !invoiceUri.isEmpty()) {

            tvInvoiceStatus.setText("Invoice attached successfully");
            btnOpenInvoice.setVisibility(View.VISIBLE);

        } else {

            tvInvoiceStatus.setText("No invoice attached");
            btnOpenInvoice.setVisibility(View.GONE);
        }
    }

    // ================= OPEN INVOICE =================

    private void openInvoice() {

        if (invoiceUri == null || invoiceUri.isEmpty()) {

            Toast.makeText(this,
                    "No invoice attached",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        try {

            Uri uri = Uri.parse(invoiceUri);

            String mimeType = getContentResolver().getType(uri);

            if (mimeType == null) {
                mimeType = "*/*";
            }

            Intent intent = new Intent(Intent.ACTION_VIEW);

            intent.setDataAndType(uri, mimeType);

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            intent.setClipData(
                    ClipData.newUri(
                            getContentResolver(),
                            "Warranty Invoice",
                            uri
                    )
            );

            Intent chooser = Intent.createChooser(
                    intent,
                    "Open Warranty Invoice"
            );

            startActivity(chooser);

        } catch (ActivityNotFoundException e) {

            Toast.makeText(this,
                    "No compatible app found to open this invoice",
                    Toast.LENGTH_LONG).show();

        } catch (SecurityException e) {

            Toast.makeText(this,
                    "File access permission expired. Please attach it again.",
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {

            Toast.makeText(this,
                    "Unable to open invoice",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ================= DELETE WARRANTY =================

    private void confirmDelete() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Warranty")
                .setMessage(
                        "Are you sure you want to delete this warranty?"
                )
                .setPositiveButton("Delete", (dialog, which) -> {

                    databaseHelper.deleteWarranty(warrantyId);

                    Toast.makeText(this,
                            "Warranty deleted",
                            Toast.LENGTH_SHORT).show();

                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ================= REFRESH DETAILS =================

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null && tvProductName != null) {
            loadWarrantyDetails();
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
