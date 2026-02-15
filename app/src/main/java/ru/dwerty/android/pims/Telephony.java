package ru.dwerty.android.pims;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;
import android.os.PersistableBundle;
import android.system.Os;
import android.telephony.CarrierConfigManager;
import android.telephony.SubscriptionInfo;
import android.util.Log;

import androidx.annotation.NonNull;

import org.lsposed.hiddenapibypass.HiddenApiBypass;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import rikka.shizuku.ShizukuBinderWrapper;

/**
 * Author: Dmitry Goncharov
 * Date: 08.05.2025
 */
public class Telephony {
    private static final String TAG = "Telephony";

    private final Map<String, IInterface> interfaces = new HashMap<>();

    static {
        HiddenApiBypass.addHiddenApiExemptions("L");
        HiddenApiBypass.addHiddenApiExemptions("I");
    }

    @SuppressLint("DiscouragedApi")
    public Optional<Boolean> isVoLteSupported() {
        Log.i(TAG, "Is VoLTE supported by the device");
        try {
            final Resources res = Resources.getSystem();
            return Optional.of(res.getBoolean(res.getIdentifier("config_device_volte_available", "bool", "android")));
        } catch (Throwable e) {
            Log.e(TAG, "Error getting VoLTE support info by the device");
            return Optional.empty();
        }
    }

    @SuppressLint("DiscouragedApi")
    public Optional<Boolean> isVoWiFiSupported() {
        Log.i(TAG, "Is VoWiFi supported by the device");
        try {
            final Resources res = Resources.getSystem();
            return Optional.of(res.getBoolean(res.getIdentifier("config_device_wfc_ims_available", "bool", "android")));
        } catch (Throwable e) {
            Log.e(TAG, "Error getting VoWiFi support info by the device");
            return Optional.empty();
        }
    }

    public Optional<SubscriptionInfo> subscriptionInfo() {
        Log.i(TAG, "Getting subscription info");
        try {
            Method getActiveSubscriptionInfoMethod = getIsubStubClass().getMethod("getActiveSubscriptionInfo", int.class, String.class, String.class);
            getActiveSubscriptionInfoMethod.setAccessible(true);
            return Optional.ofNullable((SubscriptionInfo) getActiveSubscriptionInfoMethod.invoke(sub(), subscriptionId(), packageName(), null));
        } catch (Throwable e) {
            Log.e(TAG, "Error getting subscription info", e);
            return Optional.empty();
        }
    }

    public Optional<Boolean> isVoLteAvailable(int subscriptionId) {
        Log.i(TAG, "Is VoLTE available, subscriptionId=" + subscriptionId);
        try {
            return Optional.of(carrierConfigValue(subscriptionId, CarrierConfigManager.KEY_CARRIER_VOLTE_AVAILABLE_BOOL));
        } catch (Throwable e) {
            Log.e(TAG, "Error getting VoLTE availability info by carrier");
            return Optional.empty();
        }
    }

    public boolean switchVoLte(int subscriptionId, boolean value) {
        Log.i(TAG, "Toggle VoLTE, subscriptionId=" + subscriptionId + ", value=" + value);
        return updateCarrierConfigValue(subscriptionId, CarrierConfigManager.KEY_CARRIER_VOLTE_AVAILABLE_BOOL, value);
    }

    public Optional<Boolean> isVoWiFiAvailable(int subscriptionId) {
        Log.i(TAG, "Is VoWiFi available, subscriptionId=" + subscriptionId);
        try {
            return Optional.of(carrierConfigValue(subscriptionId, CarrierConfigManager.KEY_CARRIER_WFC_IMS_AVAILABLE_BOOL));
        } catch (Throwable e) {
            Log.e(TAG, "Error getting VoWiFi availability info by carrier");
            return Optional.empty();
        }
    }

    public boolean switchVoWiFi(int subscriptionId, boolean value) {
        Log.i(TAG, "Toggle VoWiFi, subscriptionId=" + subscriptionId + ", value=" + value);
        return updateCarrierConfigValue(subscriptionId, CarrierConfigManager.KEY_CARRIER_WFC_IMS_AVAILABLE_BOOL, value);
    }

    public boolean resetIms(int slotIndex) {
        Log.i(TAG, "Reset IMS, slotIndex=" + slotIndex);
        try {
            Method resetImsMethod = getItelephonyStubClass().getMethod("resetIms", int.class);
            resetImsMethod.setAccessible(true);
            resetImsMethod.invoke(telephony(), slotIndex);
            return true;
        } catch (Throwable e) {
            Log.e(TAG, "Error resetting IMS", e);
            return false;
        }
    }

    private int subscriptionId() throws Throwable {
        Log.i(TAG, "Getting subscription id");
        try {
            Method getActiveDataSubscriptionIdMethod = getIsubStubClass().getMethod("getActiveDataSubscriptionId");
            getActiveDataSubscriptionIdMethod.setAccessible(true);
            Object id = getActiveDataSubscriptionIdMethod.invoke(sub());
            Objects.requireNonNull(id);
            return (int) id;
        } catch (Throwable e) {
            Log.e(TAG, "Error getting subscription id", e);
            throw e;
        }
    }

