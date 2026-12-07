
package com.richard.docutrack;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

import android.database.Cursor;
public class AddDocumentActivity extends AppCompatActivity {

    private EditText etTitle, etNumber, etIssueDate, etExpiryDate;
    private Spinner spCategory;
    private TextView tvFileName;

    private String selectedFileUri = null;

    private static final int PICK_FILE = 100;

    private DocumentDatabaseHelper databaseHelper;
    private int documentId = -1;

    private void loadDocumentForEditing() {

        Cursor cursor = databaseHelper.getDocumentById(documentId);

        if (cursor != null) {

            if (cursor.moveToFirst()) {

                etTitle.setText(cursor.getString(
                        cursor.getColumnIndexOrThrow("title")));

                String category = cursor.getString(
                        cursor.getColumnIndexOrThrow("category"));

                for (int i = 0; i < spCategory.getCount(); i++) {
                    if (spCategory.getItemAtPosition(i)
                            .toString().equals(category)) {
                        spCategory.setSelection(i);
                        break;
                    }
                }

                etNumber.setText(cursor.getString(
                        cursor.getColumnIndexOrThrow("document_number")));

                etIssueDate.setText(cursor.getString(
                        cursor.getColumnIndexOrThrow("issue_date")));

                etExpiryDate.setText(cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date")));

                selectedFileUri = cursor.getString(
                        cursor.getColumnIndexOrThrow("file_uri"));

                if (selectedFileUri != null && !selectedFileUri.isEmpty()) {
                    tvFileName.setText("Existing attachment available ✓");
                }
            }

            cursor.close();
        }
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_document);

        databaseHelper = new DocumentDatabaseHelper(this);

        etTitle = findViewById(R.id.etTitle);
        etNumber = findViewById(R.id.etNumber);
        etIssueDate = findViewById(R.id.etIssueDate);
        etExpiryDate = findViewById(R.id.etExpiryDate);

        spCategory = findViewById(R.id.spCategory);
        tvFileName = findViewById(R.id.tvFileName);

        Button btnChooseFile = findViewById(R.id.btnChooseFile);
        Button btnSaveDocument = findViewById(R.id.btnSaveDocument);

        String[] categories = {
                "Identity",
                "Education",
                "Finance",
                "Vehicle",
                "Personal",
                "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                categories
        );

        spCategory.setAdapter(adapter);
        documentId = getIntent().getIntExtra("document_id", -1);

        if (documentId != -1) {
            loadDocumentForEditing();
            btnSaveDocument.setText("Update Document");
        }

        etIssueDate.setOnClickListener(v -> selectDate(etIssueDate));
        etExpiryDate.setOnClickListener(v -> selectDate(etExpiryDate));

        btnChooseFile.setOnClickListener(v -> openFilePicker());

        btnSaveDocument.setOnClickListener(v -> saveDocument());
    }

    private void selectDate(EditText field) {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    String date = String.format(
                            java.util.Locale.US,
                            "%04d-%02d-%02d",
                            year, month + 1, day
                    );

                    field.setText(date);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        dialog.show();
    }

    private void openFilePicker() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        intent.putExtra(
                Intent.EXTRA_MIME_TYPES,
                new String[]{"application/pdf", "image/*"}
        );

        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        startActivityForResult(intent, PICK_FILE);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_FILE &&
                resultCode == RESULT_OK &&
                data != null) {

            Uri uri = data.getData();

            if (uri != null) {

                try {
                    int takeFlags = data.getFlags()
                            & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

                    if ((takeFlags & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
                        getContentResolver().takePersistableUriPermission(
                                uri,
                                takeFlags
                        );
                    }

                } catch (SecurityException e) {
                    Toast.makeText(
                            this,
                            "File permission could not be retained",
                            Toast.LENGTH_SHORT
                    ).show();
                }

                selectedFileUri = uri.toString();

                tvFileName.setText("Attachment selected ✓");
            }
        }
    }


    private void saveDocument() {

        String title = etTitle.getText().toString().trim();
        String number = etNumber.getText().toString().trim();

        String issueDate = etIssueDate.getText().toString().trim();
        String expiryDate = etExpiryDate.getText().toString().trim();

        String category = spCategory.getSelectedItem().toString();

        if (title.isEmpty()) {
            etTitle.setError("Enter document name");
            etTitle.requestFocus();
            return;
        }

        if (!issueDate.isEmpty() && !expiryDate.isEmpty()
                && expiryDate.compareTo(issueDate) < 0) {
            etExpiryDate.setError("Expiry date cannot be before issue date");
            return;
        }

        long result;

        if (documentId == -1) {

            result = databaseHelper.insertDocument(
                    title, category, number,
                    issueDate, expiryDate, selectedFileUri
            );

        } else {

            result = databaseHelper.updateDocument(
                    documentId, title, category, number,
                    issueDate, expiryDate, selectedFileUri
            );
        }

        if (result != -1) {

            Toast.makeText(
                    this,
                    "Document saved successfully!",
                    Toast.LENGTH_SHORT
            ).show();

            finish();

        } else {
            Toast.makeText(
                    this,
                    "Unable to save document",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onDestroy() {
        databaseHelper.close();
        super.onDestroy();
    }
}
