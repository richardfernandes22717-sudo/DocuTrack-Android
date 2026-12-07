package com.richard.docutrack;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.database.Cursor;
public class SplashActivity extends Activity {
    private boolean navigationStarted = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_splash);

        LinearLayout splashLayout = findViewById(R.id.splashRoot);

        splashLayout.setAlpha(0f);

        splashLayout.animate()
                .alpha(1f)
                .setDuration(1000)
                .start();

        splashLayout.postDelayed(this::navigateUser, 2500);
    }

    private void navigateUser() {

        if (navigationStarted || isFinishing()) {
            return;
        }

        navigationStarted = true;

        DocumentDatabaseHelper helper =
                new DocumentDatabaseHelper(this);

        long activeUserId = helper.getActiveUserId();

        Intent intent;

        try {

            // Check whether any account exists.
            Cursor cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT COUNT(*) FROM users",
                    null
            );

            int accountCount = 0;

            try {
                if (cursor.moveToFirst()) {
                    accountCount = cursor.getInt(0);
                }
            } finally {
                cursor.close();
            }

            if (accountCount == 0) {

                intent = new Intent(
                        SplashActivity.this,
                        WelcomeActivity.class
                );

            } else {

                // Require account selection/login at every app launch.
                helper.clearActiveUser();

                intent = new Intent(
                        SplashActivity.this,
                        LoginActivity.class
                );
            }

        } finally {
            helper.close();
        }

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