    private String packageName() {
        Log.i(TAG, "Get default carrier service package name");
        try {
            Method getDefaultCarrierServicePackageNameMethod = getCarrierConfigStubClass().getMethod("getDefaultCarrierServicePackageName");
            getDefaultCarrierServicePackageNameMethod.setAccessible(true);
            return (String) getDefaultCarrierServicePackageNameMethod.invoke(carrierConfigLoader());
        } catch (Throwable e) {
            Log.e(TAG, "Error getting default carrier service package name", e);
            return null;
        }
    }

    private boolean carrierConfigValue(int subscriptionId, @NonNull String key) {
        Log.i(TAG, "Get carrier config value, subscriptionId=" + subscriptionId + ", key=" + key);
        try {
            Method getConfigForSubIdWithFeatureMethod = getCarrierConfigStubClass().getMethod("getConfigForSubIdWithFeature", int.class, String.class, String.class);
            getConfigForSubIdWithFeatureMethod.setAccessible(true);
            PersistableBundle pb = (PersistableBundle) getConfigForSubIdWithFeatureMethod.invoke(carrierConfigLoader(), subscriptionId, packageName(), null);
            Objects.requireNonNull(pb);
            return pb.getBoolean(key);
        } catch (Throwable e) {
            Log.e(TAG, "Error getting carrier config value", e);
            throw new IllegalStateException(e);
        }
    }

    private boolean updateCarrierConfigValue(int subscriptionId, @NonNull String key, boolean value) {
        Log.i(TAG, "Update carrier config, key=" + key + ", value=" + value);
        try {
            Method overrideConfigMethod = getCarrierConfigStubClass().getMethod("overrideConfig", int.class, PersistableBundle.class, boolean.class);
            overrideConfigMethod.setAccessible(true);
            overrideConfigMethod.invoke(carrierConfigLoader(), subscriptionId, mkPb(key, value), true);
            return true;
        } catch (Throwable e) {
            Log.e(TAG, "Error updating carrier config", e);
            return false;
        }
    }

    public boolean switchVoLteViaInstrumentation(Context context, int subscriptionId, boolean value) {
        Log.i(TAG, "Toggle VoLTE via TelephonyInstrumentation, subscriptionId=" + subscriptionId + ", value=" + value);
        return startTelephonyInstrumentation(context, subscriptionId, CarrierConfigManager.KEY_CARRIER_VOLTE_AVAILABLE_BOOL, value);
    }

    public boolean switchVoWiFiViaInstrumentation(Context context, int subscriptionId, boolean value) {
        Log.i(TAG, "Toggle VoWiFi via TelephonyInstrumentation, subscriptionId=" + subscriptionId + ", value=" + value);
        return startTelephonyInstrumentation(context, subscriptionId, CarrierConfigManager.KEY_CARRIER_WFC_IMS_AVAILABLE_BOOL, value);
    }

    public void overrideConfig(@NonNull CarrierConfigManager ccm, int subscriptionId, @NonNull String key, boolean value) {
        Log.i(TAG, "Override config, subscriptionId=" + subscriptionId + ", key=" + key + ", value=" + value);
        try {
            var overrideConfigMethod = ccm.getClass().getMethod("overrideConfig", int.class, PersistableBundle.class, boolean.class);
            overrideConfigMethod.setAccessible(true);
            overrideConfigMethod.invoke(ccm, subscriptionId, mkPb(key, value), false);
        } catch (Throwable e) {
            Log.e(TAG, "Error updating carrier config", e);
        }
    }

    private boolean startTelephonyInstrumentation(Context context, int subscriptionId, @NonNull String key, boolean value) {
        Log.i(TAG, "Start telephony instrumentation, key=" + key + ", value=" + value);
        try {
            Method startInstrumentationMethod = getIamStubClass().getMethod("startInstrumentation",
                    ComponentName.class, String.class,
                    int.class, Bundle.class, getIInstrumentationWatcherClass(),
                    getIUiAutomationConnectionClass(), int.class,
                    String.class);
            startInstrumentationMethod.setAccessible(true);

            ComponentName cn = new ComponentName(context, TelephonyInstrumentation.class);
            Bundle b = new Bundle();
            b.putInt(TelephonyInstrumentation.SUB_ID, subscriptionId);
            b.putString(TelephonyInstrumentation.CONF_KEY, key);
            b.putBoolean(TelephonyInstrumentation.CONF_VALUE, value);
            Object ac = getUiAutomationConnectionClass().newInstance();

            startInstrumentationMethod.invoke(am(), cn, null, 8, b, null, ac, 0, null);
            return true;
        } catch (Throwable e) {
            Log.e(TAG, "Error starting telephony instrumentation", e);
            return false;
        }
    }

