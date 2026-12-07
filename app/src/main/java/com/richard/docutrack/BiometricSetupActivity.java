
package com.richard.docutrack;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

public class BiometricSetupActivity extends AppCompatActivity {

    private SharedPreferences preferences;

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    private boolean isUnlockMode;

    private Button btnEnable;
    private Button btnSkip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_biometric_setup);

        preferences = getSharedPreferences(
                "DocuTrackSecurity",
                MODE_PRIVATE
        );

        btnEnable = findViewById(R.id.btnEnableFingerprint);
        btnSkip = findViewById(R.id.btnSkipFingerprint);

        // Determine whether this is setup or returning-user authentication
        isUnlockMode = "unlock".equals(
                getIntent().getStringExtra("mode")
        );

        configureScreen();
        setupBiometricPrompt();

        btnEnable.setOnClickListener(v -> authenticateFingerprint());

        btnSkip.setOnClickListener(v -> {

            if (isUnlockMode) {
                openPinScreen();
            } else {
                preferences.edit()
                        .putBoolean("biometric_enabled", false)
                        .apply();

                openDashboard();
            }
        });

        // Automatically open the fingerprint prompt for returning users
        if (isUnlockMode) {
            btnEnable.post(this::authenticateFingerprint);
        }
    }

    private void configureScreen() {

        if (isUnlockMode) {

            btnEnable.setText("Try Fingerprint Again");
            btnSkip.setText("Use PIN Instead");

        } else {

            btnEnable.setText("Enable Fingerprint");
            btnSkip.setText("Skip for Now");
        }
    }

    private void setupBiometricPrompt() {

        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(
                this,
                executor,
                new BiometricPrompt.AuthenticationCallback() {

                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {

                        super.onAuthenticationSucceeded(result);

                        if (!isUnlockMode) {

                            preferences.edit()
                                    .putBoolean("biometric_enabled", true)
                                    .apply();

                            Toast.makeText(
                                    BiometricSetupActivity.this,
                                    "Fingerprint enabled successfully!",
                                    Toast.LENGTH_SHORT
                            ).show();
                        } else {

                            Toast.makeText(
                                    BiometricSetupActivity.this,
                                    "DocuTrack unlocked!",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        openDashboard();
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode,
                            CharSequence errString) {

                        super.onAuthenticationError(errorCode, errString);

                        // In unlock mode, the negative button means PIN fallback
                        if (isUnlockMode &&
                                errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {

                            openPinScreen();
                            return;
                        }

                        Toast.makeText(
                                BiometricSetupActivity.this,
                                errString,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onAuthenticationFailed() {

                        super.onAuthenticationFailed();

                        Toast.makeText(
                                BiometricSetupActivity.this,
                                "Fingerprint not recognised. Try again.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        BiometricPrompt.PromptInfo.Builder builder =
                new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Secure DocuTrack")
                        .setSubtitle(
                                isUnlockMode
                                        ? "Verify your fingerprint to unlock"
                                        : "Verify your fingerprint to enable security"
                        );

        if (isUnlockMode) {
            builder.setNegativeButtonText("Use PIN");
        } else {
            builder.setNegativeButtonText("Cancel");
        }

        promptInfo = builder.build();
    }

    private void authenticateFingerprint() {

        BiometricManager manager = BiometricManager.from(this);

        int result = manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
        );

        if (result == BiometricManager.BIOMETRIC_SUCCESS) {

            biometricPrompt.authenticate(promptInfo);

        } else if (result ==
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {

            Toast.makeText(
                    this,
                    "No fingerprint is registered on this device.",
                    Toast.LENGTH_LONG
            ).show();

            if (isUnlockMode) {
                openPinScreen();
            } else {
                startActivity(
                        new Intent(Settings.ACTION_SECURITY_SETTINGS)
                );
            }

        } else {

            Toast.makeText(
                    this,
                    "Fingerprint authentication is unavailable.",
                    Toast.LENGTH_LONG
            ).show();

            if (isUnlockMode) {
                openPinScreen();
            }
        }
    }

    private void openPinScreen() {

        Intent intent = new Intent(
                BiometricSetupActivity.this,
                PinSetupActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void openDashboard() {

        Intent intent = new Intent(
                BiometricSetupActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
