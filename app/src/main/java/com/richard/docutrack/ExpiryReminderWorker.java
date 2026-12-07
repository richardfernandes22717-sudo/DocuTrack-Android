
package com.richard.docutrack;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class ExpiryReminderWorker extends Worker {

    private static final String CHANNEL_ID = "doctrack_expiry_channel";

    public ExpiryReminderWorker(
            Context context,
            WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @Override
    public Result doWork() {

        String type = getInputData().getString("type");
        int recordId = getInputData().getInt("record_id", -1);
        String expectedExpiry = getInputData().getString("expiry_date");
        int daysLeft = getInputData().getInt("days_left", -1);

        if (type == null || recordId == -1 || expectedExpiry == null) {
            return Result.failure();
        }

        DocumentDatabaseHelper helper =
                new DocumentDatabaseHelper(getApplicationContext());

        String recordName = null;
        boolean recordValid = false;

        try {
            Cursor cursor;

            if ("document".equals(type)) {
                cursor = helper.getDocumentById(recordId);
            } else if ("warranty".equals(type)) {
                cursor = helper.getWarrantyById(recordId);
            } else {
                return Result.failure();
            }

            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        String currentExpiry = cursor.getString(
                                cursor.getColumnIndexOrThrow("expiry_date"));

                        String nameColumn = "document".equals(type)
                                ? "title" : "product_name";

                        recordName = cursor.getString(
                                cursor.getColumnIndexOrThrow(nameColumn));

                        recordValid = expectedExpiry.equals(currentExpiry);
                    }
                } finally {
                    cursor.close();
                }
            }
        } finally {
            helper.close();
        }

        // Do not notify if the record was deleted or its date changed.
        if (!recordValid) {
            return Result.success();
        }

        createNotificationChannel();

        String message;

        if (daysLeft == 30) {
            message = recordName + " expires in 30 days.";
        } else if (daysLeft == 7) {
            message = recordName + " expires in 7 days.";
        } else {
            message = recordName + " expires today!";
        }

        Intent intent = new Intent(
                getApplicationContext(),
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent pendingIntent = PendingIntent.getActivity(
                getApplicationContext(),
                recordId + daysLeft + ("document".equals(type) ? 10000 : 20000),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        int notificationId = Math.abs(
                (type + recordId + daysLeft).hashCode()
        );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        getApplicationContext(),
                        CHANNEL_ID
                )
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("DocuTrack Expiry Reminder")
                        .setContentText(message)
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText(message))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .setContentIntent(pendingIntent);

        try {
            NotificationManagerCompat.from(getApplicationContext())
                    .notify(notificationId, builder.build());
        } catch (SecurityException e) {
            // Notification permission may not have been granted.
        }

        return Result.success();
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Expiry Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
            );

            channel.setDescription(
                    "Reminders for expiring documents and warranties"
            );

            NotificationManager manager =
                    getApplicationContext().getSystemService(
                            NotificationManager.class
                    );

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
