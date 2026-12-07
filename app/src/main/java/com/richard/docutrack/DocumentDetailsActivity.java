
package com.richard.docutrack;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class DocumentDetailsActivity extends AppCompatActivity {

    private DocumentDatabaseHelper databaseHelper;
    private int documentId = -1;
    private String currentFileUri;

    private ActivityResultLauncher<String[]> attachmentPicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        attachmentPicker = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        saveAttachment(uri);
                    }
                }
        );

        setContentView(R.layout.activity_document_details);

        databaseHelper = new DocumentDatabaseHelper(this);

        documentId = getIntent().getIntExtra("document_id", -1);

        if (documentId == -1) {
            Toast.makeText(this, "Document not found",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        findViewById(R.id.btnEditDocument).setOnClickListener(v -> {
            Intent intent = new Intent(
                    DocumentDetailsActivity.this,
                    AddDocumentActivity.class
            );
            intent.putExtra("document_id", documentId);
            startActivity(intent);
            finish();
        });

        findViewById(R.id.btnDeleteDocument).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete Document?")
                    .setMessage("Are you sure you want to permanently delete this document?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        int result = databaseHelper.deleteDocument(documentId);

                        if (result > 0) {
                            Toast.makeText(this,
                                    "Document deleted successfully!",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(this,
                                    "Unable to delete document",
                                    Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        findViewById(R.id.btnAttachDocument).setOnClickListener(v ->
                attachmentPicker.launch(new String[]{
                        "application/pdf",
                        "image/*"
                })
        );

        findViewById(R.id.btnOpenDocument).setOnClickListener(v ->
                openAttachment()
        );

        displayDocument();
    }

    private void displayDocument() {
        Cursor cursor = databaseHelper.getDocumentById(documentId);

        if (cursor == null) {
            Toast.makeText(this, "Unable to load document",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            if (cursor.moveToFirst()) {

                String title = cursor.getString(
                        cursor.getColumnIndexOrThrow("title"));

                String category = cursor.getString(
                        cursor.getColumnIndexOrThrow("category"));

                String number = cursor.getString(
                        cursor.getColumnIndexOrThrow("document_number"));

                String issueDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("issue_date"));

                String expiryDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date"));

                currentFileUri = cursor.getString(
                        cursor.getColumnIndexOrThrow("file_uri"));

                ((TextView) findViewById(R.id.tvDetailTitle))
                        .setText(valueOrDefault(title));

                ((TextView) findViewById(R.id.tvDetailCategory))
                        .setText(valueOrDefault(category));

                ((TextView) findViewById(R.id.tvDetailNumber))
                        .setText(valueOrDefault(number));

                ((TextView) findViewById(R.id.tvDetailIssueDate))
                        .setText(valueOrDefault(issueDate));

                ((TextView) findViewById(R.id.tvDetailExpiryDate))
                        .setText(valueOrDefault(expiryDate));

                updateAttachmentUI();

            } else {
                Toast.makeText(this, "Document not found",
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        } finally {
            cursor.close();
        }
    }

    // Save or replace document attachment
    private void saveAttachment(Uri uri) {

        try {
            getContentResolver().takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (SecurityException e) {
            // Continue with the current URI permission.
        }

        int result = databaseHelper.updateDocumentAttachment(
                documentId,
                uri.toString()
        );

        if (result > 0) {
            currentFileUri = uri.toString();
            updateAttachmentUI();

            Toast.makeText(this, "Attachment saved successfully!",
                    Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Unable to save attachment",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void updateAttachmentUI() {

        TextView attachmentStatus =
                findViewById(R.id.tvDetailAttachment);

        Button openButton = findViewById(R.id.btnOpenDocument);
        Button attachButton = findViewById(R.id.btnAttachDocument);

        boolean hasAttachment =
                currentFileUri != null && !currentFileUri.isEmpty();

        attachmentStatus.setText(
                hasAttachment
                        ? "Attachment available ✓"
                        : "No attachment added"
        );

        openButton.setVisibility(hasAttachment
                ? android.view.View.VISIBLE
                : android.view.View.GONE);

        attachButton.setText(hasAttachment
                ? "Replace Attachment"
                : "Attach Document");
    }

    private void openAttachment() {

        if (currentFileUri == null || currentFileUri.isEmpty()) {
            Toast.makeText(this, "No attachment available",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Uri uri = Uri.parse(currentFileUri);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, getContentResolver().getType(uri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(intent);

        } catch (Exception e) {
            Toast.makeText(this, "Unable to open attachment",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String valueOrDefault(String value) {
        return value == null || value.isEmpty()
                ? "Not provided" : value;
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null && documentId != -1) {
            displayDocument();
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
