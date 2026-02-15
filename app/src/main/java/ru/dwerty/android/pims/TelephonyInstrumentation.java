package ru.dwerty.android.pims;

import android.app.Instrumentation;
import android.os.Bundle;
import android.telephony.CarrierConfigManager;
import android.util.Log;

import java.util.Objects;

public class TelephonyInstrumentation extends Instrumentation {
    private static final String TAG = "TelephonyInstrumentation";

    public static final String SUB_ID = "sub_id";
    public static final String CONF_KEY = "conf_key";
    public static final String CONF_VALUE = "conf_value";

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);

        Log.i(TAG, "onCreate, arguments: " + arguments);

        Objects.requireNonNull(arguments);

        final int subId = arguments.getInt(SUB_ID);
        final String key = Objects.requireNonNull(arguments.getString(CONF_KEY));
        final boolean value = arguments.getBoolean(CONF_VALUE);
        final Telephony telephony = new Telephony();

        try {
            telephony.startDelegateShellPermissionIdentity();
            telephony.overrideConfig(getContext().getSystemService(CarrierConfigManager.class), subId, key, value);
            telephony.resetIms(subId);
            telephony.stopDelegateShellPermissionIdentity();
        } finally {
            finish(0, new Bundle());
        }
    }
}
