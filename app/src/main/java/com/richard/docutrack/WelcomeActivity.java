
package com.richard.docutrack;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

public class WelcomeActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_welcome);

        Button getStarted = findViewById(R.id.btnGetStarted);

        getStarted.setOnClickListener(v -> {

            Intent intent = new Intent(
                    WelcomeActivity.this,
                    ProfileSetupActivity.class
            );

            startActivity(intent);
            finish();
        });
    }
}
