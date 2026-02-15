package ru.dwerty.android.pims;

import android.app.Dialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

/**
 * Author: Dmitry Goncharov
 * Date: 16.05.2025
 */
public class InfoDialog {
    private final Dialog dialog;

    public InfoDialog(final Context context) {
        final View view = LayoutInflater.from(context).inflate(R.layout.info_dialog, null);
        dialog = new AlertDialog.Builder(context)
                .setTitle(R.string.info)
                .setView(view)
                .setPositiveButton(android.R.string.ok, (dialog, whichButton) -> dialog.dismiss())
                .create();
    }

    public void show() {
        dialog.show();
    }

    public boolean isShowing() {
        return dialog.isShowing();
    }

    public void dismiss() {
        dialog.dismiss();
    }
}