    public void startDelegateShellPermissionIdentity() {
        Log.i(TAG, "Start delegate shell permission identity");
        try {
            Method startPermMethod = getIamStubClass().getMethod("startDelegateShellPermissionIdentity", int.class, String[].class);
            startPermMethod.setAccessible(true);
            startPermMethod.invoke(am(), Os.getuid(), null);
        } catch (Throwable e) {
            Log.e(TAG, "Error starting delegate shell permission identity", e);
        }
    }

    public void stopDelegateShellPermissionIdentity() {
        Log.i(TAG, "Stop delegate shell permission identity");
        try {
            Method stopPermMethod = getIamStubClass().getMethod("stopDelegateShellPermissionIdentity");
            stopPermMethod.setAccessible(true);
            stopPermMethod.invoke(am());
        } catch (Throwable e) {
            Log.e(TAG, "Error stopping delegate shell permission identity", e);
        }
    }

    @NonNull
    private static PersistableBundle mkPb(@NonNull String key, boolean value) {
        PersistableBundle pb = new PersistableBundle();
        pb.putBoolean(key, value);
        return pb;
    }

    @NonNull
    private Object carrierConfigLoader() {
        Log.i(TAG, "Getting ICarrierConfigLoader");
        return Objects.requireNonNull(interfaces.computeIfAbsent("carrier_config", s -> {
                    try {
                        Method carrierConfigAsInterfaceMethod = getCarrierConfigStubClass().getMethod("asInterface", IBinder.class);
                        carrierConfigAsInterfaceMethod.setAccessible(true);
                        return (IInterface) carrierConfigAsInterfaceMethod.invoke(null, new ShizukuBinderWrapper(getServiceManager(s)));
                    } catch (Throwable e) {
                        throw new IllegalStateException(e);
                    }
                }
        ));
    }

    @NonNull
    private Object telephony() {
        Log.i(TAG, "Getting ITelephony");
        return Objects.requireNonNull(interfaces.computeIfAbsent("phone", s -> {
                    try {
                        Method itelephonyAsInterfaceMethod = getItelephonyStubClass().getMethod("asInterface", IBinder.class);
                        itelephonyAsInterfaceMethod.setAccessible(true);
                        return (IInterface) itelephonyAsInterfaceMethod.invoke(null, new ShizukuBinderWrapper(getServiceManager(s)));
                    } catch (Throwable e) {
                        throw new IllegalStateException(e);
                    }
                }
        ));
    }

    @NonNull
    private Object sub() {
        return Objects.requireNonNull(interfaces.computeIfAbsent("isub", s -> {
                    try {
                        Method isubAsInterfaceMethod = getIsubStubClass().getMethod("asInterface", IBinder.class);
                        isubAsInterfaceMethod.setAccessible(true);
                        return (IInterface) isubAsInterfaceMethod.invoke(null, new ShizukuBinderWrapper(getServiceManager(s)));
                    } catch (Throwable e) {
                        throw new IllegalStateException(e);
                    }
                }
        ));
    }

    @NonNull
    private Object am() {
        return Objects.requireNonNull(interfaces.computeIfAbsent("activity", s -> {
                    try {
                        Method iamAsInterfaceMethod = getIamStubClass().getMethod("asInterface", IBinder.class);
                        iamAsInterfaceMethod.setAccessible(true);
                        return (IInterface) iamAsInterfaceMethod.invoke(null, new ShizukuBinderWrapper(getServiceManager(s)));
                    } catch (Throwable e) {
                        throw new IllegalStateException(e);
                    }
                }
        ));
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static Class<?> getCarrierConfigStubClass() throws ClassNotFoundException {
        return Class.forName("com.android.internal.telephony.ICarrierConfigLoader$Stub");
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static Class<?> getItelephonyStubClass() throws ClassNotFoundException {
        return Class.forName("com.android.internal.telephony.ITelephony$Stub");
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static Class<?> getIsubStubClass() throws ClassNotFoundException {
        return Class.forName("com.android.internal.telephony.ISub$Stub");
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static Class<?> getIamStubClass() throws ClassNotFoundException {
        return Class.forName("android.app.IActivityManager$Stub");
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static Class<?> getUiAutomationConnectionClass() throws ClassNotFoundException {
        return Class.forName("android.app.UiAutomationConnection");
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static Class<?> getIInstrumentationWatcherClass() throws ClassNotFoundException {
        return Class.forName("android.app.IInstrumentationWatcher");
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static Class<?> getIUiAutomationConnectionClass() throws ClassNotFoundException {
        return Class.forName("android.app.IUiAutomationConnection");
    }

    @SuppressLint("PrivateApi")
    @NonNull
    private static IBinder getServiceManager(String sn) throws ClassNotFoundException, NoSuchMethodException, IllegalAccessException, InvocationTargetException {
        Class<?> serviceManagerClass = Class.forName("android.os.ServiceManager");
        Method getServiceMethod = serviceManagerClass.getMethod("getService", String.class);
        getServiceMethod.setAccessible(true);
        return (IBinder) Objects.requireNonNull(getServiceMethod.invoke(null, sn));
    }
}
