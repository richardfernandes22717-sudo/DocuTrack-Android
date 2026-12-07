
package com.richard.docutrack;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DocumentDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "DocuTrack.db";
    private static final int DATABASE_VERSION = 4;

    private final Context appContext;

    public DocumentDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        appContext = context.getApplicationContext();

        // Runs after SQLite has created/upgraded the database.
        ensureLegacyAccountMigrated();
    }

    // =====================================================
    // SESSION / ACCOUNT HELPERS
    // =====================================================

    public long getActiveUserId() {
        SharedPreferences session = appContext.getSharedPreferences(
                "DocuTrackSession",
                Context.MODE_PRIVATE
        );

        return session.getLong("active_user_id", -1);
    }

    public boolean setActiveUserId(long userId) {
        return appContext.getSharedPreferences(
                "DocuTrackSession",
                Context.MODE_PRIVATE
        ).edit().putLong("active_user_id", userId).commit();
    }

    public void clearActiveUser() {
        appContext.getSharedPreferences(
                "DocuTrackSession",
                Context.MODE_PRIVATE
        ).edit().remove("active_user_id").apply();
    }

    // =====================================================
    // USER ACCOUNT METHODS
    // =====================================================

    public long insertUser(
            String name,
            String email,
            String pinHash,
            String pinSalt) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("email", email.trim());
        values.put("pin_hash", pinHash);
        values.put("pin_salt", pinSalt);
        values.put("biometric_enabled", 0);
        values.put("created_at", System.currentTimeMillis());

        return db.insert("users", null, values);
    }

    public Cursor getUserByEmail(String email) {
        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM users WHERE email = ? COLLATE NOCASE",
                new String[]{email.trim()}
        );
    }

    public Cursor getUserById(long userId) {
        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM users WHERE id = ?",
                new String[]{String.valueOf(userId)}
        );
    }

    public int updateUserProfile(
            long userId,
            String name,
            String email) {

        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("email", email.trim());

        return getWritableDatabase().update(
                "users",
                values,
                "id = ?",
                new String[]{String.valueOf(userId)}
        );
    }

    public int updateUserPin(
            long userId,
            String pinHash,
            String pinSalt) {

        ContentValues values = new ContentValues();
        values.put("pin_hash", pinHash);
        values.put("pin_salt", pinSalt);

        return getWritableDatabase().update(
                "users",
                values,
                "id = ?",
                new String[]{String.valueOf(userId)}
        );
    }

    public int updateUserBiometric(
            long userId,
            boolean enabled) {

        ContentValues values = new ContentValues();
        values.put("biometric_enabled", enabled ? 1 : 0);

        return getWritableDatabase().update(
                "users",
                values,
                "id = ?",
                new String[]{String.valueOf(userId)}
        );
    }

    public int deleteUser(long userId) {
        SQLiteDatabase db = getWritableDatabase();

        db.beginTransaction();

        try {
            db.delete(
                    "documents",
                    "user_id = ?",
                    new String[]{String.valueOf(userId)}
            );

            db.delete(
                    "warranties",
                    "user_id = ?",
                    new String[]{String.valueOf(userId)}
            );

            int result = db.delete(
                    "users",
                    "id = ?",
                    new String[]{String.valueOf(userId)}
            );

            db.setTransactionSuccessful();
            return result;

        } finally {
            db.endTransaction();
        }
    }

    // =====================================================
    // DOCUMENT METHODS - ACCOUNT SCOPED
    // =====================================================

    public Cursor getAllDocuments(long userId) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM documents WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)}
        );
    }

    public Cursor getDocumentById(int id, long userId) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM documents WHERE id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    public long insertDocument(
            long userId,
            String title,
            String category,
            String number,
            String issueDate,
            String expiryDate,
            String fileUri) {

        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("title", title);
        values.put("category", category);
        values.put("document_number", number);
        values.put("issue_date", issueDate);
        values.put("expiry_date", expiryDate);
        values.put("file_uri", fileUri);
        values.put("created_at", System.currentTimeMillis());

        return getWritableDatabase().insert(
                "documents", null, values
        );
    }

    public int updateDocument(
            int id,
            long userId,
            String title,
            String category,
            String number,
            String issueDate,
            String expiryDate,
            String fileUri) {

        ContentValues values = new ContentValues();
        values.put("title", title);
        values.put("category", category);
        values.put("document_number", number);
        values.put("issue_date", issueDate);
        values.put("expiry_date", expiryDate);
        values.put("file_uri", fileUri);

        return getWritableDatabase().update(
                "documents",
                values,
                "id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    public int deleteDocument(int id, long userId) {
        return getWritableDatabase().delete(
                "documents",
                "id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    public int updateDocumentAttachment(
            int id,
            long userId,
            String fileUri) {

        ContentValues values = new ContentValues();
        values.put("file_uri", fileUri);

        return getWritableDatabase().update(
                "documents",
                values,
                "id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    // =====================================================
    // WARRANTY METHODS - ACCOUNT SCOPED
    // =====================================================

    public Cursor getAllWarranties(long userId) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM warranties WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)}
        );
    }

    public Cursor getWarrantyById(int id, long userId) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM warranties WHERE id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    public long insertWarranty(
            long userId,
            String productName,
            String brand,
            String purchaseDate,
            double purchasePrice,
            int durationMonths,
            String expiryDate) {

        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("product_name", productName);
        values.put("brand", brand);
        values.put("purchase_date", purchaseDate);
        values.put("purchase_price", purchasePrice);
        values.put("duration_months", durationMonths);
        values.put("expiry_date", expiryDate);
        values.put("created_at", System.currentTimeMillis());

        return getWritableDatabase().insert(
                "warranties", null, values
        );
    }

    public int updateWarranty(
            int id,
            long userId,
            String productName,
            String brand,
            String purchaseDate,
            double purchasePrice,
            int durationMonths,
            String expiryDate) {

        ContentValues values = new ContentValues();
        values.put("product_name", productName);
        values.put("brand", brand);
        values.put("purchase_date", purchaseDate);
        values.put("purchase_price", purchasePrice);
        values.put("duration_months", durationMonths);
        values.put("expiry_date", expiryDate);

        return getWritableDatabase().update(
                "warranties",
                values,
                "id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    public int deleteWarranty(int id, long userId) {
        return getWritableDatabase().delete(
                "warranties",
                "id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    public int updateWarrantyAttachment(
            int id,
            long userId,
            String fileUri) {

        ContentValues values = new ContentValues();
        values.put("file_uri", fileUri);

        return getWritableDatabase().update(
                "warranties",
                values,
                "id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );
    }

    // =====================================================
    // COMPATIBILITY METHODS
    // Existing screens can compile while being converted.
    // These still filter by the active account.
    // =====================================================

    public Cursor getAllDocuments() {
        long userId = getActiveUserId();
        if (userId == -1) return null;
        return getAllDocuments(userId);
    }

    public Cursor getDocumentById(int id) {
        long userId = getActiveUserId();
        if (userId == -1) return null;
        return getDocumentById(id, userId);
    }

    public long insertDocument(
            String title,
            String category,
            String number,
            String issueDate,
            String expiryDate,
            String fileUri) {

        long userId = getActiveUserId();
        if (userId == -1) return -1;

        return insertDocument(
                userId, title, category, number,
                issueDate, expiryDate, fileUri
        );
    }

    public int updateDocument(
            int id,
            String title,
            String category,
            String number,
            String issueDate,
            String expiryDate,
            String fileUri) {

        long userId = getActiveUserId();
        if (userId == -1) return 0;

        return updateDocument(
                id, userId, title, category, number,
                issueDate, expiryDate, fileUri
        );
    }

    public int deleteDocument(int id) {
        long userId = getActiveUserId();
        if (userId == -1) return 0;
        return deleteDocument(id, userId);
    }

    public int updateDocumentAttachment(int id, String fileUri) {
        long userId = getActiveUserId();
        if (userId == -1) return 0;
        return updateDocumentAttachment(id, userId, fileUri);
    }

    public Cursor getAllWarranties() {
        long userId = getActiveUserId();
        if (userId == -1) return null;
        return getAllWarranties(userId);
    }

    public Cursor getWarrantyById(int id) {
        long userId = getActiveUserId();
        if (userId == -1) return null;
        return getWarrantyById(id, userId);
    }

    public long insertWarranty(
            String productName,
            String brand,
            String purchaseDate,
            double purchasePrice,
            int durationMonths,
            String expiryDate) {

        long userId = getActiveUserId();
        if (userId == -1) return -1;

        return insertWarranty(
                userId, productName, brand, purchaseDate,
                purchasePrice, durationMonths, expiryDate
        );
    }

    public int updateWarranty(
            int id,
            String productName,
            String brand,
            String purchaseDate,
            double purchasePrice,
            int durationMonths,
            String expiryDate) {

        long userId = getActiveUserId();
        if (userId == -1) return 0;

        return updateWarranty(
                id, userId, productName, brand, purchaseDate,
                purchasePrice, durationMonths, expiryDate
        );
    }

    public int deleteWarranty(int id) {
        long userId = getActiveUserId();
        if (userId == -1) return 0;
        return deleteWarranty(id, userId);
    }

    public int updateWarrantyAttachment(int id, String fileUri) {
        long userId = getActiveUserId();
        if (userId == -1) return 0;
        return updateWarrantyAttachment(id, userId, fileUri);
    }

    // =====================================================
    // DATABASE CREATION
    // =====================================================

    @Override
    public void onCreate(SQLiteDatabase db) {

        createUsersTable(db);

        db.execSQL(
                "CREATE TABLE documents (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_id INTEGER, " +
                        "title TEXT NOT NULL, " +
                        "category TEXT NOT NULL, " +
                        "document_number TEXT, " +
                        "issue_date TEXT, " +
                        "expiry_date TEXT, " +
                        "file_uri TEXT, " +
                        "created_at INTEGER)"
        );

        db.execSQL(
                "CREATE TABLE warranties (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_id INTEGER, " +
                        "product_name TEXT NOT NULL, " +
                        "brand TEXT, " +
                        "purchase_date TEXT, " +
                        "purchase_price REAL, " +
                        "duration_months INTEGER, " +
                        "expiry_date TEXT, " +
                        "file_uri TEXT, " +
                        "created_at INTEGER)"
        );
    }

    private void createUsersTable(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS users (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "name TEXT NOT NULL, " +
                        "email TEXT UNIQUE COLLATE NOCASE, " +
                        "pin_hash TEXT, " +
                        "pin_salt TEXT, " +
                        "biometric_enabled INTEGER DEFAULT 0, " +
                        "created_at INTEGER)"
        );
    }

    // =====================================================
    // DATABASE UPGRADE
    // =====================================================

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        if (oldVersion < 2) {
            db.execSQL(
                    "CREATE TABLE IF NOT EXISTS warranties (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "product_name TEXT NOT NULL, " +
                            "brand TEXT, " +
                            "purchase_date TEXT, " +
                            "purchase_price REAL, " +
                            "duration_months INTEGER, " +
                            "expiry_date TEXT, " +
                            "file_uri TEXT, " +
                            "created_at INTEGER)"
            );
        }

        if (oldVersion < 3) {
            if (!hasColumn(db, "warranties", "file_uri")) {
                db.execSQL(
                        "ALTER TABLE warranties ADD COLUMN file_uri TEXT"
                );
            }
        }

        if (oldVersion < 4) {

            createUsersTable(db);

            if (!hasColumn(db, "documents", "user_id")) {
                db.execSQL(
                        "ALTER TABLE documents ADD COLUMN user_id INTEGER"
                );
            }

            if (!hasColumn(db, "warranties", "user_id")) {
                db.execSQL(
                        "ALTER TABLE warranties ADD COLUMN user_id INTEGER"
                );
            }
        }
    }

    // =====================================================
    // LEGACY ACCOUNT MIGRATION
    // =====================================================

    private void ensureLegacyAccountMigrated() {

        SharedPreferences migrationPrefs =
                appContext.getSharedPreferences(
                        "DocuTrackMigration",
                        Context.MODE_PRIVATE
                );

        if (migrationPrefs.getBoolean("legacy_migrated", false)) {
            return;
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();

        try {

            SharedPreferences profile =
                    appContext.getSharedPreferences(
                            "DocuTrackProfile",
                            Context.MODE_PRIVATE
                    );

            SharedPreferences security =
                    appContext.getSharedPreferences(
                            "DocuTrackSecurity",
                            Context.MODE_PRIVATE
                    );

            String name = profile.getString(
                    "user_name",
                    security.getString("profile_name", "")
            );

            String email = profile.getString(
                    "user_email",
                    security.getString("profile_email", "")
            );

            String pinHash = security.getString("pin_hash", null);
            String pinSalt = security.getString("pin_salt", null);

            boolean biometric = security.getBoolean(
                    "biometric_enabled", false
            );

            Cursor userCursor = db.rawQuery(
                    "SELECT id FROM users ORDER BY id LIMIT 1",
                    null
            );

            long userId = -1;

            try {
                if (userCursor.moveToFirst()) {
                    userId = userCursor.getLong(0);
                }
            } finally {
                userCursor.close();
            }

            Cursor recordCursor = db.rawQuery(
                    "SELECT " +
                            "(SELECT COUNT(*) FROM documents) + " +
                            "(SELECT COUNT(*) FROM warranties)",
                    null
            );

            boolean hasExistingRecords = false;

            try {
                if (recordCursor.moveToFirst()) {
                    hasExistingRecords = recordCursor.getInt(0) > 0;
                }
            } finally {
                recordCursor.close();
            }

            boolean hasLegacyProfile =
                    (name != null && !name.trim().isEmpty()) ||
                            (email != null && !email.trim().isEmpty()) ||
                            (pinHash != null && !pinHash.isEmpty());

            // Do not create a dummy account on a fresh installation.
            if (userId == -1 &&
                    (hasLegacyProfile || hasExistingRecords)) {

                ContentValues values = new ContentValues();

                values.put(
                        "name",
                        name == null || name.trim().isEmpty()
                                ? "Existing User" : name.trim()
                );

                if (email != null && !email.trim().isEmpty()) {
                    values.put("email", email.trim());
                }

                values.put("pin_hash", pinHash);
                values.put("pin_salt", pinSalt);
                values.put("biometric_enabled", biometric ? 1 : 0);
                values.put("created_at", System.currentTimeMillis());

                userId = db.insertOrThrow("users", null, values);
            }

            if (userId != -1) {

                ContentValues ownership = new ContentValues();
                ownership.put("user_id", userId);

                db.update(
                        "documents",
                        ownership,
                        "user_id IS NULL",
                        null
                );

                db.update(
                        "warranties",
                        ownership,
                        "user_id IS NULL",
                        null
                );

                SharedPreferences session =
                        appContext.getSharedPreferences(
                                "DocuTrackSession",
                                Context.MODE_PRIVATE
                        );

                if (session.getLong("active_user_id", -1) == -1) {
                    session.edit()
                            .putLong("active_user_id", userId)
                            .commit();
                }
            }

            db.setTransactionSuccessful();

            migrationPrefs.edit()
                    .putBoolean("legacy_migrated", true)
                    .commit();

        } finally {
            db.endTransaction();
        }
    }

    // =====================================================
    // COLUMN CHECK
    // =====================================================

    private boolean hasColumn(
            SQLiteDatabase db,
            String tableName,
            String columnName) {

        Cursor cursor = db.rawQuery(
                "PRAGMA table_info(" + tableName + ")",
                null
        );

        try {
            int nameIndex = cursor.getColumnIndexOrThrow("name");

            while (cursor.moveToNext()) {
                if (columnName.equalsIgnoreCase(
                        cursor.getString(nameIndex))) {
                    return true;
                }
            }

            return false;

        } finally {
            cursor.close();
        }
    }
}
