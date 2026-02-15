package ru.dwerty.android.pims;

import android.content.pm.PackageManager;

import rikka.shizuku.Shizuku;

/**
 * Author: Dmitry Goncharov
 * Date: 01.05.2025
 */
enum ShizukuPermission {
    GRANTED, NOT_GRANTED, REQUESTING;

    public static final int REQUEST_CODE = 0;

    public static ShizukuPermission checkPermission() {
        if (Shizuku.isPreV11()) {
            // Pre-v11 is unsupported
            return NOT_GRANTED;
        }
        if (Shizuku.getBinder() == null) {
            // Shizuku is not started
            return NOT_GRANTED;
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            // Granted
            return GRANTED;
        } else if (Shizuku.shouldShowRequestPermissionRationale()) {
            // Users choose "Deny and don't ask again"
            return NOT_GRANTED;
        } else {
            // Request the permission
            Shizuku.requestPermission(REQUEST_CODE);
            return REQUESTING;
        }
    }
}
