
package com.richard.docutrack;

import android.content.Context;
import android.database.Cursor;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class ExpiryReminderScheduler {

    private static final int[] REMINDER_DAYS = {30, 7, 0};

    public static void scheduleAll(Context context) {

        DocumentDatabaseHelper helper =
                new DocumentDatabaseHelper(context);

        try {
            scheduleDocuments(context, helper);
            scheduleWarranties(context, helper);
        } finally {
            helper.close();
        }
    }

    private static void scheduleDocuments(
            Context context,
            DocumentDatabaseHelper helper) {

        Cursor cursor = helper.getAllDocuments();

        if (cursor == null) return;

        try {
            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id"));

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("title"));

                String expiryDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date"));

                scheduleRecord(
                        context, "document", id, name, expiryDate
                );
            }
        } finally {
            cursor.close();
        }
    }

    private static void scheduleWarranties(
            Context context,
            DocumentDatabaseHelper helper) {

        Cursor cursor = helper.getAllWarranties();

        if (cursor == null) return;

        try {
            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id"));

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("product_name"));

                String expiryDate = cursor.getString(
                        cursor.getColumnIndexOrThrow("expiry_date"));

                scheduleRecord(
                        context, "warranty", id, name, expiryDate
                );
            }
        } finally {
            cursor.close();
        }
    }

    private static void scheduleRecord(
            Context context,
            String type,
            int id,
            String name,
            String expiryDate) {

        if (expiryDate == null || expiryDate.trim().isEmpty()) {
            return;
        }

        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US
        );
        format.setLenient(false);

        try {
            Date expiry = format.parse(expiryDate);

            if (expiry == null) return;

            Calendar expiryCalendar = Calendar.getInstance();
            expiryCalendar.setTime(expiry);
            expiryCalendar.set(
                    Calendar.HOUR_OF_DAY, 9
            );
            expiryCalendar.set(Calendar.MINUTE, 0);
            expiryCalendar.set(Calendar.SECOND, 0);
            expiryCalendar.set(Calendar.MILLISECOND, 0);

            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            if (expiryCalendar.before(today)) {
                return;
            }

            for (int days : REMINDER_DAYS) {

                Calendar reminderTime =
                        (Calendar) expiryCalendar.clone();

                reminderTime.add(Calendar.DAY_OF_YEAR, -days);

                // Skip reminders whose scheduled date has passed.
                if (reminderTime.getTimeInMillis()
                        <= System.currentTimeMillis()) {

                    // If it expires today, send the reminder soon.
                    if (days == 0 &&
                            expiryCalendar.get(Calendar.YEAR) ==
                                    today.get(Calendar.YEAR) &&
                            expiryCalendar.get(Calendar.DAY_OF_YEAR) ==
                                    today.get(Calendar.DAY_OF_YEAR)) {

                        reminderTime.setTimeInMillis(
                                System.currentTimeMillis() + 15000
                        );
                    } else {
                        continue;
                    }
                }

                long delay = Math.max(
                        0,
                        reminderTime.getTimeInMillis()
                                - System.currentTimeMillis()
                );

                Data input = new Data.Builder()
                        .putString("type", type)
                        .putInt("record_id", id)
                        .putString("record_name", name)
                        .putString("expiry_date", expiryDate)
                        .putInt("days_left", days)
                        .build();

                OneTimeWorkRequest request =
                        new OneTimeWorkRequest.Builder(
                                ExpiryReminderWorker.class
                        )
                                .setInputData(input)
                                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                                .build();

                String uniqueName = "expiry_" + type + "_"
                        + id + "_" + days;

                WorkManager.getInstance(context).enqueueUniqueWork(
                        uniqueName,
                        ExistingWorkPolicy.REPLACE,
                        request
                );
            }

        } catch (Exception e) {
            // Ignore invalid or incorrectly formatted expiry dates.
        }
    }
}
