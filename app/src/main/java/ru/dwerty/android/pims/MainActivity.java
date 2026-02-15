package ru.dwerty.android.pims;

import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import rikka.shizuku.Shizuku;

/**
 * Author: Dmitry Goncharov
 * Date: 01.05.2025
 */
public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private static final String SR_INFO_DIALOG = "sr_info_dialog";

    private InfoDialog infoDialog;

    private final Shizuku.OnRequestPermissionResultListener onRequestPermissionsResult = this::onRequestPermissionsResult;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // Call before the view is accessed in setContentView
        getTheme().applyStyle(R.style.OptOutEdgeToEdgeEnforcement, false);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        final Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        final ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.app_name);
        }

        addOnBackPressedCallback();

        Shizuku.addRequestPermissionResultListener(onRequestPermissionsResult);
        switch (ShizukuPermission.checkPermission()) {
            case GRANTED -> {
                Log.i(TAG, "Shizuku granted");
                prepareSubscription();
            }
            case NOT_GRANTED -> Log.i(TAG, "Shizuku not granted");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Shizuku.removeRequestPermissionResultListener(onRequestPermissionsResult);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (infoDialog != null && infoDialog.isShowing()) {
            outState.putBoolean(SR_INFO_DIALOG, true);
            infoDialog.dismiss();
        }
    }

    @Override
    protected void onRestoreInstanceState(@NonNull final Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        if (savedInstanceState.getBoolean(SR_INFO_DIALOG)) {
            showInfoDialog();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_activity_menu, menu);
        return true;
    }

    @SuppressLint("NonConstantResourceId")
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_item_info) {
            showInfoDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void addOnBackPressedCallback() {
        getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Log.i(TAG, "Handle on back pressed");
                remove();
                finish();
            }
        });
    }

    private void onRequestPermissionsResult(int requestCode, int grantResult) {
        if (requestCode == ShizukuPermission.REQUEST_CODE && grantResult == PackageManager.PERMISSION_GRANTED) {
            Log.i(TAG, "Shizuku granted");
            prepareSubscription();
        } else {
            Log.i(TAG, "Shizuku not granted");
        }
    }

    @SuppressLint("UseSwitchCompatOrMaterialCode")
    private void prepareSubscription() {
        Log.i(TAG, "Prepare subscription");
        final TextView infoView = findViewById(R.id.infoView);

        final Telephony telephony = new Telephony();
        telephony.subscriptionInfo().ifPresentOrElse(subscription -> {
            infoView.setText(getString(R.string.display_name_number, subscription.getDisplayName(), subscription.getNumber()));

            final View view = findViewById(R.id.subscription);
            view.setVisibility(View.VISIBLE);

            final TextView volteSupportedView = view.findViewById(R.id.volteSupportedView);
            telephony.isVoLteSupported().ifPresentOrElse(supported -> {
                if (supported) {
                    volteSupportedView.setText(R.string.volte_supported);

                    final Switch voLteBtn = view.findViewById(R.id.voLteBtn);
                    telephony.isVoLteAvailable(subscription.getSubscriptionId()).ifPresentOrElse(enabled -> {
                        voLteBtn.setChecked(enabled);
                        voLteBtn.setOnCheckedChangeListener((buttonView, isChecked) -> {
                            if (telephony.switchVoLte(subscription.getSubscriptionId(), isChecked)) {
                                if (telephony.resetIms(subscription.getSimSlotIndex())) {
                                    Log.i(TAG, "Successfully switching VoLTE");
                                } else {
                                    Toast.makeText(MainActivity.this, R.string.reset_ims_error, Toast.LENGTH_LONG).show();
                                }
                            } else if (telephony.switchVoLteViaInstrumentation(this, subscription.getSubscriptionId(), isChecked)) {
                                Log.i(TAG, "Successfully switching VoLTE via instrumentation");
                            } else {
                                Toast.makeText(MainActivity.this, R.string.switch_volte_error, Toast.LENGTH_LONG).show();
                            }
                        });
                    }, () -> {
                        voLteBtn.setEnabled(false);
                        voLteBtn.setText(R.string.volte_availability_info_error);
                    });
                } else {
                    volteSupportedView.setText(R.string.volte_not_supported);
                }
            }, () -> volteSupportedView.setText(R.string.volte_support_info_error));

            final TextView vowifiSupportedView = view.findViewById(R.id.vowifiSupportedView);
            telephony.isVoWiFiSupported().ifPresentOrElse(supported -> {
                if (supported) {
                    vowifiSupportedView.setText(R.string.vowifi_supported);

                    final Switch voWiFiBtn = view.findViewById(R.id.voWiFiBtn);
                    telephony.isVoWiFiAvailable(subscription.getSubscriptionId()).ifPresentOrElse(enabled -> {
                        voWiFiBtn.setChecked(enabled);
                        voWiFiBtn.setOnCheckedChangeListener((buttonView, isChecked) -> {
                            if (telephony.switchVoWiFi(subscription.getSubscriptionId(), isChecked)) {
                                if (telephony.resetIms(subscription.getSimSlotIndex())) {
                                    Log.i(TAG, "Successfully switching VoWiFi");
                                } else {
                                    Toast.makeText(MainActivity.this, R.string.reset_ims_error, Toast.LENGTH_LONG).show();
                                }
                            } else if (telephony.switchVoWiFiViaInstrumentation(this, subscription.getSubscriptionId(), isChecked)) {
                                Log.i(TAG, "Successfully switching VoWiFi via instrumentation");
                            } else {
                                Toast.makeText(MainActivity.this, R.string.switch_vowifi_error, Toast.LENGTH_LONG).show();
                            }
                        });
                    }, () -> {
                        voWiFiBtn.setEnabled(false);
                        voWiFiBtn.setText(R.string.vowifi_availability_info_error);
                    });
                } else {
                    vowifiSupportedView.setText(R.string.vowifi_not_supported);
                }
            }, () -> vowifiSupportedView.setText(R.string.vowifi_support_info_error));
        }, () -> infoView.setText(R.string.subscription_info_error));
    }

    private void showInfoDialog() {
        infoDialog = new InfoDialog(this);
        infoDialog.show();
    }
}